package br.com.gestcafe.core.producao;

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

/** Um lote colhido numa data: quantas sacas, a nota SCA e em que etapa ele está. */
@Entity
@Table(name = "registros_producao")
public class RegistroProducao extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "colheita_id", nullable = false)
    private Colheita colheita;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 10, scale = 1)
    private BigDecimal sacas;

    /** Nota de 0 a 100 na escala da SCA (opcional: a prova pode vir depois). */
    @Column(name = "qualidade_sca", precision = 4, scale = 1)
    private BigDecimal qualidadeSca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EtapaProducao etapa;

    protected RegistroProducao() {
        // exigido pelo JPA
    }

    public RegistroProducao(Colheita colheita, LocalDate data, BigDecimal sacas, EtapaProducao etapa) {
        this.colheita = colheita;
        this.data = data;
        this.sacas = sacas;
        this.etapa = etapa;
    }

    public Colheita getColheita() {
        return colheita;
    }

    public void setColheita(Colheita colheita) {
        this.colheita = colheita;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public BigDecimal getSacas() {
        return sacas;
    }

    public void setSacas(BigDecimal sacas) {
        this.sacas = sacas;
    }

    public BigDecimal getQualidadeSca() {
        return qualidadeSca;
    }

    public void setQualidadeSca(BigDecimal qualidadeSca) {
        this.qualidadeSca = qualidadeSca;
    }

    public EtapaProducao getEtapa() {
        return etapa;
    }

    public void setEtapa(EtapaProducao etapa) {
        this.etapa = etapa;
    }
}
