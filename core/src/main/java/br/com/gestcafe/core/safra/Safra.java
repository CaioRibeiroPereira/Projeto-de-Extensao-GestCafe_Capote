package br.com.gestcafe.core.safra;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;
import br.com.gestcafe.core.terreno.Variedade;

/** Safra de um ano: a meta de produção e o período previsto. */
@Entity
@Table(name = "safras")
public class Safra extends EntidadeBase {

    @Column(nullable = false)
    private int ano;

    @Column(name = "meta_sacas", nullable = false)
    private int metaSacas;

    /** Variedade principal da safra (opcional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variedade_id")
    private Variedade variedade;

    @Column(name = "area_ha", precision = 10, scale = 2)
    private BigDecimal areaHa;

    @Column(nullable = false)
    private LocalDate inicio;

    @Column(name = "previsao_termino")
    private LocalDate previsaoTermino;

    @Column(length = 500)
    private String observacoes;

    protected Safra() {
        // exigido pelo JPA
    }

    public Safra(int ano, int metaSacas, LocalDate inicio) {
        this.ano = ano;
        this.metaSacas = metaSacas;
        this.inicio = inicio;
    }

    public int getAno() {
        return ano;
    }

    public void setAno(int ano) {
        this.ano = ano;
    }

    public int getMetaSacas() {
        return metaSacas;
    }

    public void setMetaSacas(int metaSacas) {
        this.metaSacas = metaSacas;
    }

    public Variedade getVariedade() {
        return variedade;
    }

    public void setVariedade(Variedade variedade) {
        this.variedade = variedade;
    }

    public BigDecimal getAreaHa() {
        return areaHa;
    }

    public void setAreaHa(BigDecimal areaHa) {
        this.areaHa = areaHa;
    }

    public LocalDate getInicio() {
        return inicio;
    }

    public void setInicio(LocalDate inicio) {
        this.inicio = inicio;
    }

    public LocalDate getPrevisaoTermino() {
        return previsaoTermino;
    }

    public void setPrevisaoTermino(LocalDate previsaoTermino) {
        this.previsaoTermino = previsaoTermino;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}
