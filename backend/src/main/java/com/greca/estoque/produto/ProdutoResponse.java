package com.greca.estoque.produto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** O que a API devolve sobre um produto. */
public record ProdutoResponse(
        Long id,
        String codigo,
        String nome,
        String categoria,
        BigDecimal saldo,
        BigDecimal custoMedio,
        boolean ativo,
        String linkCompra,
        LocalDateTime criadoEm) {

    public static ProdutoResponse de(Produto p) {
        return new ProdutoResponse(p.getId(), p.getCodigo(), p.getNome(), p.getCategoria(), p.getSaldo(),
                p.getCustoMedio(), p.isAtivo(), p.getLinkCompra(), p.getCriadoEm());
    }
}
