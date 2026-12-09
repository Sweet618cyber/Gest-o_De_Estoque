package com.greca.estoque.produto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Dados que a tela envia. Saldo e custo médio ficam de fora: só o estoque altera esses valores. */
public class ProdutoForm {

    @NotBlank(message = "Informe o código")
    @Size(max = 30, message = "Máximo de 30 caracteres")
    @Pattern(regexp = "[A-Za-z0-9._-]*", message = "Use só letras, números, ponto, hífen ou sublinhado")
    private String codigo;

    @NotBlank(message = "Informe o nome")
    @Size(max = 150, message = "Máximo de 150 caracteres")
    private String nome;

    @NotNull(message = "Escolha a unidade")
    private Unidade unidade;

    @Size(max = 60, message = "Máximo de 60 caracteres")
    private String categoria;

    @NotNull(message = "Informe o estoque mínimo (pode ser 0)")
    @PositiveOrZero(message = "Não pode ser negativo")
    @Digits(integer = 12, fraction = 3, message = "Até 3 casas decimais")
    private BigDecimal estoqueMinimo = BigDecimal.ZERO;

    public static ProdutoForm de(Produto p) {
        ProdutoForm form = new ProdutoForm();
        form.codigo = p.getCodigo();
        form.nome = p.getNome();
        form.unidade = p.getUnidade();
        form.categoria = p.getCategoria();
        form.estoqueMinimo = p.getEstoqueMinimo().stripTrailingZeros();
        return form;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Unidade getUnidade() {
        return unidade;
    }

    public void setUnidade(Unidade unidade) {
        this.unidade = unidade;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public BigDecimal getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public void setEstoqueMinimo(BigDecimal estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }
}
