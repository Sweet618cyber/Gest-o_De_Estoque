package com.greca.estoque.shared;

import jakarta.validation.constraints.NotNull;

/** Corpo do PATCH .../status: {"ativo": true} reativa, {"ativo": false} inativa. */
public record StatusRequest(@NotNull(message = "Informe se fica ativo (true) ou inativo (false)") Boolean ativo) {
}
