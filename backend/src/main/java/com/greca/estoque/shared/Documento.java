package com.greca.estoque.shared;

/**
 * Validação e formatação de CPF e CNPJ.
 * Aceita o CNPJ alfanumérico (Receita Federal, a partir de julho/2026) e o numérico tradicional.
 */
public final class Documento {

    private Documento() {
    }

    /** Remove máscara e espaços e deixa em maiúsculas. */
    public static String normalizar(String documento) {
        if (documento == null) {
            return "";
        }
        return documento.toUpperCase().replaceAll("[^A-Z0-9]", "");
    }

    /**
     * Para buscas: se o texto parece um CPF/CNPJ digitado com máscara (ex.: "12.345.678/"),
     * tira a pontuação para casar com o valor gravado sem máscara. Outros textos voltam iguais.
     */
    public static String semMascaraSeForDocumento(String busca) {
        if (busca != null && busca.trim().matches("[0-9A-Za-z./-]*\\d[0-9A-Za-z./-]*")) {
            return normalizar(busca);
        }
        return busca;
    }

    public static boolean valido(String documento) {
        String doc = normalizar(documento);
        return switch (doc.length()) {
            case 11 -> cpfValido(doc);
            case 14 -> cnpjValido(doc);
            default -> false;
        };
    }

    public static String formatar(String documento) {
        String doc = normalizar(documento);
        if (doc.length() == 11) {
            return doc.replaceFirst("(.{3})(.{3})(.{3})(.{2})", "$1.$2.$3-$4");
        }
        if (doc.length() == 14) {
            return doc.replaceFirst("(.{2})(.{3})(.{3})(.{4})(.{2})", "$1.$2.$3/$4-$5");
        }
        return doc;
    }

    private static boolean cpfValido(String cpf) {
        if (!cpf.matches("\\d{11}") || todosIguais(cpf)) {
            return false;
        }
        return digitoCpf(cpf, 9) == cpf.charAt(9) - '0'
                && digitoCpf(cpf, 10) == cpf.charAt(10) - '0';
    }

    private static int digitoCpf(String cpf, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    private static boolean cnpjValido(String cnpj) {
        // 12 posições alfanuméricas + 2 dígitos verificadores numéricos
        if (!cnpj.matches("[A-Z0-9]{12}\\d{2}") || todosIguais(cnpj)) {
            return false;
        }
        return digitoCnpj(cnpj, 12) == cnpj.charAt(12) - '0'
                && digitoCnpj(cnpj, 13) == cnpj.charAt(13) - '0';
    }

    private static int digitoCnpj(String cnpj, int tamanho) {
        int soma = 0;
        int peso = tamanho - 7; // 5 para o 1º dígito, 6 para o 2º
        for (int i = 0; i < tamanho; i++) {
            // Regra da Receita: valor do caractere = código ASCII - 48 (vale para dígitos e letras)
            soma += (cnpj.charAt(i) - '0') * peso;
            peso = peso == 2 ? 9 : peso - 1;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(String valor) {
        return valor.chars().distinct().count() == 1;
    }
}
