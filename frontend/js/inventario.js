// Tela de Inventário (só administradores): contar os produtos e ajustar o estoque de uma vez.

import { api } from "./api.js";
import { atualizarIcones, avisar, escapar, montarMenu } from "./ui.js";

montarMenu();

const linhas = document.getElementById("linhas");
const busca = document.getElementById("busca");
const filtro = document.getElementById("filtro");
const motivo = document.getElementById("motivo");
const botaoSalvar = document.getElementById("btn-salvar");

/** Rascunho da contagem: sobrevive a recarregar a página (contagens longas não se perdem). */
const CHAVE_RASCUNHO = "estoque-greca:inventario";

let produtos = [];
/** produtoId → { contado, saldoNaTela } */
let contagem = {};

const quantidade = (v) => Number(v ?? 0).toLocaleString("pt-BR", { maximumFractionDigits: 0 });
const contadoDe = (p) => contagem[p.id]?.contado;
const foiContado = (p) => contadoDe(p) !== undefined && contadoDe(p) !== "";
const diferencaDe = (p) => (foiContado(p) ? Number(contadoDe(p)) - Number(p.saldo) : null);

atualizarIcones();
lerRascunho();
carregar();

busca.addEventListener("input", desenhar);
filtro.addEventListener("change", desenhar);
motivo.addEventListener("input", guardarRascunho);

