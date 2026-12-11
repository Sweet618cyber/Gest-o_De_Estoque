// Tela de Usuários (só administradores): cadastrar, editar, inativar e redefinir senha.

import { api } from "./api.js";
import { sessao } from "./sessao.js";
import {
  abrirModal, atualizarIcones, avisar, escapar, fecharModal,
  limparErros, montarMenu, mostrarErros, prepararModal,
} from "./ui.js";

montarMenu();

const linhas = document.getElementById("linhas");
const modal = document.getElementById("modal");
const form = document.getElementById("formulario");
const erroModal = document.getElementById("modal-erro");
const modalSenha = document.getElementById("modal-senha");
const formSenha = document.getElementById("form-senha");
const erroSenha = document.getElementById("senha-erro");

const meuId = sessao()?.usuario?.id;
let usuarios = [];
let editando = null;
let redefinindo = null;

prepararModal(modal);
prepararModal(modalSenha);
atualizarIcones();
carregar();

async function carregar() {
  try {
    usuarios = await api("/usuarios");
    desenhar();
  } catch (erro) {
    linhas.innerHTML = `<tr><td colspan="4" class="tabela-vazia">Não foi possível carregar os usuários.</td></tr>`;
    avisar(erro.message, "erro");
  }
}

function desenhar() {
  linhas.innerHTML = usuarios.map(linha).join("");
  atualizarIcones();
}

function linha(u) {
  const eu = u.id === meuId;
  const perfil = u.perfil === "ADMIN"
    ? '<span class="badge badge-role">Administrador</span>'
    : '<span class="badge badge-warning">Colaborador</span>';
  const situacao = !u.ativo
    ? '<span class="badge badge-inactive">Inativo</span>'
    : u.bloqueado
      ? '<span class="badge badge-inactive" title="Muitas senhas erradas. Redefina a senha para liberar">Bloqueado</span>'
      : u.trocarSenha
        ? '<span class="badge badge-warning" title="Ainda não criou a própria senha">Senha provisória</span>'
        : '<span class="badge badge-active">Ativo</span>';
  const status = eu
    ? ""
    : `<button type="button" class="btn-icon" data-acao="status" title="${u.ativo ? "Inativar" : "Reativar"}">
         <i data-lucide="${u.ativo ? "power" : "rotate-ccw"}"></i></button>`;
  return `
    <tr data-id="${u.id}" class="${u.ativo ? "" : "linha-inativa"}">
      <td>
        <div class="user-info-text">
          <span class="name">${escapar(u.nome)}${eu ? " <small>(você)</small>" : ""}</span>
          <span class="email">${escapar(u.login)}</span>
        </div>
      </td>
      <td>${perfil}</td>
      <td>${situacao}</td>
      <td class="acoes">
        <div class="action-buttons">
          <button type="button" class="btn-icon" data-acao="editar" title="Editar"><i data-lucide="pencil"></i></button>
          ${eu ? "" : `<button type="button" class="btn-icon" data-acao="senha" title="Redefinir senha"><i data-lucide="key-round"></i></button>`}
          ${status}
        </div>
      </td>
    </tr>`;
}

/* ---------- Novo / editar ---------- */

document.getElementById("btn-novo").addEventListener("click", () => abrirFormulario(null));

function abrirFormulario(usuario) {
  editando = usuario;
  form.reset();
  limparErros(form, erroModal);
  document.getElementById("modal-titulo").textContent = usuario ? "Editar Usuário" : "Novo Usuário";
  form.login.readOnly = !!usuario;
  document.getElementById("aviso-login").hidden = !usuario;
  document.getElementById("grupo-senha").hidden = !!usuario;
  if (usuario) {
    form.nome.value = usuario.nome;
    form.login.value = usuario.login;
    form.perfil.value = usuario.perfil;
  }
  abrirModal(modal);
}

form.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(form, erroModal);
  const dados = { nome: form.nome.value.trim(), perfil: form.perfil.value };
  const botao = form.querySelector("button[type=submit]");
  botao.disabled = true;
  try {
    if (editando) {
      await api(`/usuarios/${editando.id}`, { metodo: "PUT", corpo: dados });
      avisar(`Usuário "${dados.nome}" atualizado.`);
    } else {
      const novo = await api("/usuarios", {
        metodo: "POST",
        corpo: { ...dados, login: form.login.value.trim(), senha: form.senha.value },
      });
      avisar(`Usuário "${novo.nome}" cadastrado. Passe o usuário "${novo.login}" e a senha provisória para a pessoa.`);
    }
    fecharModal(modal);
    carregar();
  } catch (erro) {
    mostrarErros(form, erroModal, erro);
  } finally {
    botao.disabled = false;
  }
});

/* ---------- Redefinir senha ---------- */

function abrirRedefinir(usuario) {
  redefinindo = usuario;
  formSenha.reset();
  limparErros(formSenha, erroSenha);
  document.getElementById("senha-usuario").innerHTML =
    `<strong>${escapar(usuario.nome)}</strong>${escapar(usuario.login)}`;
  abrirModal(modalSenha);
}

formSenha.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(formSenha, erroSenha);
  const botao = formSenha.querySelector("button[type=submit]");
  botao.disabled = true;
  try {
    await api(`/usuarios/${redefinindo.id}/senha`, { metodo: "POST", corpo: { senha: formSenha.senha.value } });
    fecharModal(modalSenha);
    avisar(`Senha de "${redefinindo.nome}" redefinida. Passe a senha provisória para a pessoa.`);
    carregar();
  } catch (erro) {
    mostrarErros(formSenha, erroSenha, erro);
  } finally {
    botao.disabled = false;
  }
});

/* ---------- Ações da tabela ---------- */

linhas.addEventListener("click", async (evento) => {
  const botao = evento.target.closest("button[data-acao]");
  if (!botao) return;
  const usuario = usuarios.find((u) => String(u.id) === botao.closest("tr").dataset.id);
  if (!usuario) return;

  if (botao.dataset.acao === "editar") return abrirFormulario(usuario);
  if (botao.dataset.acao === "senha") return abrirRedefinir(usuario);

  const ativo = !usuario.ativo;
  if (!ativo && !confirm(`Inativar "${usuario.nome}"? A pessoa não vai mais conseguir entrar no sistema.`)) return;
  botao.disabled = true;
  try {
    await api(`/usuarios/${usuario.id}/status`, { metodo: "PATCH", corpo: { ativo } });
    avisar(`Usuário "${usuario.nome}" ${ativo ? "reativado" : "inativado"}.`);
    carregar();
  } catch (erro) {
    avisar(erro.message, "erro");
    botao.disabled = false;
  }
});
