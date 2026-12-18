package br.com.gestcafe.core.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.gestcafe.core.estoque.ArmazemResumo;
import br.com.gestcafe.core.estoque.ItemEstoqueResumo;
import br.com.gestcafe.core.producao.ColheitaResumo;
import br.com.gestcafe.core.producao.ProducaoAcumulada;
import br.com.gestcafe.core.producao.StatusColheita;
import br.com.gestcafe.core.terreno.StatusTerreno;
import br.com.gestcafe.core.terreno.TerrenoResumo;

class AlertasDashboardTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 9);

    private static ColheitaResumo colheita(String terreno, StatusColheita status, LocalDate termino, String colhido) {
        ProducaoAcumulada producao = new ProducaoAcumulada(new BigDecimal(colhido), java.util.Optional.empty(),
                java.util.Optional.empty());
        return new ColheitaResumo(UUID.randomUUID(), UUID.randomUUID(), 2026, UUID.randomUUID(), terreno, 100,
                null, HOJE.minusMonths(3), termino, status, producao);
    }

    private static TerrenoResumo terreno(String nome, LocalDate proxima) {
        return new TerrenoResumo(UUID.randomUUID(), nome, BigDecimal.TEN, StatusTerreno.EM_PRODUCAO, null, null,
                null, proxima, null);
    }

    /** Só terrenos e colheitas, com o estoque vazio. */
    private static List<Alerta> gerar(List<TerrenoResumo> terrenos, List<ColheitaResumo> colheitas, LocalDate hoje) {
        return AlertasDashboard.gerar(terrenos, colheitas, List.of(), List.of(), List.of(), hoje);
    }

    private static ItemEstoqueResumo cafe(String nome, String saldo, boolean movimentado) {
        return new ItemEstoqueResumo(UUID.randomUUID(), nome, new BigDecimal("300"), new BigDecimal(saldo),
                movimentado, List.of());
    }

    private static ArmazemResumo armazem(String nome, String ocupado) {
        return new ArmazemResumo(UUID.randomUUID(), nome, new BigDecimal("200"), new BigDecimal(ocupado), List.of());
    }

    @Test
    void estoqueCriticoEhPerigoEArmazemQuaseCheioEhAtencao() {
        List<Alerta> alertas = AlertasDashboard.gerar(List.of(), List.of(),
                List.of(cafe("Bourbon", "45.5", true), cafe("Só baixo", "100", true), cafe("Novo", "0", false)),
                List.of(armazem("Tulha", "190"), armazem("Folgado", "20")), List.of(), HOJE);

        assertThat(alertas).extracting(Alerta::descricao).containsExactly(
                "Bourbon está com 45,5 de 300 sacas do estoque ideal.",
                "Tulha está com 95% da capacidade ocupada.");
        assertThat(alertas).extracting(Alerta::nivel)
                .containsExactly(Alerta.Nivel.PERIGO, Alerta.Nivel.ATENCAO);
    }

    @Test
    void colheitaAtivaQuePassouDaPrevisaoEhPerigo() {
        List<Alerta> alertas = gerar(List.of(), List.of(
                colheita("Talhão da Serra", StatusColheita.EM_ANDAMENTO, HOJE.minusDays(2), "70")), HOJE);

        assertThat(alertas).singleElement().satisfies(a -> {
            assertThat(a.nivel()).isEqualTo(Alerta.Nivel.PERIGO);
            assertThat(a.descricao()).contains("Talhão da Serra", "07/12/2026", "70% da meta");
        });
    }

    @Test
    void colheitaPertoDoFimSoAvisaSeEstiverAbaixoDe80PorCento() {
        List<Alerta> alertas = gerar(List.of(), List.of(
                colheita("Abaixo", StatusColheita.EM_ANDAMENTO, HOJE.plusDays(10), "50"),
                colheita("Quase lá", StatusColheita.FINALIZANDO, HOJE.plusDays(10), "85"),
                colheita("Longe do fim", StatusColheita.EM_ANDAMENTO, HOJE.plusDays(40), "10")), HOJE);

        assertThat(alertas).extracting(Alerta::nivel).containsExactly(Alerta.Nivel.ATENCAO);
        assertThat(alertas.getFirst().descricao()).startsWith("Abaixo termina em 10 dias");
    }

    @Test
    void colheitaConcluidaNaoGeraAlerta() {
        assertThat(gerar(List.of(), List.of(
                colheita("Velha", StatusColheita.CONCLUIDA, HOJE.minusDays(30), "40")), HOJE)).isEmpty();
    }

    @Test
    void terrenoComColheitaNos30DiasEhInformacaoEOsMaisGravesVemPrimeiro() {
        List<Alerta> alertas = gerar(
                List.of(terreno("Talhão Alto", HOJE.plusDays(12)), terreno("Distante", HOJE.plusDays(90)),
                        terreno("Sem data", null)),
                List.of(colheita("Talhão da Serra", StatusColheita.EM_ANDAMENTO, HOJE.minusDays(1), "90")), HOJE);

        assertThat(alertas).extracting(Alerta::nivel)
                .containsExactly(Alerta.Nivel.PERIGO, Alerta.Nivel.INFORMACAO);
        assertThat(alertas.get(1).descricao()).contains("Talhão Alto", "21/12/2026", "em 12 dias");
    }
}