async function carregar() {
  try {
    produtos = await api("/produtos?status=ativos");
    // Contagem feita sobre um saldo que mudou depois: avisa para contar de novo
    const mudaram = produtos.filter((p) => contagem[p.id] && Number(contagem[p.id].saldoNaTela) !== Number(p.saldo));
    if (mudaram.length) {
      mudaram.forEach((p) => delete contagem[p.id]);
      guardarRascunho();
      avisar(`O estoque mudou desde a contagem de: ${mudaram.map((p) => p.nome).join(", ")}. Conte esses de novo.`, "erro");
    }
    desenhar();
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="5" class="tabela-vazia">Não foi possível carregar os produtos.</td></tr>`;
    avisar(erro.message, "erro");
  }
}

function visiveis() {
  const termo = busca.value.trim().toLowerCase();
  return produtos.filter((p) => {
    if (termo && !`${p.nome} ${p.codigo} ${p.categoria ?? ""}`.toLowerCase().includes(termo)) return false;
    if (filtro.value === "faltam") return !foiContado(p);
    if (filtro.value === "contados") return foiContado(p);
    if (filtro.value === "diferenca") return foiContado(p) && diferencaDe(p) !== 0;
    return true;
  });
}

function desenhar() {
  const lista = visiveis();
  linhas.innerHTML = lista.length
    ? lista.map(linha).join("")
    : `<tr><td colspan="5" class="tabela-vazia">${produtos.length ? "Nenhum produto neste filtro." : "Nenhum produto ativo."}</td></tr>`;
  atualizarResumo();
  atualizarIcones();
}

function linha(p) {
  return `
    <tr data-id="${p.id}">
      <td>
        <div class="user-info-text">
          <span class="name">${escapar(p.nome)}</span>
          <span class="email">${escapar(p.codigo)}</span>
        </div>
      </td>
      <td class="num"><strong>${quantidade(p.saldo)}</strong></td>
      <td class="num">
        <input type="number" class="campo-contagem" min="0" step="1" inputmode="numeric"
               value="${foiContado(p) ? escapar(contadoDe(p)) : ""}" aria-label="Quantidade contada de ${escapar(p.nome)}">
      </td>
      <td class="num celula-diferenca">${diferencaHtml(p)}</td>
      <td class="acoes">
        <div class="action-buttons">
          <button type="button" class="btn-icon" data-acao="igual" title="Confere: contado igual ao sistema">
            <i data-lucide="check"></i></button>
          <button type="button" class="btn-icon" data-acao="limpar" title="Apagar a contagem deste produto">
            <i data-lucide="eraser"></i></button>
        </div>
      </td>
    </tr>`;
}

function diferencaHtml(p) {
  const d = diferencaDe(p);
  if (d === null) return '<span class="texto-secundario">—</span>';
  if (!Number.isInteger(d) || Number(contadoDe(p)) < 0) return '<span class="qtd-menos">Inválido</span>';
  if (d === 0) return '<span class="badge badge-active">Confere</span>';
  return `<span class="${d > 0 ? "qtd-mais" : "qtd-menos"}">${d > 0 ? "+" : ""}${quantidade(d)}</span>`;
}

function atualizarResumo() {
  const contados = produtos.filter(foiContado);
  const comDiferenca = contados.filter((p) => diferencaDe(p) !== 0);
  document.getElementById("resumo-produtos").textContent = produtos.length;
  document.getElementById("resumo-contados").textContent = `${contados.length} de ${produtos.length}`;
  document.getElementById("resumo-diferenca").textContent = comDiferenca.length;
  botaoSalvar.disabled = contados.length === 0;
}

/** Atualiza só a linha que mudou (não redesenha a tabela, para não perder o foco do campo). */
function definirContagem(tr, valor) {
  const p = produtos.find((x) => String(x.id) === tr.dataset.id);
  if (!p) return;
  if (valor === "") delete contagem[p.id];
  else contagem[p.id] = { contado: valor, saldoNaTela: p.saldo };
  tr.querySelector(".campo-contagem").value = valor;
  tr.querySelector(".celula-diferenca").innerHTML = diferencaHtml(p);
  guardarRascunho();
  atualizarResumo();
}

linhas.addEventListener("input", (evento) => {
  if (evento.target.matches(".campo-contagem")) definirContagem(evento.target.closest("tr"), evento.target.value.trim());
});

// Enter no campo pula para o próximo produto (contar em sequência sem mouse)
linhas.addEventListener("keydown", (evento) => {
  if (evento.key !== "Enter" || !evento.target.matches(".campo-contagem")) return;
  evento.preventDefault();
  const campos = [...linhas.querySelectorAll(".campo-contagem")];
  campos[campos.indexOf(evento.target) + 1]?.focus();
});

linhas.addEventListener("click", (evento) => {
  const botao = evento.target.closest("button[data-acao]");
  if (!botao) return;
  const tr = botao.closest("tr");
  const p = produtos.find((x) => String(x.id) === tr.dataset.id);
  if (!p) return;
  definirContagem(tr, botao.dataset.acao === "igual" ? String(Number(p.saldo)) : "");
});

document.getElementById("btn-limpar").addEventListener("click", () => {
  if (!Object.keys(contagem).length || !confirm("Apagar toda a contagem feita até agora?")) return;
  contagem = {};
  guardarRascunho();
  desenhar();
});

/* ---------- Salvar ---------- */

botaoSalvar.addEventListener("click", async () => {
  const contados = produtos.filter(foiContado);
  const invalido = contados.find((p) => !/^\d+$/.test(String(contadoDe(p))));
  if (invalido) {
    avisar(`Quantidade inválida em "${invalido.nome}". Use números inteiros, sem negativo.`, "erro");
    return;
  }
  if (!motivo.value.trim()) {
    motivo.classList.add("invalido");
    motivo.focus();
    avisar("Informe o motivo do inventário (ex.: Inventário de dezembro).", "erro");
    return;
  }
  motivo.classList.remove("invalido");

  const comDiferenca = contados.filter((p) => diferencaDe(p) !== 0);
  const faltam = produtos.length - contados.length;
  const texto = [
    `Salvar o inventário de ${contados.length} produto(s)?`,
    comDiferenca.length
      ? `${comDiferenca.length} terão o estoque ajustado para o que foi contado.`
      : "Nenhuma diferença: o estoque não muda, só fica conferido.",
    faltam ? `${faltam} produto(s) não foram contados e ficam como estão.` : "",
  ].filter(Boolean).join("\n\n");
  if (!confirm(texto)) return;

  botaoSalvar.disabled = true;
  try {
    const resultado = await api("/inventario", {
      metodo: "POST",
      corpo: {
        observacao: motivo.value.trim(),
        itens: contados.map((p) => ({
          produtoId: p.id,
          saldoContado: Number(contadoDe(p)),
          saldoNaTela: Number(contagem[p.id].saldoNaTela),
        })),
      },
    });
    contagem = {};
    motivo.value = "";
    guardarRascunho();
    avisar(resultado.ajustados.length
      ? `Inventário salvo: ${resultado.conferidos} conferido(s), ${resultado.ajustados.length} ajustado(s).`
      : `Inventário salvo: ${resultado.conferidos} conferido(s), tudo batia.`);
    await carregar();
  } catch (erro) {
    avisar(erro.message, "erro");
    atualizarResumo();
  }
});

/* ---------- Rascunho no navegador ---------- */

function guardarRascunho() {
  if (!Object.keys(contagem).length && !motivo.value.trim()) {
    localStorage.removeItem(CHAVE_RASCUNHO);
    return;
  }
  localStorage.setItem(CHAVE_RASCUNHO, JSON.stringify({ motivo: motivo.value, contagem }));
}

function lerRascunho() {
  try {
    const r = JSON.parse(localStorage.getItem(CHAVE_RASCUNHO));
    if (r) {
      contagem = r.contagem ?? {};
      motivo.value = r.motivo ?? "";
    }
  } catch {
    contagem = {};
  }
}
