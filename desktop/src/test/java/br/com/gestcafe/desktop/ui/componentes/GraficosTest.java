package br.com.gestcafe.desktop.ui.componentes;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class GraficosTest {

    @Test
    void faixaFicaFixaQuandoOsValoresCabem() {
        assertThat(Graficos.faixa(85, 96, Arrays.asList(86.5, null, 90))).isEqualTo(new Graficos.Faixa(85, 96));
        // Perto da borda, mas dentro: não alarga.
        assertThat(Graficos.faixa(85, 96, List.of(85.5, 95.5))).isEqualTo(new Graficos.Faixa(85, 96));
    }

    @Test
    void faixaAlargaParaNenhumPontoSumir() {
        Graficos.Faixa faixa = Graficos.faixa(85, 96, List.of(83.5, 97.2));

        assertThat(faixa.minimo()).isEqualTo(82);
        assertThat(faixa.maximo()).isEqualTo(99);
    }

    @Test
    void rotuloDoMesComEsemAno() {
        assertThat(Graficos.mes(YearMonth.of(2026, 10), false)).isEqualTo("Out");
        assertThat(Graficos.mes(YearMonth.of(2027, 1), true)).isEqualTo("Jan/27");
        assertThat(Graficos.variosAnos(List.of(YearMonth.of(2026, 12), YearMonth.of(2027, 1)))).isTrue();
        assertThat(Graficos.variosAnos(List.of(YearMonth.of(2026, 7), YearMonth.of(2026, 12)))).isFalse();
    }
}
