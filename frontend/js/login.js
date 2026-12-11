// Tela de login e de troca de senha (obrigatória quando a senha é provisória).

import { api } from "./api.js";
import { guardarSessao, limparSessao, logado, sessao } from "./sessao.js";
import { atualizarIcones, limparErros, mostrarErros } from "./ui.js";

const etapaLogin = document.getElementById("etapa-login");
const etapaSenha = document.getElementById("etapa-senha");
const formLogin = document.getElementById("form-login");
const formSenha = document.getElementById("form-senha");
const erroLogin = document.getElementById("login-erro");
const erroSenha = document.getElementById("senha-erro");
const params = new URLSearchParams(location.search);

/** Senha digitada no login, para não pedir de novo como "senha atual" logo em seguida. */
let senhaDoLogin = null;

atualizarIcones();
iniciar();

function iniciar() {
  const atual = logado() ? sessao() : null;
  if (!atual) limparSessao();
  if (atual?.token && atual.usuario.trocarSenha) {
    mostrarTrocaDeSenha(true);
  } else if (atual?.token && params.has("trocar")) {
    mostrarTrocaDeSenha(false);
  } else if (atual?.token) {
    seguir();
  } else {
    formLogin.login.focus();
  }
}

/** Depois de entrar: volta para a página que a pessoa tentou abrir (só páginas deste site). */
function seguir() {
  const volta = params.get("volta") ?? "";
  const seguro = /^[a-z-]+\.html(\?[^#]*)?$/i.test(volta) && !volta.startsWith("login.html");
  location.replace(seguro ? volta : "index.html");
}

function mostrarTrocaDeSenha(obrigatoria) {
  etapaLogin.hidden = true;
  etapaSenha.hidden = false;
  formSenha.elements["usuario-oculto"].value = sessao()?.usuario?.login ?? "";
  document.getElementById("senha-titulo").textContent = obrigatoria ? "Crie a sua senha" : "Trocar senha";
  document.getElementById("senha-texto").textContent = obrigatoria
    ? "A sua senha atual é provisória. Escolha uma senha só sua para continuar."
    : "Informe a senha atual e escolha a nova.";
  document.getElementById("link-voltar").hidden = obrigatoria;
  // Acabou de digitar a senha provisória no login: não precisa digitar de novo
  document.getElementById("grupo-senha-atual").hidden = senhaDoLogin !== null;
  atualizarIcones();
  (senhaDoLogin !== null ? formSenha.novaSenha : formSenha.senhaAtual).focus();
}

formLogin.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(formLogin, erroLogin);
  const dados = { login: formLogin.login.value.trim(), senha: formLogin.senha.value };
  const botao = formLogin.querySelector("button[type=submit]");
  botao.disabled = true;
  try {
    const resposta = await api("/auth/login", { metodo: "POST", corpo: dados });
    guardarSessao(resposta);
    if (resposta.usuario.trocarSenha) {
      senhaDoLogin = dados.senha;
      mostrarTrocaDeSenha(true);
    } else {
      seguir();
    }
  } catch (erro) {
    mostrarErros(formLogin, erroLogin, erro);
    formLogin.senha.value = "";
    if (!Object.keys(erro.erros).length) formLogin.senha.focus();
  } finally {
    botao.disabled = false;
  }
});

formSenha.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  limparErros(formSenha, erroSenha);
  if (formSenha.novaSenha.value !== formSenha.confirmar.value) {
    mostrarErros(formSenha, erroSenha, { erros: { confirmar: "As duas senhas não são iguais" } });
    return;
  }
  const dados = {
    senhaAtual: senhaDoLogin ?? formSenha.senhaAtual.value,
    novaSenha: formSenha.novaSenha.value,
  };
  const botao = formSenha.querySelector("button[type=submit]");
  botao.disabled = true;
  try {
    // A troca de senha devolve um JWT novo (o antigo deixa de valer)
    guardarSessao(await api("/auth/senha", { metodo: "POST", corpo: dados }));
    senhaDoLogin = null;
    seguir();
  } catch (erro) {
    // Se a "senha atual" veio do login e deu erro nela, mostra o campo para digitar
    if (erro.erros?.senhaAtual) {
      senhaDoLogin = null;
      document.getElementById("grupo-senha-atual").hidden = false;
    }
    mostrarErros(formSenha, erroSenha, erro);
  } finally {
    botao.disabled = false;
  }
});

document.getElementById("btn-sair").addEventListener("click", async () => {
  try {
    await api("/auth/logout", { metodo: "POST" });
  } catch {
    // sai deste navegador mesmo assim
  }
  limparSessao();
  location.replace("login.html");
});

// Olho: mostra/esconde a senha
document.querySelectorAll("[data-ver]").forEach((botao) =>
  botao.addEventListener("click", () => {
    const campo = document.getElementById(botao.dataset.ver);
    const mostrar = campo.type === "password";
    campo.type = mostrar ? "text" : "password";
    botao.title = mostrar ? "Esconder senha" : "Mostrar senha";
    botao.innerHTML = `<i data-lucide="${mostrar ? "eye-off" : "eye"}"></i>`;
    atualizarIcones();
  })
);
