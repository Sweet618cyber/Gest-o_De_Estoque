package com.greca.estoque.shared;

/** 403: está logado, mas o perfil não pode fazer isso. */
public class SemPermissaoException extends RuntimeException {

    public SemPermissaoException(String mensagem) {
        super(mensagem);
    }
}
