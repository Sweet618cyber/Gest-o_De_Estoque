package com.greca.estoque.produto;

import jakarta.validation.constraints.Size;

/** Link de compra de um produto. Vazio ou nulo remove o link. */
public record LinkCompraRequest(
        @Size(max = 500, message = "Máximo de 500 caracteres")
        String link) {
}
