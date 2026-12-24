package com.greca.estoque.estoque;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Contagem de inventário: vários produtos de uma vez, com um motivo só. */
public final class Inventario {

    private Inventario() {
    }

    public record Request(
            @NotBlank(message = "Informe o motivo do inventário (ex.: Inventário de dezembro)")
            @Size(max = 255, message = "Máximo de 255 caracteres")
            String observacao,

            @NotEmpty(message = "Conte pelo menos um produto")
            @Size(max = 5000, message = "Máximo de 5000 produtos por inventário")
            List<@Valid @NotNull Item> itens) {
    }

    /**
     * {@code saldoNaTela} é o que o sistema mostrava quando a pessoa contou: se mudou nesse meio tempo
     * (alguém deu entrada ou saída), o inventário é recusado para não apagar essa movimentação.
     */
    public record Item(
            @NotNull(message = "Produto não informado")
            Long produtoId,

            @NotNull(message = "Informe a quantidade contada")
            @PositiveOrZero(message = "A quantidade contada não pode ser negativa")
            @Digits(integer = 12, fraction = 0, message = "Use números inteiros")
            BigDecimal saldoContado,

            @NotNull(message = "Saldo da tela não informado")
            BigDecimal saldoNaTela) {
    }

    /** Uma linha ajustada: como estava e como ficou. */
    public record Ajustado(Long produtoId, String codigo, String nome, BigDecimal antes, BigDecimal depois,
                           BigDecimal diferenca) {
    }

    /** {@code conferidos}: quantos foram contados; {@code ajustados}: só os que tinham diferença. */
    public record Resultado(int conferidos, List<Ajustado> ajustados) {
    }
}
