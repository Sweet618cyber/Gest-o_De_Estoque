// Tela "Entradas e Saídas": registro geral das movimentações de estoque, com filtros.

import { api, baixar } from "./api.js";
import { aoParar, atualizarIcones, avisar, escapar, montarMenu } from "./ui.js";

montarMenu();

const busca = document.getElementById("busca");
const tipo = document.getElementById("tipo");
const de = document.getElementById("de");
const ate = document.getElementById("ate");
const linhas = document.getElementById("linhas");

const quantidade = (valor) => Number(valor ?? 0).toLocaleString("pt-BR", { maximumFractionDigits: 3 });
const dataHora = (iso) => new Date(iso).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });
const vazio = '<span class="texto-secundario">—</span>';

const TIPOS = {
  ENTRADA: '<span class="badge badge-active">Entrada</span>',
  SAIDA: '<span class="badge badge-inactive">Saída</span>',
  AJUSTE: '<span class="badge badge-role">Ajuste</span>',
};

// Começa mostrando o mês atual
const hoje = new Date();
const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
de.value = iso(new Date(hoje.getFullYear(), hoje.getMonth(), 1));
ate.value = iso(hoje);

atualizarIcones();
carregar();

busca.addEventListener("input", aoParar(carregar));
[tipo, de, ate].forEach((campo) => campo.addEventListener("change", carregar));

/** Filtros atuais da tela (os mesmos vão para a planilha). */
function filtros() {
  const consulta = new URLSearchParams({ tipo: tipo.value, busca: busca.value.trim() });
  if (de.value) consulta.set("de", de.value);
  if (ate.value) consulta.set("ate", ate.value);
  return consulta;
}

async function carregar() {
  const consulta = filtros();
  try {
    const registros = await api(`/movimentacoes?${consulta}`);
    desenhar(registros);
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Não foi possível carregar os registros.</td></tr>`;
    avisar(erro.message, "erro");
  }
}

function desenhar(registros) {
  const soma = (t) => registros.filter((m) => m.tipo === t).reduce((s, m) => s + Math.abs(Number(m.quantidade)), 0);
  document.getElementById("resumo-entradas").textContent = quantidade(soma("ENTRADA"));
  document.getElementById("resumo-saidas").textContent = quantidade(soma("SAIDA"));
  document.getElementById("resumo-registros").textContent = registros.length;

  linhas.innerHTML = registros.length
    ? registros.map(linha).join("")
    : `<tr><td colspan="8" class="tabela-vazia">Nenhum registro neste período.</td></tr>`;
  atualizarIcones();
}

function linha(m) {
  const qtd = Number(m.quantidade);
  return `
    <tr>
      <td class="nowrap">${dataHora(m.criadoEm)}</td>
      <td>${TIPOS[m.tipo] ?? escapar(m.tipo)}</td>
      <td>
        <div class="user-info-text">
          <span class="name">${escapar(m.produtoNome)}</span>
          <span class="email">${escapar(m.produtoCodigo)}</span>
        </div>
      </td>
      <td class="num nowrap ${qtd >= 0 ? "qtd-mais" : "qtd-menos"}">${qtd > 0 ? "+" : ""}${quantidade(qtd)}</td>
      <td>${m.destino ? escapar(m.destino) : vazio}</td>
      <td>${m.centroCusto ? `<span class="badge badge-role">${escapar(m.centroCusto)}</span>` : vazio}</td>
      <td>${m.responsavel ? escapar(m.responsavel) : vazio}</td>
      <td>${m.observacao ? escapar(m.observacao) : vazio}</td>
    </tr>`;
}

/* ---------- Exportar para Excel ---------- */

const botaoExportar = document.getElementById("btn-exportar");
botaoExportar.addEventListener("click", async () => {
  const texto = botaoExportar.querySelector("span");
  botaoExportar.disabled = true;
  texto.textContent = "Gerando planilha…";
  try {
    const nome = await baixar(`/movimentacoes/exportar?${filtros()}`, "entradas-e-saidas.xlsx");
    avisar(`Planilha "${nome}" baixada.`);
  } catch (erro) {
    avisar(erro.message, "erro");
  } finally {
    botaoExportar.disabled = false;
    texto.textContent = "Exportar para Excel";
  }
});
