package com.greca.estoque.estoque;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Formatos de entrada das movimentações de estoque. */
public final class MovimentacaoRequests {

    private MovimentacaoRequests() {
    }

    public record Entrada(
            @NotNull(message = "Informe a quantidade")
            @Positive(message = "A quantidade deve ser maior que zero")
            @Digits(integer = 12, fraction = 0, message = "Use números inteiros")
            BigDecimal quantidade,

            /** Opcional: sem custo, o custo médio do produto não muda (ex.: botão "+1" da tela). */
            @PositiveOrZero(message = "O custo não pode ser negativo")
            @Digits(integer = 11, fraction = 4, message = "Até 4 casas decimais")
            BigDecimal custoUnitario,

            @Size(max = 255, message = "Máximo de 255 caracteres")
            String observacao) {
    }

    public record Saida(
            @NotNull(message = "Informe a quantidade")
            @Positive(message = "A quantidade deve ser maior que zero")
            @Digits(integer = 12, fraction = 0, message = "Use números inteiros")
            BigDecimal quantidade,

            @NotBlank(message = "Informe para onde o item vai")
            @Size(max = 150, message = "Máximo de 150 caracteres")
            String destino,

            @NotBlank(message = "Informe o centro de custo")
            @Size(max = 60, message = "Máximo de 60 caracteres")
            String centroCusto,

            @Size(max = 255, message = "Máximo de 255 caracteres")
            String observacao) {
    }

    public record Ajuste(
            @NotNull(message = "Informe o saldo contado")
            @PositiveOrZero(message = "O saldo contado não pode ser negativo")
            @Digits(integer = 12, fraction = 0, message = "Use números inteiros")
            BigDecimal saldoContado,

            @NotBlank(message = "Explique o motivo do ajuste")
            @Size(max = 255, message = "Máximo de 255 caracteres")
            String observacao) {
    }
}
