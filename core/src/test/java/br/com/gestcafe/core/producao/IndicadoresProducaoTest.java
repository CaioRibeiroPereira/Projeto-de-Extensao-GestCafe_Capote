package br.com.gestcafe.core.producao;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class IndicadoresProducaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 4);
    private static final UUID COLHEITA = UUID.randomUUID();

    private static RegistroResumo registro(LocalDate data, String sacas, String qualidade, EtapaProducao etapa) {
        return new RegistroResumo(UUID.randomUUID(), COLHEITA, UUID.randomUUID(), 2026, UUID.randomUUID(),
                "Talhão 1", data, new BigDecimal(sacas), qualidade == null ? null : new BigDecimal(qualidade),
                etapa);
    }

    private static ColheitaResumo colheita(StatusColheita status) {
        return new ColheitaResumo(UUID.randomUUID(), UUID.randomUUID(), 2026, UUID.randomUUID(), "Talhão 1", 100,
                null, HOJE.minusMonths(2), null, status, ProducaoAcumulada.VAZIA);
    }

    @Test
    void somaAProducaoDoMesEComparaComOMesAnterior() {
        List<RegistroResumo> registros = List.of(
                registro(HOJE, "60", null, EtapaProducao.COLHIDO),
                registro(HOJE.withDayOfMonth(1), "30", null, EtapaProducao.SECAGEM),
                registro(LocalDate.of(2026, 11, 20), "80", null, EtapaProducao.ARMAZENADO),
                registro(LocalDate.of(2026, 10, 5), "500", null, EtapaProducao.ARMAZENADO));

        IndicadoresProducao kpis = IndicadoresProducao.calcular(List.of(), registros, HOJE);

        assertThat(kpis.producaoMes()).isEqualByComparingTo("90");
        assertThat(kpis.variacaoMesPct()).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("12.5"));
    }

    @Test
    void semProducaoNoMesAnteriorNaoHaComparacao() {
        IndicadoresProducao kpis = IndicadoresProducao.calcular(List.of(),
                List.of(registro(HOJE, "10", null, EtapaProducao.COLHIDO)), HOJE);

        assertThat(kpis.variacaoMesPct()).isEmpty();
    }

    @Test
    void contaSoAsColheitasQueNaoEstaoConcluidas() {
        IndicadoresProducao kpis = IndicadoresProducao.calcular(List.of(colheita(StatusColheita.EM_ANDAMENTO),
                colheita(StatusColheita.FINALIZANDO), colheita(StatusColheita.CONCLUIDA)), List.of(), HOJE);

        assertThat(kpis.colheitasAtivas()).isEqualTo(2);
        assertThat(kpis.totalColheitas()).isEqualTo(3);
    }

    @Test
    void qualidadeMediaPonderadaPelasSacasSoDoAnoAtual() {
        List<RegistroResumo> registros = List.of(
                registro(HOJE, "300", "90", EtapaProducao.ARMAZENADO),
                registro(HOJE.minusDays(3), "100", "82", EtapaProducao.ARMAZENADO),
                registro(HOJE.minusDays(4), "50", null, EtapaProducao.ARMAZENADO),
                registro(LocalDate.of(2025, 8, 1), "900", "70", EtapaProducao.ARMAZENADO));

        IndicadoresProducao kpis = IndicadoresProducao.calcular(List.of(), registros, HOJE);

        // (300×90 + 100×82) / 400 = 88; o lote sem nota e o de 2025 ficam de fora.
        assertThat(kpis.qualidadeMedia()).hasValueSatisfying(q -> assertThat(q).isEqualByComparingTo("88.0"));
    }

    @Test
    void separaAsSacasPorEtapaEContaOQueAindaNaoFoiArmazenado() {
        List<RegistroResumo> registros = List.of(
                registro(HOJE, "40", null, EtapaProducao.COLHIDO),
                registro(HOJE, "25.5", null, EtapaProducao.SECAGEM),
                registro(HOJE, "10", null, EtapaProducao.SECAGEM),
                registro(HOJE, "100", null, EtapaProducao.ARMAZENADO));

        IndicadoresProducao kpis = IndicadoresProducao.calcular(List.of(), registros, HOJE);

        assertThat(kpis.emProcessamento()).isEqualByComparingTo("75.5");
        assertThat(kpis.sacasPorEtapa()).containsOnlyKeys(EtapaProducao.values());
        assertThat(kpis.sacasPorEtapa().get(EtapaProducao.SECAGEM)).isEqualByComparingTo("35.5");
        assertThat(kpis.sacasPorEtapa().get(EtapaProducao.BENEFICIAMENTO)).isEqualByComparingTo("0");
    }

    @Test
    void producaoAcumuladaDaColheitaEPercentualDaMeta() {
        ProducaoAcumulada producao = ProducaoAcumulada.de(List.of(
                registro(HOJE.minusDays(10), "450", null, EtapaProducao.ARMAZENADO),
                registro(HOJE.minusDays(2), "370", null, EtapaProducao.SECAGEM)));

        assertThat(producao.sacas()).isEqualByComparingTo("820");
        assertThat(producao.ultimaData()).contains(HOJE.minusDays(2));
        assertThat(producao.qualidadeMedia()).isEmpty();
        assertThat(producao.percentualDe(1200)).isEqualByComparingTo("68.3");
    }
}
