package br.com.gestcafe.desktop.ui.componentes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class ResponsivoTest {

    @ParameterizedTest(name = "KPIs com {0}px → {1} coluna(s)")
    @CsvSource({"0, 1", "400, 1", "519, 1", "520, 2", "900, 2", "960, 4", "1600, 4"})
    void kpis(double largura, int colunas) {
        assertThat(Responsivo.KPIS.colunasPara(largura)).isEqualTo(colunas);
    }

    @ParameterizedTest(name = "Cards com {0}px → {1} coluna(s)")
    @CsvSource({"300, 1", "600, 2", "999, 2", "1000, 3"})
    void cards(double largura, int colunas) {
        assertThat(Responsivo.CARDS.colunasPara(largura)).isEqualTo(colunas);
    }

    @Test
    void larguraNegativaUsaPrimeiraFaixa() {
        assertThat(Responsivo.KPIS.colunasPara(-10)).isEqualTo(1);
    }

    @Test
    void exigeRegraParaLarguraZero() {
        assertThatThrownBy(() -> new Responsivo(Map.of(500.0, 2)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
