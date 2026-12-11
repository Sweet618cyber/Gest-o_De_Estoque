package com.greca.estoque.acesso;

import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Cria um usuário já com a senha definitiva e devolve um JWT de login dele, para os testes da API. */
public final class UsuariosDeTeste {

    private UsuariosDeTeste() {
    }

    public static String token(ApplicationContext contexto, String nome, String login, Perfil perfil) {
        UsuarioRepository usuarios = contexto.getBean(UsuarioRepository.class);
        PasswordEncoder encoder = contexto.getBean(PasswordEncoder.class);
        Usuario usuario = new Usuario(nome, login, "x", perfil);
        usuario.definirSenha(encoder.encode("senha-de-teste"));
        usuarios.save(usuario);
        return contexto.getBean(AutenticacaoService.class).gerarToken(usuario);
    }

    /** Ex.: Authorization: Bearer abc... */
    public static String bearer(String token) {
        return "Bearer " + token;
    }
}
