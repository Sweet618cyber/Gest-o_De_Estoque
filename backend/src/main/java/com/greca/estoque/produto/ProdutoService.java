package com.greca.estoque.produto;

import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.NaoEncontradoException;
import com.greca.estoque.shared.RegraNegocioException;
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
        Produto produto = new Produto(codigo, req.nome().trim(), req.unidade(),
                limpar(req.categoria()), req.estoqueMinimo());
        return repository.save(produto);
    }

    /**
     * O código não é alterado na edição (o valor enviado é ignorado). A troca de unidade será
     * bloqueada quando o produto tiver movimentação de estoque (regra que entra com o módulo de estoque).
     */
    @Transactional
    public Produto atualizar(Long id, ProdutoRequest req) {
        Produto produto = buscar(id);
        produto.atualizar(req.nome().trim(), req.unidade(), limpar(req.categoria()), req.estoqueMinimo());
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

    private static String limpar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
