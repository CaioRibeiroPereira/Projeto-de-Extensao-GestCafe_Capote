package br.com.gestcafe.core.safra;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.gestcafe.core.terreno.Variedade;

/** O que as telas precisam saber de uma safra, já com o status calculado para hoje. */
public record SafraResumo(
        UUID id,
        int ano,
        int metaSacas,
        UUID variedadeId,
        String variedadeNome,
        BigDecimal areaHa,
        LocalDate inicio,
        LocalDate previsaoTermino,
        String observacoes,
        StatusSafra status,
        Instant criadoEm) {

    /** Precisa ser chamado dentro da transação (a variedade é carregada sob demanda). */
    public static SafraResumo de(Safra safra, LocalDate hoje) {
        Variedade variedade = safra.getVariedade();
        return new SafraResumo(safra.getId(), safra.getAno(), safra.getMetaSacas(),
                variedade == null ? null : variedade.getId(), variedade == null ? null : variedade.getNome(),
                safra.getAreaHa(), safra.getInicio(), safra.getPrevisaoTermino(), safra.getObservacoes(),
                StatusSafra.de(safra.getInicio(), safra.getPrevisaoTermino(), hoje), safra.getCriadoEm());
    }
}
