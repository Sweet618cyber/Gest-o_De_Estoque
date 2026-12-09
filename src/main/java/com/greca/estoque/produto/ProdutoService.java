package com.greca.estoque.produto;

import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.RegraNegocioException;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));
    }

    @Transactional
    public Produto criar(ProdutoForm form) {
        String codigo = form.getCodigo().trim().toUpperCase(Locale.ROOT);
        if (repository.existsByCodigo(codigo)) {
            throw new RegraNegocioException("codigo", "Já existe um produto com este código");
        }
        Produto produto = new Produto(codigo, form.getNome().trim(), form.getUnidade(),
                limpar(form.getCategoria()), form.getEstoqueMinimo());
        return repository.save(produto);
    }

    /**
     * O código não é alterado na edição. A troca de unidade será bloqueada quando o produto
     * tiver movimentação de estoque (regra que entra junto com o módulo de estoque).
     */
    @Transactional
    public Produto atualizar(Long id, ProdutoForm form) {
        Produto produto = buscar(id);
        produto.atualizar(form.getNome().trim(), form.getUnidade(), limpar(form.getCategoria()),
                form.getEstoqueMinimo());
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
