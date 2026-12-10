// Funções de tela usadas por todas as páginas.

const PAGINAS = [
  { id: "inicio", titulo: "Módulos", icone: "layout-grid", href: "index.html" },
  { id: "fornecedores", titulo: "Fornecedores", icone: "building-2", href: "fornecedores.html" },
  { id: "produtos", titulo: "Produtos", icone: "package", href: "produtos.html" },
  { id: "compras", titulo: "Compras", icone: "shopping-cart", href: null },
  { id: "estoque", titulo: "Estoque", icone: "box", href: null },
];

/** Monta a barra lateral no <aside id="menu" data-ativo="..."> da página. */
export function montarMenu() {
  const aside = document.getElementById("menu");
  if (!aside) return;
  const ativo = aside.dataset.ativo;
  aside.className = "sidebar";
  aside.innerHTML = `
    <div class="sidebar-header">
      <a class="marca" href="index.html">
        <span class="marca-icone"><i data-lucide="warehouse"></i></span>
        <span>
          <span class="marca-nome">Estoque Greca</span><br>
          <span class="marca-sub">Gestão de estoque</span>
        </span>
      </a>
    </div>
    <nav class="sidebar-nav">
      <span class="nav-label">Navegação Principal</span>
      ${PAGINAS.map((p) =>
        p.href
          ? `<a href="${p.href}" class="nav-item ${p.id === ativo ? "active" : ""}">
               <i data-lucide="${p.icone}"></i><span>${p.titulo}</span>
             </a>`
          : `<span class="nav-item desabilitado" title="Próxima etapa">
               <i data-lucide="${p.icone}"></i><span>${p.titulo}</span><span class="nav-tag">Em breve</span>
             </span>`
      ).join("")}
    </nav>
    <div class="sidebar-footer">Estoque Greca · v0.1</div>`;
  atualizarIcones();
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

export function formatarNumero(valor, casas = 3) {
  return Number(valor ?? 0).toLocaleString("pt-BR", { minimumFractionDigits: casas, maximumFractionDigits: casas });
}

export function formatarData(iso) {
  return iso ? new Date(iso).toLocaleDateString("pt-BR") : "—";
}

/** "Comercial Beta Ltda" → "CB" (para o avatar). */
export function iniciais(nome) {
  const palavras = String(nome ?? "").trim().split(/\s+/).filter((p) => p.length > 2 || /^[A-Z]/.test(p));
  return ((palavras[0]?.[0] ?? "") + (palavras[1]?.[0] ?? "")).toUpperCase() || "?";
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
