package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;
import br.com.gestcafe.core.terreno.Terreno;

/** Quanto de um insumo foi usado, quando e em qual terreno (opcional). */
@Entity
@Table(name = "usos_insumo")
public class UsoInsumo extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    /** Nulo = uso geral da fazenda (ex.: combustível). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "terreno_id")
    private Terreno terreno;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantidade;

    /** Preço do insumo no momento do registro (o custo do uso não muda se o preço subir depois). */
    @Column(name = "custo_unitario", precision = 12, scale = 2)
    private BigDecimal custo;

    @Column(length = 200)
    private String observacao;

    protected UsoInsumo() {
        // exigido pelo JPA
    }

    public UsoInsumo(Insumo insumo, Terreno terreno, LocalDate data, BigDecimal quantidade, BigDecimal custo,
            String observacao) {
        this.insumo = insumo;
        this.terreno = terreno;
        this.data = data;
        this.quantidade = quantidade;
        this.custo = custo;
        this.observacao = observacao;
    }

    public Insumo getInsumo() {
        return insumo;
    }

    public Terreno getTerreno() {
        return terreno;
    }

    public LocalDate getData() {
        return data;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public BigDecimal getCusto() {
        return custo;
    }

    public String getObservacao() {
        return observacao;
    }
}
