// Tela inicial: painel com os números do mês, o que precisa comprar, saídas por CC e últimas movimentações.

import { api } from "./api.js";
import { ehAdmin, sessao } from "./sessao.js";
import { atualizarIcones, avisar, dominio, escapar, montarMenu } from "./ui.js";

montarMenu();
atualizarIcones();

const numero = (v) => Number(v ?? 0).toLocaleString("pt-BR", { maximumFractionDigits: 0 });
const dataHora = (iso) => new Date(iso).toLocaleString("pt-BR", { day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" });
const TIPOS = {
  ENTRADA: '<span class="badge badge-active">Entrada</span>',
  SAIDA: '<span class="badge badge-inactive">Saída</span>',
  AJUSTE: '<span class="badge badge-role">Ajuste</span>',
};

saudar();
carregar();

function saudar() {
  const nome = sessao()?.usuario?.nome?.split(" ")[0] ?? "";
  const hora = new Date().getHours();
  const periodo = hora < 12 ? "Bom dia" : hora < 18 ? "Boa tarde" : "Boa noite";
  document.getElementById("saudacao").textContent = nome ? `${periodo}, ${nome}` : "Visão Geral";
}

async function carregar() {
  try {
    const p = await api("/painel");
    document.getElementById("subtitulo").textContent = `Resumo do estoque em ${p.mes}.`;
    document.getElementById("n-produtos").textContent = numero(p.produtosAtivos);
    document.getElementById("n-sem").textContent = numero(p.semEstoque);
    document.getElementById("n-entradas").textContent = numero(p.entradasNoMes);
    document.getElementById("n-saidas").textContent = numero(p.saidasNoMes);
    desenharComprar(p);
    desenharCentrosDeCusto(p.saidasPorCc);
    desenharUltimas(p.ultimas);
    atualizarIcones();
  } catch (erro) {
    avisar(erro.message, "erro");
    document.querySelectorAll(".painel-vazio").forEach((li) => (li.textContent = "Não foi possível carregar."));
  }
}

function desenharComprar(p) {
  const lista = document.getElementById("lista-comprar");
  document.getElementById("n-comprar").textContent =
    p.semEstoque > p.precisaComprar.length ? `mostrando ${p.precisaComprar.length} de ${p.semEstoque}` : "";
  if (!p.precisaComprar.length) {
    lista.innerHTML = '<li class="painel-vazio painel-ok"><i data-lucide="check-circle-2"></i> Nada em falta: todos os produtos têm estoque.</li>';
    return;
  }
  lista.innerHTML = p.precisaComprar.map((prod) => {
    const acao = prod.linkCompra
      ? `<a class="btn-comprar" href="${escapar(prod.linkCompra)}" target="_blank" rel="noopener noreferrer"
            title="Abrir ${escapar(dominio(prod.linkCompra))}"><i data-lucide="shopping-cart"></i> Comprar</a>`
      : ehAdmin()
        ? '<a class="painel-sem-link" href="links.html" title="Cadastrar o link em Links de Compra">Sem link · cadastrar</a>'
        : '<span class="painel-sem-link">Sem link</span>';
    return `
      <li>
        <div class="user-info-text">
          <span class="name">${escapar(prod.nome)}</span>
          <span class="email">${escapar(prod.codigo)}${prod.linkCompra ? " · " + escapar(dominio(prod.linkCompra)) : ""}</span>
        </div>
        ${acao}
      </li>`;
  }).join("");
}

function desenharCentrosDeCusto(ccs) {
  const lista = document.getElementById("lista-cc");
  if (!ccs.length) {
    lista.innerHTML = '<li class="painel-vazio">Nenhuma saída neste mês.</li>';
    return;
  }
  const maior = Math.max(...ccs.map((c) => Number(c.itens)));
  lista.innerHTML = ccs.map((c) => `
    <li class="cc-linha">
      <div class="cc-topo">
        <span class="cc-nome">${escapar(c.centroCusto)}</span>
        <span class="cc-valor">${numero(c.itens)} ${Number(c.itens) === 1 ? "item" : "itens"}
          <small>· ${c.saidas} ${c.saidas === 1 ? "saída" : "saídas"}</small></span>
      </div>
      <div class="cc-barra"><span style="width:${Math.max(4, (Number(c.itens) / maior) * 100)}%"></span></div>
    </li>`).join("");
}

function desenharUltimas(ultimas) {
  const corpo = document.getElementById("lista-ultimas");
  if (!ultimas.length) {
    corpo.innerHTML = '<tr><td class="tabela-vazia">Nenhuma movimentação ainda.</td></tr>';
    return;
  }
  corpo.innerHTML = ultimas.map((m) => {
    const qtd = Number(m.quantidade);
    const detalhe = m.tipo === "SAIDA"
      ? `${escapar(m.destino ?? "")}${m.centroCusto ? ` · CC ${escapar(m.centroCusto)}` : ""}`
      : escapar(m.observacao ?? "");
    return `
      <tr>
        <td class="nowrap texto-secundario">${dataHora(m.criadoEm)}</td>
        <td>${TIPOS[m.tipo] ?? escapar(m.tipo)}</td>
        <td><strong>${escapar(m.produtoNome)}</strong></td>
        <td class="num ${qtd >= 0 ? "qtd-mais" : "qtd-menos"}">${qtd > 0 ? "+" : ""}${numero(qtd)}</td>
        <td class="texto-secundario">${detalhe}</td>
        <td class="texto-secundario nowrap">${escapar(m.responsavel ?? "")}</td>
      </tr>`;
  }).join("");
}
