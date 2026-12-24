package com.greca.estoque.estoque;

import com.greca.estoque.produto.ProdutoResponse;
import java.math.BigDecimal;
import java.util.List;

/** Números e listas da tela inicial. */
public record Painel(
        String mes,
        long produtosAtivos,
        long semEstoque,
        List<ProdutoResponse> precisaComprar,
        BigDecimal entradasNoMes,
        BigDecimal saidasNoMes,
        long movimentacoesNoMes,
        List<SaidasDoCc> saidasPorCc,
        List<MovimentacaoResponse> ultimas) {

    public record SaidasDoCc(String centroCusto, BigDecimal itens, long saidas) {
    }
}
