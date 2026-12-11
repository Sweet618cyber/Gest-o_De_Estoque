// Tela de Estoque: cada produto com a quantidade, se tem ou não em estoque, e botões + / − de uma unidade.

import { api } from "./api.js";
import {
  abrirModal, aoParar, atualizarIcones, avisar, escapar, fecharModal,
  limparErros, montarMenu, mostrarErros, prepararModal,
} from "./ui.js";

montarMenu();

const busca = document.getElementById("busca");
const filtro = document.getElementById("filtro");
const linhas = document.getElementById("linhas");

let produtos = [];

/** 3 → "3"; 2.5 → "2,5" (sem casas decimais sobrando). */
const quantidade = (valor) => Number(valor ?? 0).toLocaleString("pt-BR", { maximumFractionDigits: 3 });
const temEstoque = (p) => Number(p.saldo) > 0;

atualizarIcones();
carregar();

busca.addEventListener("input", aoParar(carregar));
filtro.addEventListener("change", desenhar);

async function carregar() {
  const consulta = new URLSearchParams({ busca: busca.value.trim(), status: "ativos" });
  try {
    produtos = await api(`/produtos?${consulta}`);
    desenhar();
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="4" class="tabela-vazia">Não foi possível carregar o estoque.</td></tr>`;
    avisar(erro.message, "erro");
  }
}

function desenhar() {
  const com = produtos.filter(temEstoque).length;
  document.getElementById("resumo-produtos").textContent = produtos.length;
  document.getElementById("resumo-com").textContent = com;
  document.getElementById("resumo-sem").textContent = produtos.length - com;

  const visiveis = produtos.filter((p) =>
    filtro.value === "com" ? temEstoque(p) : filtro.value === "sem" ? !temEstoque(p) : true
  );
  linhas.innerHTML = visiveis.length
    ? visiveis.map(linha).join("")
    : `<tr><td colspan="4" class="tabela-vazia">${
        produtos.length ? "Nenhum produto neste filtro." : 'Nenhum produto ativo. Cadastre em <a href="links.html">Links de Compra</a>.'
      }</td></tr>`;
  atualizarIcones();
}

function linha(p) {
  const situacao = temEstoque(p)
    ? '<span class="badge badge-active">Em estoque</span>'
    : '<span class="badge badge-inactive">Sem estoque</span>';
  // Sem estoque e com link de compra: atalho para ir comprar
  const comprar = !temEstoque(p) && p.linkCompra
    ? `<a class="btn-icon" title="Comprar (abre o link de compra)" href="${escapar(p.linkCompra)}" target="_blank" rel="noopener noreferrer">
         <i data-lucide="shopping-cart"></i></a>`
    : "";
  return `
    <tr data-id="${p.id}">
      <td>
        <div class="user-cell">
          <div class="user-avatar-table quadrado"><i data-lucide="package"></i></div>
          <div class="user-info-text">
            <span class="name">${escapar(p.nome)}</span>
            <span class="email">${escapar(p.codigo)}</span>
          </div>
        </div>
      </td>
      <td class="num nowrap"><strong>${quantidade(p.saldo)}</strong></td>
      <td>${situacao}</td>
      <td class="acoes">
        <div class="action-buttons">
          <button type="button" class="btn-icon saida" title="Registrar saída" data-acao="saida"
                  ${Number(p.saldo) < 1 ? "disabled" : ""}>
            <i data-lucide="minus"></i></button>
          <button type="button" class="btn-icon entrada" title="Adicionar uma unidade" data-acao="entrada">
            <i data-lucide="plus"></i></button>
          ${comprar}
        </div>
      </td>
    </tr>`;
}

linhas.addEventListener("click", async (evento) => {
  const botao = evento.target.closest("button[data-acao]");
  if (!botao) return;
  const tr = botao.closest("tr");
  const produto = produtos.find((p) => String(p.id) === tr.dataset.id);
  if (!produto) return;

  // Saída precisa de justificativa: abre o formulário
  if (botao.dataset.acao === "saida") {
    abrirSaida(produto);
    return;
  }

  // Entrada: +1 direto. Trava os botões da linha até a resposta, para um clique duplo não virar duas entradas
  const botoes = tr.querySelectorAll("button");
  botoes.forEach((b) => (b.disabled = true));
  try {
    const atualizado = await api(`/estoque/${produto.id}/entrada`, { metodo: "POST", corpo: { quantidade: 1 } });
    Object.assign(produto, atualizado);
    avisar(`${produto.nome}: +1 (agora ${quantidade(produto.saldo)}).`);
  } catch (erro) {
    avisar(erro.message, "erro");
  }
  desenhar();
});

/* ---------- Saída com justificativa ---------- */

const modalSaida = document.getElementById("modal-saida");
const formSaida = document.getElementById("form-saida");
const erroSaida = document.getElementById("saida-erro");
let saindo = null;

prepararModal(modalSaida);

async function carregarSugestoes() {
  try {
    const s = await api("/movimentacoes/sugestoes");
    const opcoes = (lista) => lista.map((v) => `<option value="${escapar(v)}"></option>`).join("");
    document.getElementById("lista-cc").innerHTML = opcoes(s.centrosCusto);
    document.getElementById("lista-destinos").innerHTML = opcoes(s.destinos);
  } catch {
    // Sem sugestões o formulário continua funcionando
  }
}

function abrirSaida(produto) {
  saindo = produto;
  formSaida.reset();
  limparErros(formSaida, erroSaida);
  carregarSugestoes();
  document.getElementById("saida-produto").innerHTML =
    `<strong>${escapar(produto.nome)}</strong>${escapar(produto.codigo)} · em estoque: ${quantidade(produto.saldo)}`;
  formSaida.quantidade.value = 1;
  formSaida.quantidade.max = Number(produto.saldo);
  abrirModal(modalSaida);
  formSaida.centroCusto.focus();
}

formSaida.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(formSaida, erroSaida);
  const qtd = formSaida.quantidade.value;
  const dados = {
    quantidade: qtd === "" ? null : Number(qtd),
    destino: formSaida.destino.value.trim(),
    centroCusto: formSaida.centroCusto.value.trim(),
    observacao: formSaida.observacao.value.trim(),
  };
  const botao = formSaida.querySelector("button[type=submit]");
  botao.disabled = true;
  try {
    const atualizado = await api(`/estoque/${saindo.id}/saida`, { metodo: "POST", corpo: dados });
    Object.assign(saindo, atualizado);
    fecharModal(modalSaida);
    avisar(`Saída registrada: ${dados.quantidade} × ${saindo.nome} para ${dados.destino} (CC ${dados.centroCusto}).`);
    desenhar();
  } catch (erro) {
    mostrarErros(formSaida, erroSaida, erro);
  } finally {
    botao.disabled = false;
  }
});
