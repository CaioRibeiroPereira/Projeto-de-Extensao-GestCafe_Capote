package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;

/** Em que o insumo é medido. */
public enum UnidadeInsumo {
    KG("Quilo (kg)", "kg", "kg"),
    LITRO("Litro (L)", "L", "L"),
    SACO("Saco", "saco", "sacos"),
    UNIDADE("Unidade", "unidade", "unidades");

    private final String rotulo;
    private final String singular;
    private final String plural;

    UnidadeInsumo(String rotulo, String singular, String plural) {
        this.rotulo = rotulo;
        this.singular = singular;
        this.plural = plural;
    }

    public String rotulo() {
        return rotulo;
    }

    /** "kg", "saco": usado em "R$ 4,50 por kg". */
    public String singular() {
        return singular;
    }

    public String plural() {
        return plural;
    }

    /** A palavra certa para a quantidade: 1 → "saco", 2 → "sacos". */
    public String para(BigDecimal quantidade) {
        return quantidade.compareTo(BigDecimal.ONE) == 0 ? singular : plural;
    }
}
