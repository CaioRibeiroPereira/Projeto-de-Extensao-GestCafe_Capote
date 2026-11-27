package br.com.gestcafe.core.terreno;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** O que as telas precisam saber de um terreno (já com o nome da variedade). */
public record TerrenoResumo(
        UUID id,
        String nome,
        BigDecimal areaHa,
        StatusTerreno status,
        UUID variedadeId,
        String variedadeNome,
        BigDecimal produtividade,
        LocalDate proximaColheita,
        Instant criadoEm) {

    /** Precisa ser chamado dentro da transação (a variedade é carregada sob demanda). */
    public static TerrenoResumo de(Terreno terreno) {
        Variedade variedade = terreno.getVariedade();
        return new TerrenoResumo(terreno.getId(), terreno.getNome(), terreno.getAreaHa(), terreno.getStatus(),
                variedade == null ? null : variedade.getId(), variedade == null ? null : variedade.getNome(),
                terreno.getProdutividade(), terreno.getProximaColheita(), terreno.getCriadoEm());
    }

    /** Faixa para colorir a produtividade; {@code null} se não informada. */
    public FaixaProdutividade faixaProdutividade() {
        return FaixaProdutividade.de(produtividade);
    }
}
