// Funções de tela usadas por todas as páginas.

import { api } from "./api.js";
import { ehAdmin, irParaLogin, limparSessao, logado, sessao } from "./sessao.js";

/** admin: true = só aparece (e só abre) para administradores. */
const PAGINAS = [
  { id: "inicio", titulo: "Módulos", icone: "layout-grid", href: "index.html" },
  { id: "links", titulo: "Links de Compra", icone: "link", href: "links.html", admin: true },
  { id: "estoque", titulo: "Estoque", icone: "box", href: "estoque.html" },
  { id: "movimentacoes", titulo: "Entradas e Saídas", icone: "arrow-left-right", href: "movimentacoes.html" },
  { id: "inventario", titulo: "Inventário", icone: "clipboard-check", href: "inventario.html", admin: true },
  { id: "usuarios", titulo: "Usuários", icone: "users", href: "usuarios.html", admin: true },
];

/**
 * Monta a barra lateral no <aside id="menu" data-ativo="..."> da página.
 * Também protege a página: sem login vai para o login; página de admin para colaborador volta ao início.
 * Elementos com o atributo data-so-admin somem para quem não é administrador.
 */
export function montarMenu() {
  const atual = sessao();
  // Sem login ou com o JWT vencido: nenhuma tela abre, vai direto para o login
  if (!logado()) {
    limparSessao();
    irParaLogin();
    return;
  }
  if (atual.usuario.trocarSenha) {
    location.replace("login.html");
    return;
  }
  const aside = document.getElementById("menu");
  if (!aside) return;
  const ativo = aside.dataset.ativo;
  const admin = ehAdmin();
  if (!admin && PAGINAS.find((p) => p.id === ativo)?.admin) {
    location.replace("index.html");
    return;
  }
  if (!admin) document.querySelectorAll("[data-so-admin]").forEach((el) => el.remove());

  const { nome, perfil } = atual.usuario;
  aside.className = "sidebar";
  aside.innerHTML = `
    <div class="sidebar-header">
      <a class="marca" href="index.html">
        <img class="marca-logo" src="img/logo-greca.jpg" alt="Greca Asfaltos">
        <span>
          <span class="marca-nome">Estoque Greca</span><br>
          <span class="marca-sub">Gestão de estoque</span>
        </span>
      </a>
    </div>
    <nav class="sidebar-nav">
      <span class="nav-label">Navegação Principal</span>
      ${PAGINAS.filter((p) => admin || !p.admin).map((p) => `
        <a href="${p.href}" class="nav-item ${p.id === ativo ? "active" : ""}" title="${p.titulo}">
          <i data-lucide="${p.icone}"></i><span>${p.titulo}</span>
        </a>`).join("")}
    </nav>
    <div class="sidebar-usuario">
      <div class="sidebar-usuario-info" title="${escapar(nome)}">
        <span class="sidebar-avatar">${escapar(iniciais(nome))}</span>
        <span>
          <span class="sidebar-usuario-nome">${escapar(nome)}</span>
          <span class="sidebar-usuario-perfil">${perfil === "ADMIN" ? "Administrador" : "Colaborador"}</span>
        </span>
      </div>
      <div class="sidebar-usuario-acoes">
        <a href="login.html?trocar=1" class="nav-item" title="Trocar minha senha">
          <i data-lucide="key-round"></i><span>Trocar senha</span>
        </a>
        <button type="button" class="nav-item" id="btn-sair" title="Sair">
          <i data-lucide="log-out"></i><span>Sair</span>
        </button>
      </div>
    </div>`;
  aside.querySelector("#btn-sair").addEventListener("click", sair);
  atualizarIcones();
}

async function sair() {
  try {
    await api("/auth/logout", { metodo: "POST" });
  } catch {
    // Mesmo se a API não responder, sai deste navegador
  }
  limparSessao();
  location.replace("login.html");
}

/** "Ana Souza" → "AS". */
function iniciais(nome) {
  const partes = String(nome).trim().split(/\s+/);
  return ((partes[0]?.[0] ?? "") + (partes.length > 1 ? partes.at(-1)[0] : "")).toUpperCase();
}
/** Desenha os ícones Lucide (<i data-lucide="...">) que estiverem na página. */
export function atualizarIcones() {
  window.lucide?.createIcons();
}

/** Evita que texto vindo do banco seja interpretado como HTML. */
export function escapar(valor) {
  return String(valor ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

/** "https://www.kabum.com.br/produto/123" → "kabum.com.br" (nome da loja para mostrar na tabela). */
export function dominio(link) {
  try {
    return new URL(link).hostname.replace(/^www\./, "");
  } catch {
    return link;
  }
}

/** Espera o usuário parar de digitar antes de executar (ex.: busca). */
export function aoParar(funcao, ms = 300) {
  let timer;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => funcao(...args), ms);
  };
}

/** Aviso flutuante no canto da tela. */
export function avisar(mensagem, tipo = "sucesso") {
  document.querySelector(".toast")?.remove();
  const toast = document.createElement("div");
  toast.className = `toast ${tipo}`;
  toast.setAttribute("role", tipo === "erro" ? "alert" : "status");
  toast.innerHTML = `<i data-lucide="${tipo === "erro" ? "alert-circle" : "check-circle-2"}"></i><span></span>`;
  toast.querySelector("span").textContent = mensagem;
  document.body.appendChild(toast);
  atualizarIcones();
  setTimeout(() => toast.remove(), tipo === "erro" ? 6000 : 3500);
}

/* ---------- Modal ---------- */

/** Liga o fechamento do modal pelo Esc, pelo fundo escuro e pelos botões [data-fechar]. */
export function prepararModal(modal) {
  modal.addEventListener("click", (evento) => {
    if (evento.target === modal || evento.target.closest("[data-fechar]")) fecharModal(modal);
  });
  document.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape" && !modal.hidden) fecharModal(modal);
  });
}

export function abrirModal(modal) {
  modal.hidden = false;
  atualizarIcones();
  modal.querySelector("input:not([readonly]), select")?.focus();
}

export function fecharModal(modal) {
  modal.hidden = true;
}

/* ---------- Erros de formulário ---------- */

export function limparErros(form, caixaErro) {
  form.querySelectorAll(".invalido").forEach((campo) => campo.classList.remove("invalido"));
  form.querySelectorAll(".campo-erro").forEach((div) => (div.textContent = ""));
  caixaErro.hidden = true;
  caixaErro.textContent = "";
}

/** Mostra os erros da API embaixo de cada campo (pelo atributo name) e a mensagem geral no topo do modal. */
export function mostrarErros(form, caixaErro, erro) {
  limparErros(form, caixaErro);
  let algumCampo = false;
  for (const [nome, mensagem] of Object.entries(erro.erros || {})) {
    const campo = form.elements[nome];
    if (!campo) continue;
    campo.classList.add("invalido");
    const div = campo.closest(".form-group")?.querySelector(".campo-erro");
    if (div) div.textContent = mensagem;
    algumCampo = true;
  }
  caixaErro.textContent = algumCampo ? "Confira os campos destacados." : erro.message;
  caixaErro.hidden = false;
  if (algumCampo) form.querySelector(".invalido")?.focus();
}
