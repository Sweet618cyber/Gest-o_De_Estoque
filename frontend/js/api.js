import { API_URL } from "./config.js";
import { irParaLogin, limparSessao, sessao } from "./sessao.js";

/** Erro devolvido pela API. `erros` traz a mensagem de cada campo, ex.: { codigo: "Já existe um produto com este código" }. */
export class ErroApi extends Error {
  constructor(status, corpo) {
    super(corpo?.mensagem || `Erro ${status} ao falar com o servidor`);
    this.status = status;
    this.erros = corpo?.erros || {};
  }
}

/**
 * Chama a API e devolve o JSON da resposta.
 * Ex.: await api("/produtos", { metodo: "POST", corpo: { ... } })
 */
export async function api(caminho, { metodo = "GET", corpo } = {}) {
  let resposta;
  try {
    resposta = await fetch(API_URL + caminho, {
      method: metodo,
      headers: cabecalhos(corpo),
      body: corpo !== undefined ? JSON.stringify(corpo) : undefined,
    });
  } catch {
    throw new ErroApi(0, { mensagem: "Não foi possível conectar à API. Confira se o backend está rodando." });
  }

  const texto = await resposta.text();
  let dados = null;
  if (texto) {
    try {
      dados = JSON.parse(texto);
    } catch {
      dados = null;
    }
  }

  if (!resposta.ok) {
    // Sessão vencida ou inválida: volta para o login (menos na própria tentativa de login)
    if (resposta.status === 401 && caminho !== "/auth/login") {
      limparSessao();
      irParaLogin();
    }
    // Senha provisória ainda não trocada
    if (resposta.status === 403 && dados?.mensagem?.includes("senha provisória")) {
      location.replace("login.html");
    }
    throw new ErroApi(resposta.status, dados);
  }
  return dados;
}

function cabecalhos(corpo) {
  const h = {};
  if (corpo !== undefined) h["Content-Type"] = "application/json";
  const token = sessao()?.token;
  if (token) h.Authorization = `Bearer ${token}`;
  return h;
}

/**
 * Baixa um arquivo da API (ex.: planilha do Excel) com o login, e salva no computador.
 * O nome vem do cabeçalho Content-Disposition; se não vier, usa `nomePadrao`.
 */
export async function baixar(caminho, nomePadrao) {
  let resposta;
  try {
    resposta = await fetch(API_URL + caminho, { headers: cabecalhos() });
  } catch {
    throw new ErroApi(0, { mensagem: "Não foi possível conectar à API. Confira se o backend está rodando." });
  }
  if (!resposta.ok) {
    let dados = null;
    try {
      dados = await resposta.json();
    } catch {
      dados = null;
    }
    if (resposta.status === 401) {
      limparSessao();
      irParaLogin();
    }
    throw new ErroApi(resposta.status, dados);
  }
  const disposicao = resposta.headers.get("Content-Disposition") ?? "";
  const nome = /filename="?([^";]+)"?/i.exec(disposicao)?.[1] ?? nomePadrao;
  const url = URL.createObjectURL(await resposta.blob());
  const link = Object.assign(document.createElement("a"), { href: url, download: nome });
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  return nome;
}
