package br.com.gestcafe.desktop.ui.componentes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.junit.jupiter.api.Test;

class ConversorDataTest {

    private final ConversorData conversor = new ConversorData();

    @Test
    void mostraNoFormatoBrasileiro() {
        assertThat(conversor.toString(LocalDate.of(2026, 11, 6))).isEqualTo("06/11/2026");
        assertThat(conversor.toString(null)).isEmpty();
    }

    @Test
    void aceitaFormaCompletaECurta() {
        assertThat(conversor.fromString("06/11/2026")).isEqualTo(LocalDate.of(2026, 11, 6));
        assertThat(conversor.fromString("6/11/2026")).isEqualTo(LocalDate.of(2026, 11, 6));
        assertThat(conversor.fromString("  29/02/2028 ")).isEqualTo(LocalDate.of(2028, 2, 29));
    }

    @Test
    void textoVazioViraNulo() {
        assertThat(conversor.fromString("")).isNull();
        assertThat(conversor.fromString("   ")).isNull();
        assertThat(conversor.fromString(null)).isNull();
    }

    @Test
    void recusaDataImpossivelEmVezDeInventarOutra() {
        assertThatThrownBy(() -> conversor.fromString("31/02/2026")).isInstanceOf(DateTimeParseException.class);
        assertThatThrownBy(() -> conversor.fromString("29/02/2026")).isInstanceOf(DateTimeParseException.class);
        assertThatThrownBy(() -> conversor.fromString("amanhã")).isInstanceOf(DateTimeParseException.class);
    }
}
