package com.greca.estoque.produto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** O que a API devolve sobre um produto. */
public record ProdutoResponse(
        Long id,
        String codigo,
        String nome,
        Unidade unidade,
        String categoria,
        BigDecimal estoqueMinimo,
        BigDecimal saldo,
        BigDecimal custoMedio,
        boolean abaixoDoMinimo,
        boolean ativo,
        LocalDateTime criadoEm) {

    public static ProdutoResponse de(Produto p) {
        return new ProdutoResponse(p.getId(), p.getCodigo(), p.getNome(), p.getUnidade(), p.getCategoria(),
                p.getEstoqueMinimo(), p.getSaldo(), p.getCustoMedio(), p.isAbaixoDoMinimo(), p.isAtivo(),
                p.getCriadoEm());
    }
}
