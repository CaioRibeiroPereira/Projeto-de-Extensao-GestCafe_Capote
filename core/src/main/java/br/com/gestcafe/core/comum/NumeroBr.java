package br.com.gestcafe.core.comum;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Número em texto no padrão brasileiro (1.234,5), para mensagens, alertas e histórico. */
public final class NumeroBr {

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private NumeroBr() {
    }

    /** Sem zeros à direita: 8200.00 vira "8.200" e 42.50 vira "42,5". */
    public static String texto(BigDecimal valor) {
        // Um NumberFormat novo a cada chamada: ele não pode ser usado por duas threads ao mesmo tempo.
        NumberFormat formato = NumberFormat.getNumberInstance(PT_BR);
        formato.setMaximumFractionDigits(Math.max(0, valor.scale()));
        return formato.format(valor);
    }
}
