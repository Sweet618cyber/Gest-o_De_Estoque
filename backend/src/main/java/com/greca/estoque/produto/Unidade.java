package com.greca.estoque.produto;

public enum Unidade {
    UN("Unidade"),
    CX("Caixa"),
    PCT("Pacote"),
    KG("Quilograma"),
    G("Grama"),
    L("Litro"),
    ML("Mililitro"),
    M("Metro");

    private final String descricao;

    Unidade(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
