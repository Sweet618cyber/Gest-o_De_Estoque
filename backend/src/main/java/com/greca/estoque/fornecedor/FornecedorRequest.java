package com.greca.estoque.fornecedor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados que o frontend envia para criar ou editar um fornecedor.
 * Separado da entidade para o cliente não conseguir alterar campos internos (id, ativo, datas).
 */
public record FornecedorRequest(
        @NotBlank(message = "Informe o CPF ou CNPJ")
        String documento,

        @NotBlank(message = "Informe a razão social")
        @Size(max = 150, message = "Máximo de 150 caracteres")
        String razaoSocial,

        @Size(max = 150, message = "Máximo de 150 caracteres")
        String nomeFantasia,

        @Size(max = 20, message = "Máximo de 20 caracteres")
        String telefone,

        @Email(message = "E-mail inválido")
        @Size(max = 150, message = "Máximo de 150 caracteres")
        String email) {
}
