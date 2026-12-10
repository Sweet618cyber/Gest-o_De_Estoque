import { api } from "./api.js";
import {
  abrirModal, aoParar, atualizarIcones, avisar, escapar, fecharModal, formatarData, iniciais,
  limparErros, montarMenu, mostrarErros, prepararModal,
} from "./ui.js";

montarMenu();

const busca = document.getElementById("busca");
const status = document.getElementById("status");
const linhas = document.getElementById("linhas");
const modal = document.getElementById("modal");
const form = document.getElementById("formulario");
const modalErro = document.getElementById("modal-erro");
const CAMPOS = ["documento", "razaoSocial", "nomeFantasia", "telefone", "email"];

let editandoId = null; // null = cadastro novo
let fornecedores = [];

prepararModal(modal);
atualizarIcones();
carregar();

// A busca roda sozinha quando o usuário para de digitar
busca.addEventListener("input", aoParar(carregar));
status.addEventListener("change", carregar);
document.getElementById("btn-novo").addEventListener("click", () => abrir(null));

async function carregar() {
  const consulta = new URLSearchParams({ busca: busca.value.trim(), status: status.value });
  try {
    fornecedores = await api(`/fornecedores?${consulta}`);
    linhas.innerHTML = fornecedores.length
      ? fornecedores.map(linha).join("")
      : `<tr><td colspan="6" class="tabela-vazia">Nenhum fornecedor encontrado.</td></tr>`;
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Não foi possível carregar os fornecedores.</td></tr>`;
    avisar(erro.message, "erro");
  }
  atualizarIcones();
}

function linha(f) {
  return `
    <tr>
      <td>
        <div class="user-cell">
          <div class="user-avatar-table">${escapar(iniciais(f.razaoSocial))}</div>
          <div class="user-info-text">
            <span class="name">${escapar(f.razaoSocial)}</span>
            <span class="email">${escapar(f.email || f.nomeFantasia || "—")}</span>
          </div>
        </div>
      </td>
      <td class="nowrap">${escapar(f.documentoFormatado)}</td>
      <td class="nowrap">${escapar(f.telefone || "—")}</td>
      <td>${f.ativo
        ? '<span class="badge badge-active">Ativo</span>'
        : '<span class="badge badge-inactive">Inativo</span>'}</td>
      <td class="nowrap texto-secundario">${formatarData(f.criadoEm)}</td>
      <td class="acoes">
        <div class="action-buttons">
          <button type="button" class="btn-icon" title="Editar" data-acao="editar" data-id="${f.id}">
            <i data-lucide="pencil"></i>
          </button>
          ${f.ativo
            ? `<button type="button" class="btn-icon danger" title="Inativar" data-acao="status" data-id="${f.id}">
                 <i data-lucide="power"></i></button>`
            : `<button type="button" class="btn-icon success" title="Reativar" data-acao="status" data-id="${f.id}">
                 <i data-lucide="rotate-ccw"></i></button>`}
        </div>
      </td>
    </tr>`;
}

// Botões de ação de cada linha
linhas.addEventListener("click", async (evento) => {
  const botao = evento.target.closest("button[data-acao]");
  if (!botao) return;
  const fornecedor = fornecedores.find((f) => String(f.id) === botao.dataset.id);
  if (!fornecedor) return;

  if (botao.dataset.acao === "editar") {
    abrir(fornecedor);
    return;
  }

  botao.disabled = true;
  try {
    const f = await api(`/fornecedores/${fornecedor.id}/status`, { metodo: "PATCH", corpo: { ativo: !fornecedor.ativo } });
    avisar(`Fornecedor "${f.razaoSocial}" ${f.ativo ? "reativado" : "inativado"}.`);
    await carregar();
  } catch (erro) {
    avisar(erro.message, "erro");
    botao.disabled = false;
  }
});

/** Abre o modal: vazio para cadastrar, preenchido para editar. */
function abrir(fornecedor) {
  editandoId = fornecedor?.id ?? null;
  form.reset();
  limparErros(form, modalErro);
  document.getElementById("modal-titulo").textContent = fornecedor ? "Editar Fornecedor" : "Novo Fornecedor";
  if (fornecedor) {
    form.documento.value = fornecedor.documentoFormatado;
    for (const campo of CAMPOS.slice(1)) form[campo].value = fornecedor[campo] ?? "";
  }
  abrirModal(modal);
}

form.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(form, modalErro);
  const dados = Object.fromEntries(CAMPOS.map((campo) => [campo, form[campo].value.trim()]));
  const botao = form.querySelector("button[type=submit]");
  botao.disabled = true;

  try {
    const f = editandoId
      ? await api(`/fornecedores/${editandoId}`, { metodo: "PUT", corpo: dados })
      : await api("/fornecedores", { metodo: "POST", corpo: dados });
    fecharModal(modal);
    avisar(`Fornecedor "${f.razaoSocial}" ${editandoId ? "atualizado" : "cadastrado"}.`);
    await carregar();
  } catch (erro) {
    mostrarErros(form, modalErro, erro);
  } finally {
    botao.disabled = false;
  }
});
