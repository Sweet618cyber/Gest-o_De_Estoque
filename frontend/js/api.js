import { API_URL } from "./config.js";

/** Erro devolvido pela API. `erros` traz a mensagem de cada campo, ex.: { documento: "CPF/CNPJ inválido" }. */
export class ErroApi extends Error {
  constructor(status, corpo) {
    super(corpo?.mensagem || `Erro ${status} ao falar com o servidor`);
    this.status = status;
    this.erros = corpo?.erros || {};
  }
}

/**
 * Chama a API e devolve o JSON da resposta.
 * Ex.: await api("/fornecedores", { metodo: "POST", corpo: { ... } })
 */
export async function api(caminho, { metodo = "GET", corpo } = {}) {
  let resposta;
  try {
    resposta = await fetch(API_URL + caminho, {
      method: metodo,
      headers: corpo !== undefined ? { "Content-Type": "application/json" } : {},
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
    throw new ErroApi(resposta.status, dados);
  }
  return dados;
}
