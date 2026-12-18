package br.com.gestcafe.core.financeiro;

/** Dinheiro que entra ou que sai. */
public enum TipoTransacao {
    RECEITA("Receita"),
    DESPESA("Despesa");

    private final String rotulo;

    TipoTransacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
