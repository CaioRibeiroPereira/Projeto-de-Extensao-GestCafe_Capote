package br.com.gestcafe.core.producao;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.gestcafe.core.safra.SafraResumo;
import br.com.gestcafe.core.safra.StatusSafra;

class GraficosProducaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 9);

    private static RegistroResumo registro(UUID safra, LocalDate data, String sacas, String nota) {
        return new RegistroResumo(UUID.randomUUID(), UUID.randomUUID(), safra, data.getYear(), UUID.randomUUID(),
                "Talhão 1", data, new BigDecimal(sacas), nota == null ? null : new BigDecimal(nota),
                EtapaProducao.ARMAZENADO);
    }

    private static SafraResumo safra(int ano, int meta, LocalDate inicio, LocalDate termino) {
        return new SafraResumo(UUID.randomUUID(), ano, meta, null, null, null, inicio, termino, null,
                StatusSafra.de(inicio, termino, HOJE), null);
    }

    @Test
    void ultimosMesesPreencheMesSemColheitaComZeroEAtravessaOAno() {
        UUID s = UUID.randomUUID();
        List<RegistroResumo> registros = List.of(
                registro(s, LocalDate.of(2026, 12, 2), "60", null),
                registro(s, LocalDate.of(2026, 10, 8), "140", "86"),
                registro(s, LocalDate.of(2026, 10, 29), "60", "90"),
                registro(s, LocalDate.of(2026, 5, 1), "999", null));

        List<PontoMensal> pontos = GraficosProducao.ultimosMeses(registros, YearMonth.from(HOJE), 6);

        assertThat(pontos).extracting(PontoMensal::mes)
                .containsExactly(YearMonth.of(2026, 7), YearMonth.of(2026, 8), YearMonth.of(2026, 9),
                        YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12));
        assertThat(pontos.get(3).sacas()).isEqualByComparingTo("200");
        // (140×86 + 60×90) / 200 = 87,2
        assertThat(pontos.get(3).qualidade()).hasValueSatisfying(q -> assertThat(q).isEqualByComparingTo("87.2"));
        assertThat(pontos.get(4).sacas()).isEqualByComparingTo("0");
        assertThat(pontos.get(4).qualidade()).isEmpty();
        assertThat(GraficosProducao.ultimosMeses(registros, YearMonth.of(2027, 2), 6).getFirst().mes())
                .isEqualTo(YearMonth.of(2026, 9));
    }

    @Test
    void mensalDaSafraVaiDoInicioAtePrevisaoESoContaASafra() {
        SafraResumo atual = safra(2026, 1400, LocalDate.of(2026, 5, 10), LocalDate.of(2026, 12, 20));
        List<RegistroResumo> registros = List.of(
                registro(atual.id(), LocalDate.of(2026, 9, 3), "100", null),
                registro(UUID.randomUUID(), LocalDate.of(2026, 9, 4), "500", null));

        List<PontoMensal> pontos = GraficosProducao.daSafra(registros, atual, HOJE);

        assertThat(pontos).hasSize(8);
        assertThat(pontos.getFirst().mes()).isEqualTo(YearMonth.of(2026, 5));
        assertThat(pontos.getLast().mes()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(pontos.get(4).sacas()).as("setembro, só da safra").isEqualByComparingTo("100");
    }

    @Test
    void mensalDaSafraSemPrevisaoVaiAteHojeLimitadoA12Meses() {
        SafraResumo longa = safra(2025, 1000, LocalDate.of(2025, 3, 1), null);

        List<PontoMensal> pontos = GraficosProducao.daSafra(List.of(), longa, HOJE);

        assertThat(pontos).hasSize(GraficosProducao.MAXIMO_MESES_SAFRA);
        assertThat(pontos.getLast().mes()).isEqualTo(YearMonth.of(2026, 2));
    }

    @Test
    void comparacaoMostraAsCincoSafrasMaisRecentesQueJaComecaram() {
        List<SafraResumo> safras = new java.util.ArrayList<>();
        for (int ano = 2020; ano <= 2026; ano++) {
            safras.add(safra(ano, 1000 + ano - 2020, LocalDate.of(ano, 5, 1), LocalDate.of(ano, 11, 30)));
        }
        safras.add(safra(2027, 1500, LocalDate.of(2027, 5, 1), null));
        SafraResumo s2026 = safras.get(6);
        Map<UUID, ProducaoAcumulada> producao = Map.of(s2026.id(), ProducaoAcumulada.de(List.of(
                registro(s2026.id(), LocalDate.of(2026, 9, 1), "800", "85"))));

        List<PontoSafra> pontos = GraficosProducao.comparacao(safras, producao, HOJE);

        assertThat(pontos).extracting(PontoSafra::ano).containsExactly(2022, 2023, 2024, 2025, 2026);
        assertThat(pontos.getLast().colhido()).isEqualByComparingTo("800");
        assertThat(pontos.getLast().qualidade()).hasValueSatisfying(q -> assertThat(q).isEqualByComparingTo("85"));
        assertThat(pontos.getFirst().colhido()).as("safra sem registro = zero").isEqualByComparingTo("0");
    }
}
