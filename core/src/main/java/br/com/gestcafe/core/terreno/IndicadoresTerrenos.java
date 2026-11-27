package br.com.gestcafe.core.terreno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Os 4 KPIs da tela Terrenos, CALCULADOS a partir dos terrenos cadastrados.
 *
 * @param areaTotalHa       soma das áreas
 * @param totalTerrenos     quantos terrenos existem
 * @param emProducao        quantos estão "Em Produção"
 * @param variedades        quantas variedades diferentes estão plantadas
 * @param proximaColheita   o terreno com a colheita futura mais próxima (vazio se nenhum tiver data)
 */
public record IndicadoresTerrenos(
        BigDecimal areaTotalHa,
        int totalTerrenos,
        long emProducao,
        long variedades,
        Optional<ProximaColheita> proximaColheita) {

    /** Data da próxima colheita, de qual terreno e em quantos dias. */
    public record ProximaColheita(String terreno, LocalDate data, long diasFaltando) {
    }

    /** Calcula a partir da lista; {@code hoje} vem de fora para dar para testar. */
    public static IndicadoresTerrenos calcular(List<TerrenoResumo> terrenos, LocalDate hoje) {
        BigDecimal area = terrenos.stream().map(TerrenoResumo::areaHa).reduce(BigDecimal.ZERO, BigDecimal::add);
        long emProducao = terrenos.stream().filter(t -> t.status() == StatusTerreno.EM_PRODUCAO).count();
        long variedades = terrenos.stream().map(TerrenoResumo::variedadeId).filter(Objects::nonNull)
                .distinct().count();
        Optional<ProximaColheita> proxima = terrenos.stream()
                .filter(t -> t.proximaColheita() != null && !t.proximaColheita().isBefore(hoje))
                .min(Comparator.comparing(TerrenoResumo::proximaColheita))
                .map(t -> new ProximaColheita(t.nome(), t.proximaColheita(),
                        ChronoUnit.DAYS.between(hoje, t.proximaColheita())));
        return new IndicadoresTerrenos(area, terrenos.size(), emProducao, variedades, proxima);
    }
}
