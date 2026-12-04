package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Os 4 KPIs da tela Produção e as sacas em cada etapa, CALCULADOS a partir dos registros.
 *
 * @param producaoMes         sacas registradas no mês de hoje
 * @param variacaoMesPct      quanto mudou em relação ao mês anterior, em % (vazio se o anterior não teve produção)
 * @param colheitasAtivas     colheitas que não estão concluídas
 * @param totalColheitas      todas as colheitas cadastradas
 * @param qualidadeMedia      nota SCA média ponderada dos registros do ano de hoje
 * @param emProcessamento     sacas que ainda não foram armazenadas
 * @param sacasPorEtapa       sacas paradas em cada etapa (todas as etapas aparecem, mesmo com zero)
 */
public record IndicadoresProducao(
        BigDecimal producaoMes,
        Optional<BigDecimal> variacaoMesPct,
        long colheitasAtivas,
        int totalColheitas,
        Optional<BigDecimal> qualidadeMedia,
        BigDecimal emProcessamento,
        Map<EtapaProducao, BigDecimal> sacasPorEtapa) {

    /** {@code hoje} vem de fora para dar para testar. */
    public static IndicadoresProducao calcular(List<ColheitaResumo> colheitas, List<RegistroResumo> registros,
            LocalDate hoje) {
        YearMonth mes = YearMonth.from(hoje);
        BigDecimal producaoMes = somar(registros.stream().filter(r -> YearMonth.from(r.data()).equals(mes)).toList());
        BigDecimal mesAnterior = somar(registros.stream()
                .filter(r -> YearMonth.from(r.data()).equals(mes.minusMonths(1))).toList());
        Optional<BigDecimal> variacao = mesAnterior.signum() == 0 ? Optional.empty()
                : Optional.of(producaoMes.subtract(mesAnterior).multiply(BigDecimal.valueOf(100))
                        .divide(mesAnterior, 1, RoundingMode.HALF_UP));

        long ativas = colheitas.stream().filter(c -> c.status().ativa()).count();
        Optional<BigDecimal> qualidade = ProducaoAcumulada.qualidadeMedia(
                registros.stream().filter(r -> r.data().getYear() == hoje.getYear()).toList());

        Map<EtapaProducao, BigDecimal> porEtapa = new EnumMap<>(EtapaProducao.class);
        for (EtapaProducao etapa : EtapaProducao.values()) {
            porEtapa.put(etapa, somar(registros.stream().filter(r -> r.etapa() == etapa).toList()));
        }
        BigDecimal emProcessamento = somar(registros.stream().filter(r -> r.etapa().emProcessamento()).toList());

        return new IndicadoresProducao(producaoMes, variacao, ativas, colheitas.size(), qualidade, emProcessamento,
                Collections.unmodifiableMap(porEtapa));
    }

    private static BigDecimal somar(List<RegistroResumo> registros) {
        return registros.stream().map(RegistroResumo::sacas).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
