package br.com.gestcafe.desktop.ui.componentes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class LeituraNumeroTest {

    @Test
    void leNumerosNoFormatoBrasileiro() {
        assertThat(LeituraNumero.decimal("12,5")).isEqualByComparingTo("12.5");
        assertThat(LeituraNumero.decimal(" 1.234,56 ")).isEqualByComparingTo("1234.56");
        assertThat(LeituraNumero.decimal("8")).isEqualByComparingTo("8");
    }

    @Test
    void aceitaPontoComoDecimalQuandoNaoHaVirgula() {
        assertThat(LeituraNumero.decimal("12.5")).isEqualByComparingTo("12.5");
    }

    @Test
    void vazioViraNulo() {
        assertThat(LeituraNumero.decimal("")).isNull();
        assertThat(LeituraNumero.decimal("   ")).isNull();
        assertThat(LeituraNumero.decimal(null)).isNull();
    }

    @Test
    void textoQueNaoENumeroDaErro() {
        assertThatThrownBy(() -> LeituraNumero.decimal("doze")).isInstanceOf(NumberFormatException.class);
        assertThatThrownBy(() -> LeituraNumero.decimal("1,2,3")).isInstanceOf(NumberFormatException.class);
    }

    @Test
    void inteiroUsaPontoComoMilhar() {
        assertThat(LeituraNumero.inteiro("1.200")).isEqualTo(1200);
        assertThat(LeituraNumero.inteiro(" 2026 ")).isEqualTo(2026);
        assertThat(LeituraNumero.inteiro("")).isNull();
        assertThatThrownBy(() -> LeituraNumero.inteiro("12,5")).isInstanceOf(NumberFormatException.class);
        assertThatThrownBy(() -> LeituraNumero.inteiro("mil")).isInstanceOf(NumberFormatException.class);
    }

    @Test
    void preencheOCampoNaEdicao() {
        assertThat(LeituraNumero.paraCampo(new BigDecimal("12.50"))).isEqualTo("12,5");
        assertThat(LeituraNumero.paraCampo(new BigDecimal("1234.00"))).isEqualTo("1234");
        assertThat(LeituraNumero.paraCampo(null)).isEmpty();
    }
}
