package br.com.gestcafe.core.estoque;

/** O que aconteceu com o café: entrou, saiu ou mudou de armazém. */
public enum TipoMovimentacao {
    ENTRADA("Entrada"),
    SAIDA("Saída"),
    TRANSFERENCIA("Transferência");

    private final String rotulo;

    TipoMovimentacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Saída e transferência tiram café de um armazém. */
    public boolean temOrigem() {
        return this != ENTRADA;
    }

    /** Entrada e transferência colocam café num armazém. */
    public boolean temDestino() {
        return this != SAIDA;
    }
}
