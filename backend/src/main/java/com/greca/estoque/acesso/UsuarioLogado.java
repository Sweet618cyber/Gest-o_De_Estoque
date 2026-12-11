package com.greca.estoque.acesso;

/**
 * Quem está fazendo a requisição. O {@link ControleDeAcesso} coloca no request; os controllers recebem com
 * {@code @RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu}.
 */
public record UsuarioLogado(Long id, String nome, String login, Perfil perfil, boolean trocarSenha) {

    public static final String ATRIBUTO = "usuarioLogado";

    static UsuarioLogado de(Usuario u) {
        return new UsuarioLogado(u.getId(), u.getNome(), u.getLogin(), u.getPerfil(), u.isTrocarSenha());
    }

    public boolean admin() {
        return perfil == Perfil.ADMIN;
    }
}
