package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Um produto usado na lavoura (adubo, defensivo...). O saldo é calculado. */
@Entity
@Table(name = "insumos")
public class Insumo extends EntidadeBase {

    @Column(nullable = false, length = 60)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoriaInsumo categoria;

    @Column(length = 60)
    private String fornecedor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UnidadeInsumo unidade;

    @Column(name = "estoque_minimo", nullable = false, precision = 12, scale = 2)
    private BigDecimal minimo;

    /** É o 100% da barra de nível. */
    @Column(name = "estoque_maximo", nullable = false, precision = 12, scale = 2)
    private BigDecimal maximo;

    /** Preço mais recente; atualizado a cada compra. */
    @Column(name = "preco_unitario", precision = 12, scale = 2)
    private BigDecimal preco;

    protected Insumo() {
        // exigido pelo JPA
    }

    public Insumo(String nome, CategoriaInsumo categoria, UnidadeInsumo unidade, BigDecimal minimo,
            BigDecimal maximo) {
        this.nome = nome;
        this.categoria = categoria;
        this.unidade = unidade;
        this.minimo = minimo;
        this.maximo = maximo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public CategoriaInsumo getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaInsumo categoria) {
        this.categoria = categoria;
    }

    public String getFornecedor() {
        return fornecedor;
    }

    public void setFornecedor(String fornecedor) {
        this.fornecedor = fornecedor;
    }

    public UnidadeInsumo getUnidade() {
        return unidade;
    }

    public void setUnidade(UnidadeInsumo unidade) {
        this.unidade = unidade;
    }

    public BigDecimal getMinimo() {
        return minimo;
    }

    public void setMinimo(BigDecimal minimo) {
        this.minimo = minimo;
    }

    public BigDecimal getMaximo() {
        return maximo;
    }

    public void setMaximo(BigDecimal maximo) {
        this.maximo = maximo;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }
}
