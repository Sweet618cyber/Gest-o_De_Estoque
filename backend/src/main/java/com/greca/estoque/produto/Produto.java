package com.greca.estoque.produto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/** Produto controlado no estoque, contado em unidades, com um link de onde comprar. */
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

    @Column(length = 60)
    private String categoria;

    /** Só o módulo de estoque altera saldo e custo médio, sempre junto com uma movimentação. */
    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal saldo = BigDecimal.ZERO;

    @Column(name = "custo_medio", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoMedio = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    /** Onde comprar este produto (um link por produto). Nulo = ainda sem link. */
    @Column(name = "link_compra", length = 500)
    private String linkCompra;

    /** Controle de concorrência: se duas operações alterarem o produto ao mesmo tempo, a segunda falha. */
    @Version
    @Column(nullable = false)
    private long versao;

    protected Produto() {
        // exigido pelo JPA
    }

    public Produto(String codigo, String nome, String categoria) {
        this.codigo = codigo;
        atualizar(nome, categoria);
    }

    /** O código não muda depois de criado: ele identifica o produto no histórico. */
    public void atualizar(String nome, String categoria) {
        this.nome = nome;
        this.categoria = categoria;
    }

    /** Define ou troca o link de compra; {@code null} remove. */
    public void definirLinkCompra(String linkCompra) {
        this.linkCompra = linkCompra;
    }

    /* ---------- Saldo: só o EstoqueService chama, sempre gravando a movimentação junto ---------- */

    /**
     * Entrada de mercadoria: soma ao saldo e recalcula o custo médio ponderado.
     * novo custo = (saldo × custo atual + qtd × custo da entrada) ÷ (saldo + qtd)
     */
    public void registrarEntrada(BigDecimal quantidade, BigDecimal custoUnitario) {
        BigDecimal novoSaldo = saldo.add(quantidade);
        this.custoMedio = saldo.multiply(custoMedio)
                .add(quantidade.multiply(custoUnitario))
                .divide(novoSaldo, 4, RoundingMode.HALF_UP);
        this.saldo = novoSaldo;
    }

    /** Saída: tira do saldo. O custo médio não muda. Quem chama já garantiu que há saldo. */
    public void registrarSaida(BigDecimal quantidade) {
        this.saldo = saldo.subtract(quantidade);
    }

    /** Ajuste de inventário: o saldo passa a ser o que foi contado. O custo médio não muda. */
    public void ajustarSaldo(BigDecimal saldoContado) {
        this.saldo = saldoContado;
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

    public String getCategoria() {
        return categoria;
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

    public String getLinkCompra() {
        return linkCompra;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
