package com.greca.estoque.estoque;

public enum TipoMovimentacao {
    /** Mercadoria que chegou. Recalcula o custo médio. */
    ENTRADA,
    /** Mercadoria que saiu (uso, venda, perda). */
    SAIDA,
    /** Correção pelo inventário: o saldo passa a ser o que foi contado. */
    AJUSTE
}
