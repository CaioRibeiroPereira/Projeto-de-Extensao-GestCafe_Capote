package br.com.gestcafe.core.insumo;

/** Grupos de insumo da fazenda. */
public enum CategoriaInsumo {
    FERTILIZANTE("Fertilizante"),
    CORRETIVO("Corretivo de solo"),
    DEFENSIVO("Defensivo"),
    MUDA_SEMENTE("Muda ou semente"),
    EMBALAGEM("Embalagem"),
    COMBUSTIVEL("Combustível"),
    OUTRO("Outro");

    private final String rotulo;

    CategoriaInsumo(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
