package com.greca.estoque.estoque;

import com.greca.estoque.produto.Produto;
import com.greca.estoque.produto.ProdutoRepository;
import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.NaoEncontradoException;
import com.greca.estoque.shared.RegraNegocioException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Único lugar que altera saldo e custo médio dos produtos.
 * Toda alteração grava uma movimentação junto, na mesma transação.
 */
@Service
@Transactional(readOnly = true)
public class EstoqueService {

    /** A tela de registros mostra no máximo isso; para ver mais antigos, filtre por período. */
    static final Limit LIMITE_REGISTROS = Limit.of(500);

    private final ProdutoRepository produtos;
    private final MovimentacaoRepository movimentacoes;

    public EstoqueService(ProdutoRepository produtos, MovimentacaoRepository movimentacoes) {
        this.produtos = produtos;
        this.movimentacoes = movimentacoes;
    }

    @Transactional
    public Produto entrada(Long produtoId, MovimentacaoRequests.Entrada req, String responsavel) {
        Produto produto = produtoAtivo(produtoId);
        // Sem custo informado, entra pelo custo médio atual: assim o custo médio fica como está
        BigDecimal custo = req.custoUnitario() != null ? req.custoUnitario() : produto.getCustoMedio();
        produto.registrarEntrada(req.quantidade(), custo);
        registrar(produto, TipoMovimentacao.ENTRADA, req.quantidade(), req.custoUnitario(), req.observacao(), responsavel);
        return produto;
    }

    /** O saldo nunca fica negativo: não dá para tirar mais do que existe. */
    @Transactional
    public Produto saida(Long produtoId, MovimentacaoRequests.Saida req, String responsavel) {
        Produto produto = produtoAtivo(produtoId);
        if (req.quantidade().compareTo(produto.getSaldo()) > 0) {
            throw new RegraNegocioException("quantidade",
                    "Saldo insuficiente: há só " + produto.getSaldo().stripTrailingZeros().toPlainString()
                            + " em estoque");
        }
        produto.registrarSaida(req.quantidade());
        Movimentacao mov = nova(produto, TipoMovimentacao.SAIDA, req.quantidade().negate(), null, req.observacao(), responsavel);
        mov.justificarSaida(req.destino().trim(), req.centroCusto().trim());
        movimentacoes.save(mov);
        return produto;
    }

    /** Inventário: o saldo passa a ser o contado. A diferença fica registrada no histórico. */
    @Transactional
    public Produto ajuste(Long produtoId, MovimentacaoRequests.Ajuste req, String responsavel) {
        Produto produto = produtoAtivo(produtoId);
        BigDecimal diferenca = req.saldoContado().subtract(produto.getSaldo());
        if (diferenca.signum() == 0) {
            throw new RegraNegocioException("saldoContado", "O saldo contado é igual ao saldo atual: não há o que ajustar");
        }
        produto.ajustarSaldo(req.saldoContado());
        registrar(produto, TipoMovimentacao.AJUSTE, diferenca, null, req.observacao(), responsavel);
        return produto;
    }

    public List<MovimentacaoResponse> historico(Long produtoId) {
        if (!produtos.existsById(produtoId)) {
            throw new NaoEncontradoException("Produto não encontrado");
        }
        return movimentacoes.findByProdutoIdOrderByCriadoEmDescIdDesc(produtoId).stream()
                .map(MovimentacaoResponse::de)
                .toList();
    }

    /**
     * Registro geral de entradas e saídas de todos os produtos, mais recentes primeiro.
     * {@code tipo} nulo = todos; {@code busca} procura em produto, destino, CC e responsável.
     */
    public List<MovimentacaoResponse> registros(TipoMovimentacao tipo, String busca, LocalDate de, LocalDate ate) {
        LocalDateTime inicio = (de != null ? de : LocalDate.of(1900, 1, 1)).atStartOfDay();
        LocalDateTime fim = (ate != null ? ate : LocalDate.of(9999, 12, 30)).plusDays(1).atStartOfDay();
        if (!fim.isAfter(inicio)) {
            throw new RegraNegocioException("ate", "A data final precisa ser igual ou depois da inicial");
        }
        String termo = FiltroStatus.padraoBusca(busca);
        List<Movimentacao> lista = tipo == null
                ? movimentacoes.buscar(inicio, fim, termo, LIMITE_REGISTROS)
                : movimentacoes.buscarPorTipo(tipo, inicio, fim, termo, LIMITE_REGISTROS);
        return lista.stream().map(MovimentacaoResponse::de).toList();
    }

    /** CCs e destinos já usados, para sugerir no formulário de saída. */
    public Sugestoes sugestoes() {
        return new Sugestoes(movimentacoes.centrosDeCusto(), movimentacoes.destinos());
    }

    public record Sugestoes(List<String> centrosCusto, List<String> destinos) {
    }

    private void registrar(Produto produto, TipoMovimentacao tipo, BigDecimal quantidade, BigDecimal custo,
                           String observacao, String responsavel) {
        movimentacoes.save(nova(produto, tipo, quantidade, custo, observacao, responsavel));
    }

    private static Movimentacao nova(Produto produto, TipoMovimentacao tipo, BigDecimal quantidade, BigDecimal custo,
                                     String observacao, String responsavel) {
        String obs = observacao == null || observacao.isBlank() ? null : observacao.trim();
        return new Movimentacao(produto, tipo, quantidade, custo, obs, responsavel);
    }

    private Produto produtoAtivo(Long produtoId) {
        Produto produto = produtos.findById(produtoId)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
        if (!produto.isAtivo()) {
            throw new RegraNegocioException("Produto inativo não pode ser movimentado. Reative-o em Links de Compra");
        }
        return produto;
    }
}
