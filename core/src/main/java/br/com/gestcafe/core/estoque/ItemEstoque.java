package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Um tipo de café guardado (ex.: "Bourbon beneficiado"). O saldo é calculado. */
@Entity
@Table(name = "itens_estoque")
public class ItemEstoque extends EntidadeBase {

    @Column(nullable = false, length = 60)
    private String nome;

    /** Quanto a fazenda quer ter guardado; é o 100% da barra de nível. */
    @Column(name = "estoque_ideal", nullable = false, precision = 10, scale = 1)
    private BigDecimal estoqueIdeal;

    protected ItemEstoque() {
        // exigido pelo JPA
    }

    public ItemEstoque(String nome, BigDecimal estoqueIdeal) {
        this.nome = nome;
        this.estoqueIdeal = estoqueIdeal;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getEstoqueIdeal() {
        return estoqueIdeal;
    }

    public void setEstoqueIdeal(BigDecimal estoqueIdeal) {
        this.estoqueIdeal = estoqueIdeal;
    }
}
