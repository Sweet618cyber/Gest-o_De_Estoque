// Sessão de login guardada no navegador: o JWT de login e os dados de quem entrou.

const CHAVE = "estoque-greca:sessao";

/** { token, usuario: { id, nome, login, perfil, trocarSenha } } ou null. */
export function sessao() {
  try {
    return JSON.parse(localStorage.getItem(CHAVE));
  } catch {
    return null;
  }
}

export function guardarSessao(dados) {
  localStorage.setItem(CHAVE, JSON.stringify(dados));
}

export function limparSessao() {
  localStorage.removeItem(CHAVE);
}

/**
 * Lê o conteúdo do JWT (a parte do meio, em base64) sem conferir a assinatura: quem confere é o backend.
 * Serve só para a tela saber, antes de chamar a API, se o login já venceu.
 */
export function conteudoDoJwt(token) {
  try {
    const base64 = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const json = decodeURIComponent(
      [...atob(base64)].map((c) => "%" + c.charCodeAt(0).toString(16).padStart(2, "0")).join("")
    );
    return JSON.parse(json);
  } catch {
    return null;
  }
}

/** Tem login e o JWT ainda não venceu (campo exp, em segundos). */
export function logado() {
  const token = sessao()?.token;
  const conteudo = token && conteudoDoJwt(token);
  return !!conteudo?.exp && conteudo.exp * 1000 > Date.now();
}

export const ehAdmin = () => sessao()?.usuario?.perfil === "ADMIN";

/** Vai para a tela de login, lembrando a página atual para voltar depois. */
export function irParaLogin() {
  const aqui = location.pathname.split("/").pop() || "index.html";
  const volta = aqui === "login.html" ? "" : `?volta=${encodeURIComponent(aqui + location.search)}`;
  location.replace(`login.html${volta}`);
}
