package br.com.gestcafe.core.safra;

import java.time.LocalDate;

/**
 * Situação da safra, CALCULADA pelas datas (não fica gravada no banco):
 * antes do início = planejada; entre o início e a previsão de término = em andamento;
 * depois da previsão = concluída.
 */
public enum StatusSafra {
    PLANEJADA("Planejada"),
    EM_ANDAMENTO("Em Andamento"),
    CONCLUIDA("Concluída");

    private final String rotulo;

    StatusSafra(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Sem previsão de término, a safra segue "em andamento" depois de começar. */
    public static StatusSafra de(LocalDate inicio, LocalDate previsaoTermino, LocalDate hoje) {
        if (hoje.isBefore(inicio)) {
            return PLANEJADA;
        }
        if (previsaoTermino != null && hoje.isAfter(previsaoTermino)) {
            return CONCLUIDA;
        }
        return EM_ANDAMENTO;
    }
}
