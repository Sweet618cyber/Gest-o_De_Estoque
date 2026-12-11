package com.greca.estoque.shared;

/** 401: não está logado, a sessão venceu ou usuário/senha errados. */
public class NaoAutenticadoException extends RuntimeException {

    public NaoAutenticadoException(String mensagem) {
        super(mensagem);
    }
}
