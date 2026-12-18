package br.com.gestcafe.core.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Um lançamento financeiro. Por enquanto só nasce das compras de insumo. */
@Entity
@Table(name = "transacoes")
public class Transacao extends EntidadeBase {

    @Column(nullable = false)
    private LocalDate data;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoTransacao tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CategoriaTransacao categoria;

    @Column(nullable = false, length = 200)
    private String descricao;

    /** Sempre positivo: quem diz se soma ou subtrai é o tipo. */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    protected Transacao() {
        // exigido pelo JPA
    }

    public Transacao(LocalDate data, TipoTransacao tipo, CategoriaTransacao categoria, String descricao,
            BigDecimal valor) {
        this.data = data;
        this.tipo = tipo;
        this.categoria = categoria;
        this.descricao = descricao;
        this.valor = valor;
    }

    public LocalDate getData() {
        return data;
    }

    public TipoTransacao getTipo() {
        return tipo;
    }

    public CategoriaTransacao getCategoria() {
        return categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }
}
