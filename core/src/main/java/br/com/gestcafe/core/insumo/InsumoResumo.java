package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.gestcafe.core.estoque.NivelEstoque;

/**
 * Um insumo com o saldo calculado.
 *
 * @param movimentado  já teve compra ou uso (insumo recém-cadastrado não gera alerta)
 * @param ultimaCompra nula se nunca foi comprado
 */
public record InsumoResumo(UUID id, String nome, CategoriaInsumo categoria, String fornecedor,
        UnidadeInsumo unidade, BigDecimal minimo, BigDecimal maximo, BigDecimal preco, BigDecimal saldo,
        boolean movimentado, LocalDate ultimaCompra) {

    /** Saldo em relação ao máximo, de 0 a 100. */
    public double percentual() {
        return NivelEstoque.percentual(saldo, maximo);
    }

    public boolean abaixoDoMinimo() {
        return movimentado && saldo.compareTo(minimo) < 0;
    }

    /**
     * Nível pela regra única (até 20% crítico, até 40% baixo). Abaixo do mínimo que a pessoa
     * definiu nunca aparece como normal, mesmo que o percentual seja alto.
     */
    public NivelEstoque nivel() {
        NivelEstoque nivel = NivelEstoque.de(saldo, maximo);
        return nivel == NivelEstoque.NORMAL && saldo.compareTo(minimo) < 0 ? NivelEstoque.BAIXO : nivel;
    }

    public boolean emAlerta() {
        return movimentado && nivel() != NivelEstoque.NORMAL;
    }

    /** Saldo × preço; nulo sem preço. */
    public BigDecimal valorEmEstoque() {
        return CompraResumo.total(saldo, preco);
    }

    /** Quanto falta para encher até o máximo. */
    public BigDecimal sugestaoDeCompra() {
        return maximo.subtract(saldo).max(BigDecimal.ZERO);
    }
}
