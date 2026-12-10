package com.greca.estoque.fornecedor;

import java.time.LocalDateTime;

/** O que a API devolve sobre um fornecedor. */
public record FornecedorResponse(
        Long id,
        String documento,
        String documentoFormatado,
        String razaoSocial,
        String nomeFantasia,
        String telefone,
        String email,
        boolean ativo,
        LocalDateTime criadoEm) {

    public static FornecedorResponse de(Fornecedor f) {
        return new FornecedorResponse(f.getId(), f.getDocumento(), f.getDocumentoFormatado(), f.getRazaoSocial(),
                f.getNomeFantasia(), f.getTelefone(), f.getEmail(), f.isAtivo(), f.getCriadoEm());
    }
}
