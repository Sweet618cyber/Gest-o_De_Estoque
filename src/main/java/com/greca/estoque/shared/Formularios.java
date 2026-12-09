package com.greca.estoque.shared;

import org.springframework.validation.BindingResult;

public final class Formularios {

    private Formularios() {
    }

    /** Mostra o erro de regra de negócio no campo certo do formulário (ou no topo, se não tiver campo). */
    public static void rejeitar(BindingResult erros, RegraNegocioException e) {
        if (e.getCampo() != null) {
            erros.rejectValue(e.getCampo(), "regra", e.getMessage());
        } else {
            erros.reject("regra", e.getMessage());
        }
    }
}
