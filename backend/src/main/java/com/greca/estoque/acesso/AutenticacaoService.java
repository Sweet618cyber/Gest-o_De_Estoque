package com.greca.estoque.acesso;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.greca.estoque.shared.NaoAutenticadoException;
import com.greca.estoque.shared.RegraNegocioException;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login (gera o JWT), sair, troca de senha e validação do JWT de cada requisição. */
@Service
@Transactional(readOnly = true)
public class AutenticacaoService {

    private static final String MENSAGEM_LOGIN_INVALIDO = "Usuário ou senha inválidos";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    /** Usado quando o usuário não existe, para a resposta demorar o mesmo que uma senha errada. */
    private final String hashDeMentira;

    public AutenticacaoService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
        this.hashDeMentira = encoder.encode("senha-que-nao-existe");
    }

    /** As tentativas erradas precisam ficar gravadas mesmo com o erro 401: por isso o noRollbackFor. */
    @Transactional(noRollbackFor = NaoAutenticadoException.class)
    public AcessoDtos.LoginResponse login(AcessoDtos.Login req) {
        LocalDateTime agora = LocalDateTime.now();
        Usuario usuario = usuarios.findByLogin(normalizarLogin(req.login())).orElse(null);
        if (usuario == null) {
            encoder.matches(req.senha(), hashDeMentira);
            throw new NaoAutenticadoException(MENSAGEM_LOGIN_INVALIDO);
        }
        if (usuario.estaBloqueado(agora)) {
            throw new NaoAutenticadoException("Muitas senhas erradas seguidas. Tente de novo em "
                    + Usuario.MINUTOS_BLOQUEIO + " minutos ou peça ao administrador para redefinir sua senha");
        }
        if (!encoder.matches(req.senha(), usuario.getSenhaHash())) {
            usuario.registrarFalha(agora);
            throw new NaoAutenticadoException(MENSAGEM_LOGIN_INVALIDO);
        }
        if (!usuario.isAtivo()) {
            throw new NaoAutenticadoException("Usuário inativo. Fale com o administrador");
        }
        usuario.desbloquear();
        return resposta(usuario);
    }

    /**
     * Valida o JWT de uma requisição. Além da assinatura e da validade, confere no banco se o usuário
     * continua ativo e se o token não foi invalidado (sair, inativar, troca de senha).
     */
    public UsuarioLogado autenticar(String token) {
        DecodedJWT decodificado = jwt.validar(token);
        Long id;
        try {
            id = Long.valueOf(decodificado.getSubject());
        } catch (NumberFormatException e) {
            throw new NaoAutenticadoException("Login inválido. Entre de novo");
        }
        Integer versao = decodificado.getClaim("ver").asInt();
        return usuarios.findById(id)
                .filter(Usuario::isAtivo)
                .filter(u -> versao != null && versao == u.getVersaoToken())
                .map(UsuarioLogado::de)
                .orElseThrow(() -> new NaoAutenticadoException("Sua sessão expirou. Entre de novo"));
    }

    /** Sair: invalida os tokens deste usuário (em todos os navegadores). */
    @Transactional
    public void logout(UsuarioLogado eu) {
        usuarios.findById(eu.id()).ifPresent(Usuario::invalidarTokens);
    }

    /** Troca a própria senha. Os tokens antigos deixam de valer; devolve um JWT novo para continuar logado. */
    @Transactional
    public AcessoDtos.LoginResponse trocarSenha(UsuarioLogado eu, AcessoDtos.TrocarSenha req) {
        Usuario usuario = usuarios.findById(eu.id()).orElseThrow(() -> new NaoAutenticadoException("Entre de novo"));
        if (!encoder.matches(req.senhaAtual(), usuario.getSenhaHash())) {
            throw new RegraNegocioException("senhaAtual", "Senha atual incorreta");
        }
        if (req.senhaAtual().equals(req.novaSenha())) {
            throw new RegraNegocioException("novaSenha", "A nova senha precisa ser diferente da atual");
        }
        usuario.definirSenha(encoder.encode(req.novaSenha()));
        usuarios.flush();
        return resposta(usuario);
    }

    public AcessoDtos.UsuarioResponse eu(UsuarioLogado eu) {
        return usuarios.findById(eu.id()).map(AcessoDtos.UsuarioResponse::de)
                .orElseThrow(() -> new NaoAutenticadoException("Entre de novo"));
    }

    /** Gera um JWT para o usuário. Usado também pelos testes. */
    public String gerarToken(Usuario usuario) {
        return jwt.gerar(usuario);
    }

    private AcessoDtos.LoginResponse resposta(Usuario usuario) {
        return new AcessoDtos.LoginResponse(jwt.gerar(usuario), AcessoDtos.UsuarioResponse.de(usuario));
    }

    static String normalizarLogin(String login) {
        return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
    }
}
