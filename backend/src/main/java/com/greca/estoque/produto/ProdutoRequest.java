package com.greca.estoque.produto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados que o frontend envia para criar ou editar um produto.
 * Saldo e custo médio ficam de fora: só o módulo de estoque altera esses valores.
 * Na edição, o código é ignorado (não pode ser alterado). Link vazio = sem link.
 */
public record ProdutoRequest(
        @NotBlank(message = "Informe o código")
        @Size(max = 30, message = "Máximo de 30 caracteres")
        @Pattern(regexp = "[A-Za-z0-9._-]*", message = "Use só letras, números, ponto, hífen ou sublinhado")
        String codigo,

        @NotBlank(message = "Informe o nome")
        @Size(max = 150, message = "Máximo de 150 caracteres")
        String nome,

        @Size(max = 60, message = "Máximo de 60 caracteres")
        String categoria,

        @Size(max = 500, message = "Máximo de 500 caracteres")
        String linkCompra) {
}
