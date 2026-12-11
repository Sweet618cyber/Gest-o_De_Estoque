package com.greca.estoque.acesso;

import com.greca.estoque.shared.NaoEncontradoException;
import com.greca.estoque.shared.RegraNegocioException;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro de usuários (só administradores chegam aqui). */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    public List<AcessoDtos.UsuarioResponse> listar() {
        return usuarios.findAllByOrderByAtivoDescNomeAsc().stream().map(AcessoDtos.UsuarioResponse::de).toList();
    }

    @Transactional
    public AcessoDtos.UsuarioResponse criar(AcessoDtos.NovoUsuario req) {
        String login = AutenticacaoService.normalizarLogin(req.login());
        if (usuarios.existsByLogin(login)) {
            throw new RegraNegocioException("login", "Já existe um usuário com este login");
        }
        Usuario usuario = new Usuario(req.nome().trim(), login, encoder.encode(req.senha()), req.perfil());
        return AcessoDtos.UsuarioResponse.de(usuarios.save(usuario));
    }

    @Transactional
    public AcessoDtos.UsuarioResponse atualizar(UsuarioLogado eu, Long id, AcessoDtos.EditarUsuario req) {
        Usuario usuario = buscar(id);
        if (usuario.getPerfil() == Perfil.ADMIN && req.perfil() != Perfil.ADMIN) {
            if (usuario.getId().equals(eu.id())) {
                throw new RegraNegocioException("perfil", "Você não pode tirar o seu próprio acesso de administrador");
            }
            garantirOutroAdmin(usuario);
        }
        usuario.atualizar(req.nome().trim(), req.perfil());
        return AcessoDtos.UsuarioResponse.de(usuario);
    }

    @Transactional
    public AcessoDtos.UsuarioResponse alterarStatus(UsuarioLogado eu, Long id, boolean ativo) {
        Usuario usuario = buscar(id);
        if (ativo) {
            usuario.ativar();
        } else {
            if (usuario.getId().equals(eu.id())) {
                throw new RegraNegocioException("Você não pode inativar o seu próprio usuário");
            }
            if (usuario.getPerfil() == Perfil.ADMIN) {
                garantirOutroAdmin(usuario);
            }
            usuario.inativar(); // também invalida os JWT da pessoa
        }
        return AcessoDtos.UsuarioResponse.de(usuario);
    }

    /** Para quem esqueceu a senha: o admin define uma provisória, e a pessoa troca no próximo login. */
    @Transactional
    public AcessoDtos.UsuarioResponse redefinirSenha(Long id, AcessoDtos.RedefinirSenha req) {
        Usuario usuario = buscar(id);
        usuario.definirSenhaProvisoria(encoder.encode(req.senha())); // também invalida os JWT da pessoa
        return AcessoDtos.UsuarioResponse.de(usuario);
    }

    /** O sistema nunca fica sem nenhum administrador ativo. */
    private void garantirOutroAdmin(Usuario usuario) {
        if (usuario.isAtivo() && usuarios.countByPerfilAndAtivoTrue(Perfil.ADMIN) <= 1) {
            throw new RegraNegocioException("perfil", "Este é o único administrador ativo. Torne outro usuário administrador antes");
        }
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }
}
