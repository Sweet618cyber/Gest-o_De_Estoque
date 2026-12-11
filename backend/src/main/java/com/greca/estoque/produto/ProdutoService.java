package com.greca.estoque.produto;

import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.NaoEncontradoException;
import com.greca.estoque.shared.RegraNegocioException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    public List<Produto> listar(String busca, FiltroStatus status) {
        String termo = FiltroStatus.padraoBusca(busca);
        return switch (status) {
            case ATIVOS -> repository.buscarPorStatus(termo, true);
            case INATIVOS -> repository.buscarPorStatus(termo, false);
            case TODOS -> repository.buscar(termo);
        };
    }

    public List<String> categorias() {
        return repository.listarCategorias();
    }

    public Produto buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
    }

    @Transactional
    public Produto criar(ProdutoRequest req) {
        String codigo = req.codigo().trim().toUpperCase(Locale.ROOT);
        if (repository.existsByCodigo(codigo)) {
            throw new RegraNegocioException("codigo", "Já existe um produto com este código");
        }
        String link = linkValidado(req.linkCompra(), "linkCompra");
        Produto produto = new Produto(codigo, req.nome().trim(), limpar(req.categoria()));
        produto.definirLinkCompra(link);
        return repository.save(produto);
    }

    /** O código não é alterado na edição (o valor enviado é ignorado). */
    @Transactional
    public Produto atualizar(Long id, ProdutoRequest req) {
        Produto produto = buscar(id);
        String link = linkValidado(req.linkCompra(), "linkCompra");
        produto.atualizar(req.nome().trim(), limpar(req.categoria()));
        produto.definirLinkCompra(link);
        return produto;
    }

    @Transactional
    public Produto alterarStatus(Long id, boolean ativo) {
        Produto produto = buscar(id);
        if (ativo) {
            produto.ativar();
        } else {
            produto.inativar();
        }
        return produto;
    }

    /** Troca só o link (vazio remove). */
    @Transactional
    public Produto definirLinkCompra(Long id, String link) {
        Produto produto = buscar(id);
        produto.definirLinkCompra(linkValidado(link, "link"));
        return produto;
    }

    /**
     * Só aceita endereço web completo (http ou https), para o link abrir certo no navegador
     * e não servir para rodar código (ex.: "javascript:"). Vazio vira {@code null}.
     */
    private static String linkValidado(String link, String campo) {
        String valor = limpar(link);
        if (valor != null && !linkValido(valor)) {
            throw new RegraNegocioException(campo, "Informe um link completo, começando com https:// ou http://");
        }
        return valor;
    }

    private static boolean linkValido(String link) {
        try {
            URI uri = new URI(link);
            String esquema = uri.getScheme();
            return esquema != null
                    && (esquema.equalsIgnoreCase("https") || esquema.equalsIgnoreCase("http"))
                    && uri.getHost() != null && uri.getHost().contains(".");
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static String limpar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
