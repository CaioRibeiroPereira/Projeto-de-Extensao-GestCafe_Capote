package br.com.gestcafe.core.reposicao;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;
import br.com.gestcafe.core.estoque.ItemEstoque;
import br.com.gestcafe.core.insumo.Insumo;

/** Um pedido de reposição de um café ou de um insumo (exatamente um dos dois). */
@Entity
@Table(name = "solicitacoes_reposicao")
public class SolicitacaoReposicao extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_estoque_id")
    private ItemEstoque cafe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insumo_id")
    private Insumo insumo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantidade;

    @Column(length = 200)
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatusReposicao status = StatusReposicao.PENDENTE;

    @Column(name = "pedida_em", nullable = false)
    private LocalDate pedidaEm;

    @Column(name = "atendida_em")
    private LocalDate atendidaEm;

    protected SolicitacaoReposicao() {
        // exigido pelo JPA
    }

    public SolicitacaoReposicao(ItemEstoque cafe, Insumo insumo, BigDecimal quantidade, String observacao,
            LocalDate pedidaEm) {
        this.cafe = cafe;
        this.insumo = insumo;
        this.quantidade = quantidade;
        this.observacao = observacao;
        this.pedidaEm = pedidaEm;
    }

    /** Marca como atendida na data informada. */
    public void atender(LocalDate data) {
        status = StatusReposicao.ATENDIDA;
        atendidaEm = data;
    }

    public ItemEstoque getCafe() {
        return cafe;
    }

    public Insumo getInsumo() {
        return insumo;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public String getObservacao() {
        return observacao;
    }

    public StatusReposicao getStatus() {
        return status;
    }

    public LocalDate getPedidaEm() {
        return pedidaEm;
    }

    public LocalDate getAtendidaEm() {
        return atendidaEm;
    }
}
