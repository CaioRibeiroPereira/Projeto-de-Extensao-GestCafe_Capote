package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Nível de um item de estoque ou insumo, calculado pelo percentual em relação ao máximo.
 *
 * <p>Regra única do sistema (usada pelos Services, pelas barras e pelos selos):</p>
 * <ul>
 *   <li>até 20% → {@link #CRITICO}</li>
 *   <li>até 40% → {@link #BAIXO}</li>
 *   <li>acima de 40% → {@link #NORMAL}</li>
 * </ul>
 */
public enum NivelEstoque {
    NORMAL,
    BAIXO,
    CRITICO;

    public static final double LIMITE_CRITICO = 20.0;
    public static final double LIMITE_BAIXO = 40.0;

    /** Nível a partir de um percentual de 0 a 100. */
    public static NivelEstoque de(double percentual) {
        if (percentual <= LIMITE_CRITICO) {
            return CRITICO;
        }
        if (percentual <= LIMITE_BAIXO) {
            return BAIXO;
        }
        return NORMAL;
    }

    /** Nível a partir da quantidade atual e do máximo do item. */
    public static NivelEstoque de(BigDecimal atual, BigDecimal maximo) {
        return de(percentual(atual, maximo));
    }

    /**
     * Percentual (0 a 100) de {@code atual} sobre {@code maximo}, limitado a essa faixa.
     *
     * @throws IllegalArgumentException se o máximo for nulo, zero ou negativo
     */
    public static double percentual(BigDecimal atual, BigDecimal maximo) {
        if (maximo == null || maximo.signum() <= 0) {
            throw new IllegalArgumentException("O máximo do item precisa ser maior que zero");
        }
        if (atual == null || atual.signum() <= 0) {
            return 0.0;
        }
        double valor = atual.multiply(BigDecimal.valueOf(100))
                .divide(maximo, 2, RoundingMode.HALF_UP)
                .doubleValue();
        return Math.min(valor, 100.0);
    }
}
