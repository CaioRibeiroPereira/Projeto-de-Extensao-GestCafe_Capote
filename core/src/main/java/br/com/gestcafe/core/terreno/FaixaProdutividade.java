package br.com.gestcafe.core.terreno;

import java.math.BigDecimal;

/**
 * Classifica a produtividade (sacas de 60 kg por hectare) para a tela colorir o valor:
 * verde (alta), âmbar (média) ou vermelho (baixa).
 *
 * <p>Referência: a média do café no Brasil fica perto de 30 sacas/ha.</p>
 */
public enum FaixaProdutividade {
    ALTA,
    MEDIA,
    BAIXA;

    /** A partir daqui é "alta". */
    public static final BigDecimal LIMITE_ALTA = new BigDecimal("30");
    /** A partir daqui é "média"; abaixo, "baixa". */
    public static final BigDecimal LIMITE_MEDIA = new BigDecimal("20");

    /** {@code null} quando a produtividade não foi informada. */
    public static FaixaProdutividade de(BigDecimal sacasPorHectare) {
        if (sacasPorHectare == null) {
            return null;
        }
        if (sacasPorHectare.compareTo(LIMITE_ALTA) >= 0) {
            return ALTA;
        }
        return sacasPorHectare.compareTo(LIMITE_MEDIA) >= 0 ? MEDIA : BAIXA;
    }
}
