package com.greca.estoque.estoque;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Uma linha do registro de entradas e saídas. */
public record MovimentacaoResponse(
        Long id,
        TipoMovimentacao tipo,
        Long produtoId,
        String produtoCodigo,
        String produtoNome,
        BigDecimal quantidade,
        BigDecimal custoUnitario,
        BigDecimal saldoApos,
        BigDecimal custoMedioApos,
        String destino,
        String centroCusto,
        String responsavel,
        String observacao,
        LocalDateTime criadoEm) {

    /** Precisa do produto carregado (dentro da transação ou com join fetch). */
    static MovimentacaoResponse de(Movimentacao m) {
        return new MovimentacaoResponse(m.getId(), m.getTipo(), m.getProduto().getId(), m.getProduto().getCodigo(),
                m.getProduto().getNome(), m.getQuantidade(), m.getCustoUnitario(), m.getSaldoApos(),
                m.getCustoMedioApos(), m.getDestino(), m.getCentroCusto(), m.getResponsavel(), m.getObservacao(),
                m.getCriadoEm());
    }
}
