package com.greca.estoque.shared;

/** Registro pedido não existe. A API responde 404. */
public class NaoEncontradoException extends RuntimeException {

    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
