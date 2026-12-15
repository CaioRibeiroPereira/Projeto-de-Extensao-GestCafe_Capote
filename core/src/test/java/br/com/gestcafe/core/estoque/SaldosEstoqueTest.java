package br.com.gestcafe.core.estoque;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SaldosEstoqueTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 15);
    private static final UUID CAFE = UUID.randomUUID();
    private static final UUID OUTRO = UUID.randomUUID();
    private static final UUID TULHA = UUID.randomUUID();
    private static final UUID SEDE = UUID.randomUUID();

    private static MovimentacaoResumo mov(UUID item, UUID origem, UUID destino, String sacas, LocalDate data) {
        TipoMovimentacao tipo = origem == null ? TipoMovimentacao.ENTRADA
                : destino == null ? TipoMovimentacao.SAIDA : TipoMovimentacao.TRANSFERENCIA;
        return new MovimentacaoResumo(UUID.randomUUID(), tipo, item, "Café", origem, "Origem", destino, "Destino",
                new BigDecimal(sacas), data, null);
    }

    @Test
    void saldoEhEntradaMenosSaidaPorItemEArmazem() {
        SaldosEstoque saldos = new SaldosEstoque(List.of(
                mov(CAFE, null, TULHA, "100", HOJE.minusDays(5)),
                mov(CAFE, TULHA, SEDE, "30", HOJE.minusDays(3)),
                mov(CAFE, TULHA, null, "20.5", HOJE),
                mov(OUTRO, null, TULHA, "10", HOJE)));

        assertThat(saldos.de(CAFE, TULHA)).isEqualByComparingTo("49.5");
        assertThat(saldos.de(CAFE, SEDE)).isEqualByComparingTo("30");
        assertThat(saldos.doArmazem(TULHA)).isEqualByComparingTo("59.5");
    }

    @Test
    void menorSaldoOlhaDaDataEmDiante() {
        SaldosEstoque saldos = new SaldosEstoque(List.of(
                mov(CAFE, null, TULHA, "100", HOJE.minusDays(10)),
                mov(CAFE, TULHA, null, "90", HOJE.minusDays(5)),
                mov(CAFE, null, TULHA, "200", HOJE)));

        assertThat(saldos.menorDesde(CAFE, TULHA, HOJE.minusDays(20))).isEqualByComparingTo("0");
        assertThat(saldos.menorDesde(CAFE, TULHA, HOJE.minusDays(8))).isEqualByComparingTo("10");
        assertThat(saldos.menorDesde(CAFE, TULHA, HOJE)).isEqualByComparingTo("210");
    }

    @Test
    void entradaESaidaNoMesmoDiaContamPeloFimDoDia() {
        SaldosEstoque saldos = new SaldosEstoque(List.of(
                mov(CAFE, TULHA, null, "50", HOJE),
                mov(CAFE, null, TULHA, "50", HOJE)));

        assertThat(saldos.menorDesde(CAFE, TULHA, HOJE)).isEqualByComparingTo("0");
        assertThat(saldos.maiorOcupacaoDesde(TULHA, HOJE)).isEqualByComparingTo("0");
    }

    @Test
    void maiorOcupacaoSomaTodosOsItens() {
        SaldosEstoque saldos = new SaldosEstoque(List.of(
                mov(CAFE, null, TULHA, "60", HOJE.minusDays(4)),
                mov(OUTRO, null, TULHA, "30", HOJE.minusDays(2)),
                mov(CAFE, TULHA, null, "50", HOJE.minusDays(1))));

        assertThat(saldos.maiorOcupacaoDesde(TULHA, HOJE.minusDays(4))).isEqualByComparingTo("90");
        assertThat(saldos.maiorOcupacaoDesde(TULHA, HOJE)).isEqualByComparingTo("40");
    }
}
