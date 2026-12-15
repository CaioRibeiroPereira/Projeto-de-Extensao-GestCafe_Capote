package br.com.gestcafe.core.estoque;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class IndicadoresEstoqueTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 15);

    private static ItemEstoqueResumo item(String saldo, boolean movimentado) {
        return new ItemEstoqueResumo(UUID.randomUUID(), "Café", new BigDecimal("100"), new BigDecimal(saldo),
                movimentado, List.of());
    }

    private static ArmazemResumo armazem(String capacidade, String ocupado) {
        return new ArmazemResumo(UUID.randomUUID(), "Armazém", new BigDecimal(capacidade), new BigDecimal(ocupado),
                List.of());
    }

    private static MovimentacaoResumo mov(TipoMovimentacao tipo, LocalDate data) {
        return new MovimentacaoResumo(UUID.randomUUID(), tipo, UUID.randomUUID(), "Café", null, null, null, null,
                BigDecimal.TEN, data, null);
    }

    @Test
    void somaOcupacaoEContaAlertas() {
        IndicadoresEstoque kpis = IndicadoresEstoque.calcular(
                List.of(item("80", true), item("40", true), item("20", true), item("0", false)),
                List.of(armazem("300", "120"), armazem("100", "20")), List.of(), HOJE);

        assertThat(kpis.totalSacas()).isEqualByComparingTo("140");
        assertThat(kpis.ocupacaoPct()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("35"));
        assertThat(kpis.itensEmAlerta()).as("baixo + crítico; item nunca movimentado não conta").isEqualTo(2);
        assertThat(kpis.itensCriticos()).isEqualTo(1);
        assertThat(kpis.totalItens()).isEqualTo(4);
    }

    @Test
    void contaSoAsMovimentacoesDoMes() {
        IndicadoresEstoque kpis = IndicadoresEstoque.calcular(List.of(), List.of(), List.of(
                mov(TipoMovimentacao.ENTRADA, HOJE), mov(TipoMovimentacao.ENTRADA, HOJE.withDayOfMonth(1)),
                mov(TipoMovimentacao.SAIDA, HOJE), mov(TipoMovimentacao.TRANSFERENCIA, HOJE),
                mov(TipoMovimentacao.SAIDA, HOJE.minusMonths(1)), mov(TipoMovimentacao.SAIDA, HOJE.minusYears(1))),
                HOJE);

        assertThat(kpis.movimentacoesMes()).isEqualTo(4);
        assertThat(kpis.entradasMes()).isEqualTo(2);
        assertThat(kpis.saidasMes()).isEqualTo(1);
        assertThat(kpis.ocupacaoPct()).as("sem armazém não há ocupação").isEmpty();
    }

    @Test
    void armazemFicaQuaseCheioApartirDe90PorCento() {
        assertThat(armazem("100", "89.9").quaseCheio()).isFalse();
        assertThat(armazem("100", "90").quaseCheio()).isTrue();
        assertThat(armazem("100", "90").livre()).isEqualByComparingTo("10");
    }
}
