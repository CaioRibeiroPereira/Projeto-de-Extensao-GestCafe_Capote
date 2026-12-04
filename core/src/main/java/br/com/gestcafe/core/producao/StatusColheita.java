package br.com.gestcafe.core.producao;

/** Situação de uma colheita, escolhida por quem acompanha o trabalho no campo. */
public enum StatusColheita {
    EM_ANDAMENTO("Em Andamento"),
    FINALIZANDO("Finalizando"),
    CONCLUIDA("Concluída");

    private final String rotulo;

    StatusColheita(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Colheita que ainda está acontecendo (entra em "Colheitas Ativas"). */
    public boolean ativa() {
        return this != CONCLUIDA;
    }
}
