package br.com.gestcafe.core.terreno;

/** Situação atual de um terreno (área de plantio). */
public enum StatusTerreno {
    EM_PRODUCAO("Em Produção"),
    PRE_COLHEITA("Pré-colheita"),
    MANUTENCAO("Manutenção");

    private final String rotulo;

    StatusTerreno(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
