package br.com.gestcafe.core.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class NivelEstoqueTest {

    @ParameterizedTest(name = "{0}% → {1}")
    @CsvSource({
            "0,      CRITICO",
            "15,     CRITICO",
            "20,     CRITICO",
            "20.01,  BAIXO",
            "35,     BAIXO",
            "40,     BAIXO",
            "40.01,  NORMAL",
            "75,     NORMAL",
            "100,    NORMAL"
    })
    void classificaPeloPercentual(double percentual, NivelEstoque esperado) {
        assertThat(NivelEstoque.de(percentual)).isEqualTo(esperado);
    }

    @Test
    void calculaPercentualPelaQuantidadeEMaximo() {
        assertThat(NivelEstoque.percentual(new BigDecimal("30"), new BigDecimal("200"))).isEqualTo(15.0);
        assertThat(NivelEstoque.de(new BigDecimal("30"), new BigDecimal("200"))).isEqualTo(NivelEstoque.CRITICO);
        assertThat(NivelEstoque.de(new BigDecimal("70"), new BigDecimal("200"))).isEqualTo(NivelEstoque.BAIXO);
        assertThat(NivelEstoque.de(new BigDecimal("150"), new BigDecimal("200"))).isEqualTo(NivelEstoque.NORMAL);
    }

    @Test
    void limitaPercentualEntreZeroECem() {
        assertThat(NivelEstoque.percentual(new BigDecimal("500"), new BigDecimal("200"))).isEqualTo(100.0);
        assertThat(NivelEstoque.percentual(new BigDecimal("-5"), new BigDecimal("200"))).isZero();
        assertThat(NivelEstoque.percentual(null, new BigDecimal("200"))).isZero();
    }

    @Test
    void recusaMaximoInvalido() {
        assertThatThrownBy(() -> NivelEstoque.percentual(BigDecimal.ONE, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NivelEstoque.percentual(BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
