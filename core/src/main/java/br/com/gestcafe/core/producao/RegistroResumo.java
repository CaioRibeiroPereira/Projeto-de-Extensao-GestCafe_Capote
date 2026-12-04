package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** O que as telas precisam saber de um registro de produção (já com terreno e safra). */
public record RegistroResumo(
        UUID id,
        UUID colheitaId,
        UUID safraId,
        int safraAno,
        UUID terrenoId,
        String terrenoNome,
        LocalDate data,
        BigDecimal sacas,
        BigDecimal qualidadeSca,
        EtapaProducao etapa) {

    /** Precisa ser chamado dentro da transação (colheita, safra e terreno são carregados sob demanda). */
    public static RegistroResumo de(RegistroProducao registro) {
        Colheita colheita = registro.getColheita();
        return new RegistroResumo(registro.getId(), colheita.getId(),
                colheita.getSafra().getId(), colheita.getSafra().getAno(),
                colheita.getTerreno().getId(), colheita.getTerreno().getNome(),
                registro.getData(), registro.getSacas(), registro.getQualidadeSca(), registro.getEtapa());
    }
}
