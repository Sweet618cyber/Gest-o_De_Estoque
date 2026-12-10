package com.greca.estoque.shared;

import java.util.Map;

/**
 * Formato padrão de erro da API.
 * {@code erros} traz a mensagem de cada campo do formulário (ex.: {"documento": "CPF/CNPJ inválido"}).
 */
public record ErroResponse(String mensagem, Map<String, String> erros) {

    public static ErroResponse de(String mensagem) {
        return new ErroResponse(mensagem, Map.of());
    }
}
