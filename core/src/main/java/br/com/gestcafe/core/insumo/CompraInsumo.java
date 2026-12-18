package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;
import br.com.gestcafe.core.financeiro.Transacao;

/** Uma entrada de insumo. Com despesa quando foi comprado; sem despesa quando já estava na fazenda. */
@Entity
@Table(name = "compras_insumo")
public class CompraInsumo extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    /** A despesa gerada no Financeiro (nula se não foi lançada). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transacao_id")
    private Transacao transacao;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantidade;

    @Column(name = "preco_unitario", precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(length = 60)
    private String fornecedor;

    protected CompraInsumo() {
        // exigido pelo JPA
    }

    public CompraInsumo(Insumo insumo, LocalDate data, BigDecimal quantidade, BigDecimal preco, String fornecedor,
            Transacao transacao) {
        this.insumo = insumo;
        this.data = data;
        this.quantidade = quantidade;
        this.preco = preco;
        this.fornecedor = fornecedor;
        this.transacao = transacao;
    }

    public Insumo getInsumo() {
        return insumo;
    }

    public Transacao getTransacao() {
        return transacao;
    }

    public LocalDate getData() {
        return data;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public String getFornecedor() {
        return fornecedor;
    }
}
