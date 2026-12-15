package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Um lugar que guarda café, com capacidade em sacas. A ocupação é calculada. */
@Entity
@Table(name = "armazens")
public class Armazem extends EntidadeBase {

    @Column(nullable = false, length = 60)
    private String nome;

    @Column(name = "capacidade_sacas", nullable = false, precision = 10, scale = 1)
    private BigDecimal capacidade;

    protected Armazem() {
        // exigido pelo JPA
    }

    public Armazem(String nome, BigDecimal capacidade) {
        this.nome = nome;
        this.capacidade = capacidade;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getCapacidade() {
        return capacidade;
    }

    public void setCapacidade(BigDecimal capacidade) {
        this.capacidade = capacidade;
    }
}
