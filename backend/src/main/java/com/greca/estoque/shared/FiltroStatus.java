package com.greca.estoque.shared;

import java.util.Locale;

/** Filtro de status usado nas telas de listagem. */
public enum FiltroStatus {
    ATIVOS,
    INATIVOS,
    TODOS;

    public static FiltroStatus de(String valor) {
        try {
            return valueOf(valor.toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            return ATIVOS;
        }
    }

    /** Converte o texto da busca em padrão LIKE ("%texto%"), em minúsculas. */
    public static String padraoBusca(String busca) {
        String termo = busca == null ? "" : busca.trim().toLowerCase(Locale.ROOT);
        return "%" + termo + "%";
    }
}
