package com.greca.estoque.acesso;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** Corpos de requisição e resposta de login e usuários. */
public final class AcessoDtos {

    private AcessoDtos() {
    }

    /** BCrypt só considera os primeiros 72 bytes; por isso o limite. */
    static final int SENHA_MIN = 8;
    static final int SENHA_MAX = 72;

    public record Login(
            @NotBlank(message = "Informe o usuário") String login,
            @NotBlank(message = "Informe a senha") String senha) {
    }

    public record LoginResponse(String token, UsuarioResponse usuario) {
    }

    public record TrocarSenha(
            @NotBlank(message = "Informe a senha atual") String senhaAtual,

            @NotBlank(message = "Informe a nova senha")
            @Size(min = SENHA_MIN, max = SENHA_MAX, message = "A senha precisa ter de 8 a 72 caracteres")
            String novaSenha) {
    }

    public record NovoUsuario(
            @NotBlank(message = "Informe o nome")
            @Size(max = 100, message = "Máximo de 100 caracteres")
            String nome,

            @NotBlank(message = "Informe o usuário")
            @Size(min = 3, max = 40, message = "O usuário precisa ter de 3 a 40 caracteres")
            @Pattern(regexp = "[A-Za-z0-9._-]*", message = "Use só letras, números, ponto, hífen ou sublinhado (sem espaço)")
            String login,

            @NotNull(message = "Escolha o perfil")
            Perfil perfil,

            @NotBlank(message = "Informe uma senha provisória")
            @Size(min = SENHA_MIN, max = SENHA_MAX, message = "A senha precisa ter de 8 a 72 caracteres")
            String senha) {
    }

    public record EditarUsuario(
            @NotBlank(message = "Informe o nome")
            @Size(max = 100, message = "Máximo de 100 caracteres")
            String nome,

            @NotNull(message = "Escolha o perfil")
            Perfil perfil) {
    }

    public record RedefinirSenha(
            @NotBlank(message = "Informe uma senha provisória")
            @Size(min = SENHA_MIN, max = SENHA_MAX, message = "A senha precisa ter de 8 a 72 caracteres")
            String senha) {
    }

    public record UsuarioResponse(Long id, String nome, String login, Perfil perfil, boolean ativo,
                                  boolean trocarSenha, boolean bloqueado, LocalDateTime criadoEm) {

        static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNome(), u.getLogin(), u.getPerfil(), u.isAtivo(),
                    u.isTrocarSenha(), u.estaBloqueado(LocalDateTime.now()), u.getCriadoEm());
        }
    }
}
