package com.greca.estoque.acesso;

import com.greca.estoque.shared.SemPermissaoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Roda antes de cada chamada /api/**: exige login e confere o perfil.
 * <ul>
 *   <li>Livre: só POST /api/auth/login.</li>
 *   <li>Senha provisória: só deixa ver/trocar a senha e sair, até a pessoa trocar.</li>
 *   <li>Só ADMIN: usuários, cadastro/edição de produtos, ajuste e inventário.</li>
 *   <li>Qualquer logado: consultar produtos, entrada, saída e os registros.</li>
 * </ul>
 */
@Component
public class ControleDeAcesso implements HandlerInterceptor {

    private final AutenticacaoService autenticacao;

    public ControleDeAcesso(AutenticacaoService autenticacao) {
        this.autenticacao = autenticacao;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        String metodo = request.getMethod();
        if (caminho.equals("/api/auth/login")) {
            return true;
        }

        UsuarioLogado eu = autenticacao.autenticar(token(request.getHeader(HttpHeaders.AUTHORIZATION)));
        request.setAttribute(UsuarioLogado.ATRIBUTO, eu);

        if (eu.trocarSenha() && !caminho.startsWith("/api/auth/")) {
            throw new SemPermissaoException("Troque a sua senha provisória antes de continuar");
        }
        if (!eu.admin() && soAdmin(caminho, metodo)) {
            throw new SemPermissaoException("Só administradores podem fazer isso");
        }
        return true;
    }

    private static boolean soAdmin(String caminho, String metodo) {
        return caminho.startsWith("/api/usuarios")
                || (caminho.startsWith("/api/produtos") && !metodo.equals("GET"))
                || (caminho.startsWith("/api/estoque/") && caminho.endsWith("/ajuste"))
                || caminho.startsWith("/api/inventario");
    }

    /** "Bearer abc123" → "abc123". */
    static String token(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return authorization.substring(7).trim();
    }
}
