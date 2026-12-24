package com.greca.estoque.estoque;

import com.greca.estoque.produto.ProdutoRepository;
import com.greca.estoque.produto.ProdutoResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Monta o painel da tela inicial: o mês atual e o que precisa de atenção. */
@Service
@Transactional(readOnly = true)
public class PainelService {

    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.of("pt", "BR"));

    private final ProdutoRepository produtos;
    private final MovimentacaoRepository movimentacoes;

    public PainelService(ProdutoRepository produtos, MovimentacaoRepository movimentacoes) {
        this.produtos = produtos;
        this.movimentacoes = movimentacoes;
    }

    public Painel montar(LocalDate hoje) {
        LocalDateTime inicio = hoje.withDayOfMonth(1).atStartOfDay();
        LocalDateTime fim = inicio.plusMonths(1);

        List<ProdutoResponse> precisaComprar = produtos
                .findByAtivoTrueAndSaldoLessThanEqualOrderByNomeAsc(BigDecimal.ZERO, Limit.of(8)).stream()
                .map(ProdutoResponse::de)
                .toList();
        List<Painel.SaidasDoCc> porCc = movimentacoes.saidasPorCentroDeCusto(inicio, fim, Limit.of(5)).stream()
                .map(l -> new Painel.SaidasDoCc((String) l[0], (BigDecimal) l[1], ((Number) l[2]).longValue()))
                .toList();
        List<MovimentacaoResponse> ultimas = movimentacoes
                .buscar(LocalDateTime.of(1900, 1, 1, 0, 0), LocalDateTime.of(9999, 12, 31, 0, 0), "%", Limit.of(8))
                .stream().map(MovimentacaoResponse::de).toList();

        return new Painel(
                hoje.format(MES),
                produtos.countByAtivoTrue(),
                produtos.countByAtivoTrueAndSaldoLessThanEqual(BigDecimal.ZERO),
                precisaComprar,
                movimentacoes.somar(TipoMovimentacao.ENTRADA, inicio, fim),
                movimentacoes.somar(TipoMovimentacao.SAIDA, inicio, fim).negate(),
                movimentacoes.countByCriadoEmGreaterThanEqualAndCriadoEmLessThan(inicio, fim),
                porCc,
                ultimas);
    }
}
