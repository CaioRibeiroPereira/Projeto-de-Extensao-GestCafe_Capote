package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** O que as telas precisam saber de uma colheita, já com o que foi colhido até agora. */
public record ColheitaResumo(
        UUID id,
        UUID safraId,
        int safraAno,
        UUID terrenoId,
        String terrenoNome,
        int metaSacas,
        Integer equipe,
        LocalDate inicio,
        LocalDate previsaoTermino,
        StatusColheita status,
        ProducaoAcumulada producao) {

    /** Precisa ser chamado dentro da transação (safra e terreno são carregados sob demanda). */
    public static ColheitaResumo de(Colheita colheita, ProducaoAcumulada producao) {
        return new ColheitaResumo(colheita.getId(), colheita.getSafra().getId(), colheita.getSafra().getAno(),
                colheita.getTerreno().getId(), colheita.getTerreno().getNome(), colheita.getMetaSacas(),
                colheita.getEquipe(), colheita.getInicio(), colheita.getPrevisaoTermino(), colheita.getStatus(),
                producao);
    }

    /** % da meta já colhido (1 casa decimal; pode passar de 100). */
    public BigDecimal percentualMeta() {
        return producao.percentualDe(metaSacas);
    }

    /** "Terreno — Safra 2026", para listas de escolha. */
    public String descricao() {
        return terrenoNome + " — Safra " + safraAno;
    }
}
