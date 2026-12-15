package br.com.gestcafe.core.estoque;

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

/**
 * Uma entrada, saída ou transferência de café. Não é editada depois de gravada:
 * para corrigir, exclui e registra de novo (o histórico fica na auditoria).
 */
@Entity
@Table(name = "movimentacoes_estoque")
public class MovimentacaoEstoque extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private ItemEstoque item;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimentacao tipo;

    /** De onde saiu (nulo na entrada). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origem_id")
    private Armazem origem;

    /** Para onde foi (nulo na saída). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destino_id")
    private Armazem destino;

    @Column(nullable = false, precision = 10, scale = 1)
    private BigDecimal sacas;

    @Column(nullable = false)
    private LocalDate data;

    @Column(length = 200)
    private String observacao;

    protected MovimentacaoEstoque() {
        // exigido pelo JPA
    }

    public MovimentacaoEstoque(ItemEstoque item, TipoMovimentacao tipo, Armazem origem, Armazem destino,
            BigDecimal sacas, LocalDate data, String observacao) {
        this.item = item;
        this.tipo = tipo;
        this.origem = origem;
        this.destino = destino;
        this.sacas = sacas;
        this.data = data;
        this.observacao = observacao;
    }

    public ItemEstoque getItem() {
        return item;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public Armazem getOrigem() {
        return origem;
    }

    public Armazem getDestino() {
        return destino;
    }

    public BigDecimal getSacas() {
        return sacas;
    }

    public LocalDate getData() {
        return data;
    }

    public String getObservacao() {
        return observacao;
    }
}
