import { api } from "./api.js";
import {
  abrirModal, aoParar, atualizarIcones, avisar, escapar, fecharModal, formatarNumero,
  limparErros, montarMenu, mostrarErros, prepararModal,
} from "./ui.js";

montarMenu();

const busca = document.getElementById("busca");
const status = document.getElementById("status");
const linhas = document.getElementById("linhas");
const modal = document.getElementById("modal");
const form = document.getElementById("formulario");
const modalErro = document.getElementById("modal-erro");

let editandoId = null; // null = cadastro novo
let produtos = [];

prepararModal(modal);
atualizarIcones();
carregarUnidades();
carregar();

// A busca roda sozinha quando o usuário para de digitar
busca.addEventListener("input", aoParar(carregar));
status.addEventListener("change", carregar);
document.getElementById("btn-novo").addEventListener("click", () => abrir(null));

async function carregarUnidades() {
  try {
    const unidades = await api("/produtos/unidades");
    form.unidade.insertAdjacentHTML(
      "beforeend",
      unidades.map((u) => `<option value="${escapar(u.codigo)}">${escapar(u.codigo)} – ${escapar(u.descricao)}</option>`).join("")
    );
  } catch (erro) {
    avisar(erro.message, "erro");
  }
}

async function carregarCategorias() {
  try {
    const categorias = await api("/produtos/categorias");
    document.getElementById("lista-categorias").innerHTML =
      categorias.map((c) => `<option value="${escapar(c)}"></option>`).join("");
  } catch {
    // Sem sugestões de categoria não impede o cadastro
  }
}

async function carregar() {
  const consulta = new URLSearchParams({ busca: busca.value.trim(), status: status.value });
  try {
    produtos = await api(`/produtos?${consulta}`);
    linhas.innerHTML = produtos.length
      ? produtos.map(linha).join("")
      : `<tr><td colspan="7" class="tabela-vazia">Nenhum produto encontrado.</td></tr>`;
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="7" class="tabela-vazia">Não foi possível carregar os produtos.</td></tr>`;
    avisar(erro.message, "erro");
  }
  atualizarIcones();
}

function situacao(p) {
  if (!p.ativo) return '<span class="badge badge-inactive">Inativo</span>';
  if (p.abaixoDoMinimo) return '<span class="badge badge-warning">Baixo</span>';
  return '<span class="badge badge-active">Ativo</span>';
}

function linha(p) {
  return `
    <tr>
      <td>
        <div class="user-cell">
          <div class="user-avatar-table quadrado"><i data-lucide="package"></i></div>
          <div class="user-info-text">
            <span class="name">${escapar(p.nome)}</span>
            <span class="email">${escapar(p.codigo)}</span>
          </div>
        </div>
      </td>
      <td>${p.categoria ? `<span class="badge badge-role">${escapar(p.categoria)}</span>` : '<span class="texto-secundario">—</span>'}</td>
      <td>${escapar(p.unidade)}</td>
      <td class="num">${formatarNumero(p.saldo)}</td>
      <td class="num texto-secundario">${formatarNumero(p.estoqueMinimo)}</td>
      <td>${situacao(p)}</td>
      <td class="acoes">
        <div class="action-buttons">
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

// Botões de ação de cada linha
linhas.addEventListener("click", async (evento) => {
  const botao = evento.target.closest("button[data-acao]");
  if (!botao) return;
  const produto = produtos.find((p) => String(p.id) === botao.dataset.id);
  if (!produto) return;

  if (botao.dataset.acao === "editar") {
    abrir(produto);
    return;
  }

  botao.disabled = true;
  try {
    const p = await api(`/produtos/${produto.id}/status`, { metodo: "PATCH", corpo: { ativo: !produto.ativo } });
    avisar(`Produto "${p.nome}" ${p.ativo ? "reativado" : "inativado"}.`);
    await carregar();
  } catch (erro) {
    avisar(erro.message, "erro");
    botao.disabled = false;
  }
});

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
    form.unidade.value = produto.unidade;
    form.categoria.value = produto.categoria ?? "";
    form.estoqueMinimo.value = Number(produto.estoqueMinimo);
  }
  abrirModal(modal);
}

form.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(form, modalErro);
  const minimo = form.estoqueMinimo.value;
  const dados = {
    codigo: form.codigo.value.trim(),
    nome: form.nome.value.trim(),
    unidade: form.unidade.value || null,
    categoria: form.categoria.value.trim(),
    estoqueMinimo: minimo === "" ? null : Number(minimo),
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
