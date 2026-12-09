package com.greca.estoque.produto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "produto")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private Unidade unidade;

    @Column(length = 60)
    private String categoria;

    @Column(name = "estoque_minimo", nullable = false, precision = 15, scale = 3)
    private BigDecimal estoqueMinimo = BigDecimal.ZERO;

    /** Só o módulo de estoque altera saldo e custo médio, sempre junto com uma movimentação. */
    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal saldo = BigDecimal.ZERO;

    @Column(name = "custo_medio", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoMedio = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    protected Produto() {
        // exigido pelo JPA
    }

    public Produto(String codigo, String nome, Unidade unidade, String categoria, BigDecimal estoqueMinimo) {
        this.codigo = codigo;
        this.unidade = unidade;
        atualizar(nome, unidade, categoria, estoqueMinimo);
    }

    /** O código não muda depois de criado: ele identifica o produto nas compras e no histórico. */
    public void atualizar(String nome, Unidade unidade, String categoria, BigDecimal estoqueMinimo) {
        this.nome = nome;
        this.unidade = unidade;
        this.categoria = categoria;
        this.estoqueMinimo = estoqueMinimo;
    }

    /** Só alerta quando há um mínimo definido (maior que zero). */
    public boolean isAbaixoDoMinimo() {
        return estoqueMinimo.signum() > 0 && saldo.compareTo(estoqueMinimo) <= 0;
    }

    /** Produto nunca é excluído: só inativado, para preservar o histórico de movimentações. */
    public void inativar() {
        this.ativo = false;
    }

    public void ativar() {
        this.ativo = true;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public Unidade getUnidade() {
        return unidade;
    }

    public String getCategoria() {
        return categoria;
    }

    public BigDecimal getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public BigDecimal getCustoMedio() {
        return custoMedio;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
