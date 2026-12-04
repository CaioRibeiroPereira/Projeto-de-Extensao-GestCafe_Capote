package br.com.gestcafe.core.producao;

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
import br.com.gestcafe.core.safra.Safra;
import br.com.gestcafe.core.terreno.Terreno;

/** A colheita de um terreno dentro de uma safra. */
@Entity
@Table(name = "colheitas")
public class Colheita extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "safra_id", nullable = false)
    private Safra safra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "terreno_id", nullable = false)
    private Terreno terreno;

    @Column(name = "meta_sacas", nullable = false)
    private int metaSacas;

    /** Quantas pessoas trabalham na colheita (opcional). */
    private Integer equipe;

    @Column(nullable = false)
    private LocalDate inicio;

    @Column(name = "previsao_termino")
    private LocalDate previsaoTermino;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusColheita status;

    protected Colheita() {
        // exigido pelo JPA
    }

    public Colheita(Safra safra, Terreno terreno, int metaSacas, LocalDate inicio, StatusColheita status) {
        this.safra = safra;
        this.terreno = terreno;
        this.metaSacas = metaSacas;
        this.inicio = inicio;
        this.status = status;
    }

    public Safra getSafra() {
        return safra;
    }

    public void setSafra(Safra safra) {
        this.safra = safra;
    }

    public Terreno getTerreno() {
        return terreno;
    }

    public void setTerreno(Terreno terreno) {
        this.terreno = terreno;
    }

    public int getMetaSacas() {
        return metaSacas;
    }

    public void setMetaSacas(int metaSacas) {
        this.metaSacas = metaSacas;
    }

    public Integer getEquipe() {
        return equipe;
    }

    public void setEquipe(Integer equipe) {
        this.equipe = equipe;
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

    public StatusColheita getStatus() {
        return status;
    }

    public void setStatus(StatusColheita status) {
        this.status = status;
    }
}
