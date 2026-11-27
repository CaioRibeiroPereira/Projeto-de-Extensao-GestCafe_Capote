package br.com.gestcafe.core.terreno;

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

/** Área de plantio da fazenda (talhão). */
@Entity
@Table(name = "terrenos")
public class Terreno extends EntidadeBase {

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(name = "area_ha", nullable = false, precision = 10, scale = 2)
    private BigDecimal areaHa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusTerreno status;

    /** Opcional: um terreno em manutenção pode estar sem café plantado. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variedade_id")
    private Variedade variedade;

    /** Sacas de 60 kg por hectare (opcional). */
    @Column(name = "produtividade_sacas_ha", precision = 6, scale = 1)
    private BigDecimal produtividade;

    @Column(name = "proxima_colheita")
    private LocalDate proximaColheita;

    protected Terreno() {
        // exigido pelo JPA
    }

    public Terreno(String nome, BigDecimal areaHa, StatusTerreno status) {
        this.nome = nome;
        this.areaHa = areaHa;
        this.status = status;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getAreaHa() {
        return areaHa;
    }

    public void setAreaHa(BigDecimal areaHa) {
        this.areaHa = areaHa;
    }

    public StatusTerreno getStatus() {
        return status;
    }

    public void setStatus(StatusTerreno status) {
        this.status = status;
    }

    public Variedade getVariedade() {
        return variedade;
    }

    public void setVariedade(Variedade variedade) {
        this.variedade = variedade;
    }

    public BigDecimal getProdutividade() {
        return produtividade;
    }

    public void setProdutividade(BigDecimal produtividade) {
        this.produtividade = produtividade;
    }

    public LocalDate getProximaColheita() {
        return proximaColheita;
    }

    public void setProximaColheita(LocalDate proximaColheita) {
        this.proximaColheita = proximaColheita;
    }
}
