package br.com.gestcafe.core.financeiro;

/** Do que se trata o lançamento. A tela Financeiro vai acrescentar as outras categorias. */
public enum CategoriaTransacao {
    INSUMOS("Insumos");

    private final String rotulo;

    CategoriaTransacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
