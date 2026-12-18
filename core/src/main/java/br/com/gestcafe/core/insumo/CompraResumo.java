package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Uma compra pronta para a tela.
 *
 * @param preco       por unidade; nulo se não foi informado
 * @param comDespesa  gerou despesa no Financeiro
 */
public record CompraResumo(UUID id, UUID insumoId, String insumoNome, UnidadeInsumo unidade, LocalDate data,
        BigDecimal quantidade, BigDecimal preco, String fornecedor, boolean comDespesa) {

    static CompraResumo de(CompraInsumo c) {
        return new CompraResumo(c.getId(), c.getInsumo().getId(), c.getInsumo().getNome(),
                c.getInsumo().getUnidade(), c.getData(), c.getQuantidade(), c.getPreco(), c.getFornecedor(),
                c.getTransacao() != null);
    }

    /** Quantidade × preço, em reais e centavos; nulo sem preço. */
    public BigDecimal total() {
        return total(quantidade, preco);
    }

    public static BigDecimal total(BigDecimal quantidade, BigDecimal preco) {
        return quantidade == null || preco == null ? null
                : quantidade.multiply(preco).setScale(2, RoundingMode.HALF_UP);
    }
}
