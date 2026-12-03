package br.com.gestcafe.core.safra;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class IndicadoresSafrasTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 3);

    private static SafraResumo safra(int ano, int meta, LocalDate inicio, LocalDate termino) {
        return new SafraResumo(UUID.randomUUID(), ano, meta, null, null, null, inicio, termino, null,
                StatusSafra.de(inicio, termino, HOJE), null);
    }

    @Test
    void statusVemDasDatas() {
        assertThat(StatusSafra.de(HOJE.plusDays(1), null, HOJE)).isEqualTo(StatusSafra.PLANEJADA);
        assertThat(StatusSafra.de(HOJE, HOJE, HOJE)).isEqualTo(StatusSafra.EM_ANDAMENTO);
        assertThat(StatusSafra.de(HOJE.minusYears(1), null, HOJE))
                .as("sem previsão de término continua em andamento").isEqualTo(StatusSafra.EM_ANDAMENTO);
        assertThat(StatusSafra.de(HOJE.minusDays(30), HOJE.minusDays(1), HOJE)).isEqualTo(StatusSafra.CONCLUIDA);
    }

    @Test
    void semSafrasNaoHaAtualNemVariacao() {
        IndicadoresSafras kpis = IndicadoresSafras.calcular(List.of());

        assertThat(kpis.atual()).isEmpty();
        assertThat(kpis.anterior()).isEmpty();
        assertThat(kpis.variacaoMetaPct()).isEmpty();
    }

    @Test
    void atualEAEmAndamentoEComparaComOAnoAnterior() {
        IndicadoresSafras kpis = IndicadoresSafras.calcular(List.of(
                safra(2027, 2000, LocalDate.of(2027, 5, 1), null),
                safra(2026, 1350, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 12, 31)),
                safra(2025, 1200, LocalDate.of(2025, 5, 1), LocalDate.of(2025, 10, 31))));

        assertThat(kpis.atual()).hasValueSatisfying(s -> assertThat(s.ano()).isEqualTo(2026));
        assertThat(kpis.anterior()).hasValueSatisfying(s -> assertThat(s.ano()).isEqualTo(2025));
        assertThat(kpis.variacaoMetaPct()).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("12.5"));
    }

    @Test
    void semNenhumaEmAndamentoUsaAMaisRecenteQueJaComecou() {
        IndicadoresSafras kpis = IndicadoresSafras.calcular(List.of(
                safra(2027, 2000, LocalDate.of(2027, 5, 1), null),
                safra(2025, 1200, LocalDate.of(2025, 5, 1), LocalDate.of(2025, 10, 31))));

        assertThat(kpis.atual()).hasValueSatisfying(s -> assertThat(s.ano()).isEqualTo(2025));
        assertThat(kpis.anterior()).as("não há safra de 2024").isEmpty();
        assertThat(kpis.variacaoMetaPct()).isEmpty();
    }

    @Test
    void variacaoNegativaEArredondada() {
        assertThat(IndicadoresSafras.variacao(1500, 1000)).isEqualByComparingTo("-33.3");
    }
}
