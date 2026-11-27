package br.com.gestcafe.core.terreno;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Variedade de café plantada num terreno (ex.: Catuaí Vermelho, Mundo Novo). */
@Entity
@Table(name = "variedades")
public class Variedade extends EntidadeBase {

    @Column(nullable = false, length = 80)
    private String nome;

    protected Variedade() {
        // exigido pelo JPA
    }

    public Variedade(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }
}
