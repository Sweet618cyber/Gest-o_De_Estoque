package com.greca.estoque.estoque;

import com.greca.estoque.produto.Produto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Uma linha do histórico (kardex) de um produto. Nunca é alterada nem apagada:
 * para corrigir um erro, registra-se outra movimentação (ex.: um ajuste).
 */
@Entity
@Table(name = "movimentacao")
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false, updatable = false)
    private Produto produto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private TipoMovimentacao tipo;

    /** Quanto o saldo mudou: positivo soma, negativo tira. */
    @Column(nullable = false, precision = 15, scale = 3, updatable = false)
    private BigDecimal quantidade;

    @Column(name = "custo_unitario", precision = 15, scale = 4, updatable = false)
    private BigDecimal custoUnitario;

    @Column(name = "saldo_apos", nullable = false, precision = 15, scale = 3, updatable = false)
    private BigDecimal saldoApos;

    @Column(name = "custo_medio_apos", nullable = false, precision = 15, scale = 4, updatable = false)
    private BigDecimal custoMedioApos;

    @Column(length = 255, updatable = false)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    /* Justificativa da saída: para onde o item foi e qual centro de custo. Responsável: usuário logado que registrou. */

    @Column(length = 150, updatable = false)
    private String destino;

    @Column(name = "centro_custo", length = 60, updatable = false)
    private String centroCusto;

    @Column(length = 100, updatable = false)
    private String responsavel;

    protected Movimentacao() {
        // exigido pelo JPA
    }

    /** Registra a movimentação já aplicada no produto (guarda o saldo e o custo médio de depois). */
    Movimentacao(Produto produto, TipoMovimentacao tipo, BigDecimal quantidade, BigDecimal custoUnitario,
                 String observacao, String responsavel) {
        this.produto = produto;
        this.responsavel = responsavel;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.custoUnitario = custoUnitario;
        this.saldoApos = produto.getSaldo();
        this.custoMedioApos = produto.getCustoMedio();
        this.observacao = observacao;
    }

    /** Preenche a justificativa de uma saída (antes de gravar). */
    void justificarSaida(String destino, String centroCusto) {
        this.destino = destino;
        this.centroCusto = centroCusto;
    }

    public String getDestino() {
        return destino;
    }

    public String getCentroCusto() {
        return centroCusto;
    }

    public String getResponsavel() {
        return responsavel;
    }

    public Long getId() {
        return id;
    }

    public Produto getProduto() {
        return produto;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    public BigDecimal getSaldoApos() {
        return saldoApos;
    }

    public BigDecimal getCustoMedioApos() {
        return custoMedioApos;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
