// Tela "Links de Compra": cadastro dos produtos e o link de onde comprar cada um.

import { api } from "./api.js";
import {
  abrirModal, aoParar, atualizarIcones, avisar, dominio, escapar, fecharModal,
  limparErros, montarMenu, mostrarErros, prepararModal,
} from "./ui.js";

montarMenu();

const busca = document.getElementById("busca");
const filtro = document.getElementById("filtro");
const linhas = document.getElementById("linhas");
const modal = document.getElementById("modal");
const form = document.getElementById("formulario");
const modalErro = document.getElementById("modal-erro");

let produtos = [];
let editandoId = null; // null = produto novo

prepararModal(modal);
atualizarIcones();
carregar();

busca.addEventListener("input", aoParar(carregar));
filtro.addEventListener("change", carregar);
document.getElementById("btn-novo").addEventListener("click", () => abrir(null));

async function carregar() {
  const status = filtro.value === "inativos" ? "inativos" : "ativos";
  const consulta = new URLSearchParams({ busca: busca.value.trim(), status });
  try {
    produtos = await api(`/produtos?${consulta}`);
    desenhar();
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="4" class="tabela-vazia">Não foi possível carregar os produtos.</td></tr>`;
    avisar(erro.message, "erro");
  }
}

function desenhar() {
  const visiveis = produtos.filter((p) =>
    filtro.value === "com" ? p.linkCompra : filtro.value === "sem" ? !p.linkCompra : true
  );
  let vazio = "Nenhum produto encontrado.";
  if (!produtos.length && filtro.value !== "inativos" && !busca.value.trim()) {
    vazio = 'Nenhum produto cadastrado ainda. Clique em <strong>Novo Produto</strong> para começar.';
  } else if (produtos.length) {
    vazio = "Nenhum produto neste filtro.";
  }
  linhas.innerHTML = visiveis.length
    ? visiveis.map(linha).join("")
    : `<tr><td colspan="4" class="tabela-vazia">${vazio}</td></tr>`;
  atualizarIcones();
}

function linha(p) {
  const link = p.linkCompra
    ? `<a href="${escapar(p.linkCompra)}" target="_blank" rel="noopener noreferrer" class="link-loja" title="${escapar(p.linkCompra)}">
         <i data-lucide="external-link"></i><span>${escapar(dominio(p.linkCompra))}</span>
       </a>`
    : '<span class="badge badge-warning">Sem link</span>';
  return `
    <tr>
      <td>
        <div class="user-cell">
          <div class="user-avatar-table quadrado"><i data-lucide="package"></i></div>
          <div class="user-info-text">
            <span class="name">${escapar(p.nome)}</span>
            <span class="email">${escapar(p.codigo)}${p.ativo ? "" : " · inativo"}</span>
          </div>
        </div>
      </td>
      <td>${p.categoria ? `<span class="badge badge-role">${escapar(p.categoria)}</span>` : '<span class="texto-secundario">—</span>'}</td>
      <td>${link}</td>
      <td class="acoes">
        <div class="action-buttons">
          ${p.linkCompra ? `
          <button type="button" class="btn-icon" title="Copiar link" data-acao="copiar" data-id="${p.id}">
            <i data-lucide="copy"></i>
          </button>` : ""}
          <button type="button" class="btn-icon" title="Editar" data-acao="editar" data-id="${p.id}">
            <i data-lucide="pencil"></i>
          </button>
          ${p.ativo
            ? `<button type="button" class="btn-icon danger" title="Inativar" data-acao="status" data-id="${p.id}">
                 <i data-lucide="power"></i></button>`
            : `<button type="button" class="btn-icon success" title="Reativar" data-acao="status" data-id="${p.id}">
                 <i data-lucide="rotate-ccw"></i></button>`}
        </div>
      </td>
    </tr>`;
}

linhas.addEventListener("click", async (evento) => {
  const botao = evento.target.closest("button[data-acao]");
  if (!botao) return;
  const produto = produtos.find((p) => String(p.id) === botao.dataset.id);
  if (!produto) return;

  if (botao.dataset.acao === "editar") {
    abrir(produto);
  } else if (botao.dataset.acao === "copiar") {
    try {
      await navigator.clipboard.writeText(produto.linkCompra);
      avisar(`Link de "${produto.nome}" copiado.`);
    } catch {
      avisar("Não foi possível copiar o link.", "erro");
    }
  } else if (botao.dataset.acao === "status") {
    if (produto.ativo && !confirm(`Inativar "${produto.nome}"? Ele some do Estoque e desta lista (fica em "Inativos").`)) return;
    botao.disabled = true;
    try {
      const p = await api(`/produtos/${produto.id}/status`, { metodo: "PATCH", corpo: { ativo: !produto.ativo } });
      avisar(`Produto "${p.nome}" ${p.ativo ? "reativado" : "inativado"}.`);
      await carregar();
    } catch (erro) {
      avisar(erro.message, "erro");
      botao.disabled = false;
    }
  }
});

async function carregarCategorias() {
  try {
    const categorias = await api("/produtos/categorias");
    document.getElementById("lista-categorias").innerHTML =
      categorias.map((c) => `<option value="${escapar(c)}"></option>`).join("");
  } catch {
    // Sem sugestões de categoria não impede o cadastro
  }
}

/** Abre o modal: vazio para cadastrar, preenchido para editar. */
function abrir(produto) {
  editandoId = produto?.id ?? null;
  form.reset();
  limparErros(form, modalErro);
  carregarCategorias();
  document.getElementById("modal-titulo").textContent = produto ? "Editar Produto" : "Novo Produto";
  form.codigo.readOnly = Boolean(produto);
  document.getElementById("aviso-codigo").hidden = !produto;
  if (produto) {
    form.codigo.value = produto.codigo;
    form.nome.value = produto.nome;
    form.categoria.value = produto.categoria ?? "";
    form.linkCompra.value = produto.linkCompra ?? "";
  }
  abrirModal(modal);
}

form.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(form, modalErro);
  const dados = {
    codigo: form.codigo.value.trim(),
    nome: form.nome.value.trim(),
    categoria: form.categoria.value.trim(),
    linkCompra: form.linkCompra.value.trim(),
  };
  const botao = form.querySelector("button[type=submit]");
  botao.disabled = true;
  try {
    const p = editandoId
      ? await api(`/produtos/${editandoId}`, { metodo: "PUT", corpo: dados })
      : await api("/produtos", { metodo: "POST", corpo: dados });
    fecharModal(modal);
    avisar(`Produto "${p.nome}" ${editandoId ? "atualizado" : "cadastrado"}.`);
    await carregar();
  } catch (erro) {
    mostrarErros(form, modalErro, erro);
  } finally {
    botao.disabled = false;
  }
});
