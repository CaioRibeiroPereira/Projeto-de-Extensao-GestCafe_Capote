package br.com.gestcafe.core.comum;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class NumeroBrTest {

    @Test
    void usaPontoDeMilharEVirgulaSemZerosSobrando() {
        assertThat(NumeroBr.texto(new BigDecimal("8200.00"))).isEqualTo("8.200");
        assertThat(NumeroBr.texto(new BigDecimal("42.50"))).isEqualTo("42,5");
        assertThat(NumeroBr.texto(new BigDecimal("1234567.891"))).isEqualTo("1.234.567,891");
        assertThat(NumeroBr.texto(new BigDecimal("1E+3"))).isEqualTo("1.000");
        assertThat(NumeroBr.texto(BigDecimal.ZERO)).isEqualTo("0");
    }
}
