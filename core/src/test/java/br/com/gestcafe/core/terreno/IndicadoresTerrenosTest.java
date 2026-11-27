package br.com.gestcafe.core.terreno;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class IndicadoresTerrenosTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 27);
    private static final UUID CATUAI = UUID.randomUUID();
    private static final UUID MUNDO_NOVO = UUID.randomUUID();

    private static TerrenoResumo terreno(String nome, String area, StatusTerreno status, UUID variedade,
            LocalDate colheita) {
        return new TerrenoResumo(UUID.randomUUID(), nome, new BigDecimal(area), status, variedade, null,
                null, colheita, null);
    }

    @Test
    void semTerrenosTudoZeradoESemProximaColheita() {
        IndicadoresTerrenos kpis = IndicadoresTerrenos.calcular(List.of(), HOJE);

        assertThat(kpis.areaTotalHa()).isEqualByComparingTo("0");
        assertThat(kpis.totalTerrenos()).isZero();
        assertThat(kpis.emProducao()).isZero();
        assertThat(kpis.variedades()).isZero();
        assertThat(kpis.proximaColheita()).isEmpty();
    }

    @Test
    void somaAreaContaEmProducaoEVariedadesDiferentes() {
        IndicadoresTerrenos kpis = IndicadoresTerrenos.calcular(List.of(
                terreno("Serra", "12.5", StatusTerreno.EM_PRODUCAO, CATUAI, null),
                terreno("Baixada", "8.25", StatusTerreno.EM_PRODUCAO, CATUAI, null),
                terreno("Grota", "4", StatusTerreno.MANUTENCAO, MUNDO_NOVO, null),
                terreno("Novo", "1", StatusTerreno.PRE_COLHEITA, null, null)), HOJE);

        assertThat(kpis.areaTotalHa()).isEqualByComparingTo("25.75");
        assertThat(kpis.totalTerrenos()).isEqualTo(4);
        assertThat(kpis.emProducao()).isEqualTo(2);
        assertThat(kpis.variedades()).as("Catuaí repetido conta uma vez; sem variedade não conta").isEqualTo(2);
    }

    @Test
    void proximaColheitaEAFuturaMaisProximaIgnorandoDatasPassadas() {
        IndicadoresTerrenos kpis = IndicadoresTerrenos.calcular(List.of(
                terreno("Passado", "1", StatusTerreno.EM_PRODUCAO, null, HOJE.minusDays(1)),
                terreno("Longe", "1", StatusTerreno.EM_PRODUCAO, null, HOJE.plusDays(40)),
                terreno("Perto", "1", StatusTerreno.EM_PRODUCAO, null, HOJE.plusDays(12))), HOJE);

        assertThat(kpis.proximaColheita()).hasValueSatisfying(p -> {
            assertThat(p.terreno()).isEqualTo("Perto");
            assertThat(p.data()).isEqualTo(HOJE.plusDays(12));
            assertThat(p.diasFaltando()).isEqualTo(12);
        });
    }

    @Test
    void colheitaHojeConta() {
        IndicadoresTerrenos kpis = IndicadoresTerrenos.calcular(List.of(
                terreno("Hoje", "1", StatusTerreno.PRE_COLHEITA, null, HOJE)), HOJE);

        assertThat(kpis.proximaColheita()).hasValueSatisfying(p -> assertThat(p.diasFaltando()).isZero());
    }

    @Test
    void faixaDeProdutividade() {
        assertThat(FaixaProdutividade.de(null)).isNull();
        assertThat(FaixaProdutividade.de(new BigDecimal("30"))).isEqualTo(FaixaProdutividade.ALTA);
        assertThat(FaixaProdutividade.de(new BigDecimal("29.9"))).isEqualTo(FaixaProdutividade.MEDIA);
        assertThat(FaixaProdutividade.de(new BigDecimal("20"))).isEqualTo(FaixaProdutividade.MEDIA);
        assertThat(FaixaProdutividade.de(new BigDecimal("19.9"))).isEqualTo(FaixaProdutividade.BAIXA);
    }
}
