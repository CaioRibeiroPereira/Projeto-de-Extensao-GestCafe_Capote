package br.com.gestcafe.desktop.ui.componentes;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FmtTest {

    @Nested
    class Dinheiro {

        @Test
        void moedaEmReais() {
            assertThat(Fmt.moeda(new BigDecimal("1234.5"))).isEqualTo("R$ 1.234,50");
            assertThat(Fmt.moeda(new BigDecimal("0"))).isEqualTo("R$ 0,00");
            assertThat(Fmt.moeda(new BigDecimal("1000000"))).isEqualTo("R$ 1.000.000,00");
        }

        @Test
        void moedaArredondaParaCimaNoMeio() {
            assertThat(Fmt.moeda(new BigDecimal("0.125"))).isEqualTo("R$ 0,13");
            assertThat(Fmt.moeda(new BigDecimal("2.345"))).isEqualTo("R$ 2,35");
        }

        @Test
        void moedaNegativa() {
            assertThat(Fmt.moeda(new BigDecimal("-89.9"))).isEqualTo("-R$ 89,90");
        }

        @Test
        void moedaCompactaParaEixos() {
            assertThat(Fmt.moedaCompacta(850)).isEqualTo("R$850");
            assertThat(Fmt.moedaCompacta(12_000)).isEqualTo("R$12k");
            assertThat(Fmt.moedaCompacta(12_500)).isEqualTo("R$12,5k");
            assertThat(Fmt.moedaCompacta(1_250_000)).isEqualTo("R$1,3M");
            assertThat(Fmt.moedaCompacta(-4_000)).isEqualTo("-R$4k");
        }
    }

    @Nested
    class Numeros {

        @Test
        void numeroComSeparadoresBrasileiros() {
            assertThat(Fmt.numero(1234.5)).isEqualTo("1.234,5");
            assertThat(Fmt.numero(new BigDecimal("1234.567"))).isEqualTo("1.234,57");
            assertThat(Fmt.numero(3, 2)).isEqualTo("3,00");
        }

        @Test
        void percentual() {
            assertThat(Fmt.percentual(35.5)).isEqualTo("35,5%");
            assertThat(Fmt.percentual(100)).isEqualTo("100%");
        }

        @Test
        void sacasNoSingularENoPlural() {
            assertThat(Fmt.sacas(1)).isEqualTo("1 saca");
            assertThat(Fmt.sacas(new BigDecimal("1.0"))).isEqualTo("1 saca");
            assertThat(Fmt.sacas(0)).isEqualTo("0 sacas");
            assertThat(Fmt.sacas(1234)).isEqualTo("1.234 sacas");
            assertThat(Fmt.sacas(12.5)).isEqualTo("12,5 sacas");
        }

        @Test
        void hectares() {
            assertThat(Fmt.hectares(new BigDecimal("12.5"))).isEqualTo("12,5 ha");
        }
    }

    @Nested
    class Datas {

        private final LocalDate sextaFeira = LocalDate.of(2026, 11, 6);

        @Test
        void dataCurta() {
            assertThat(Fmt.data(sextaFeira)).isEqualTo("06/11/2026");
        }

        @Test
        void dataPorExtensoComPrimeiraMaiuscula() {
            assertThat(Fmt.dataPorExtenso(sextaFeira)).isEqualTo("Sexta-feira, 6 de novembro de 2026");
        }

        @Test
        void mesAnoEMesAbreviado() {
            assertThat(Fmt.mesAno(YearMonth.of(2026, 11))).isEqualTo("Novembro de 2026");
            assertThat(Fmt.mesAbreviado(Month.NOVEMBER)).isEqualTo("Nov");
            assertThat(Fmt.mesAbreviado(Month.MARCH)).isEqualTo("Mar");
        }
    }

    @Nested
    class HaQuanto {

        private final Instant agora = Instant.parse("2026-11-11T15:00:00Z");
        private final Clock relogio = Clock.fixed(agora, ZoneId.of("America/Sao_Paulo"));

        private String ha(Duration tempo) {
            return Fmt.haQuanto(agora.minus(tempo), relogio);
        }

        @Test
        void minutosEHoras() {
            assertThat(ha(Duration.ofSeconds(20))).isEqualTo("agora mesmo");
            assertThat(ha(Duration.ofMinutes(1))).isEqualTo("há 1 minuto");
            assertThat(ha(Duration.ofMinutes(5))).isEqualTo("há 5 minutos");
            assertThat(ha(Duration.ofHours(1))).isEqualTo("há 1 hora");
            assertThat(ha(Duration.ofHours(3))).isEqualTo("há 3 horas");
        }

        @Test
        void diasEDataAntiga() {
            assertThat(ha(Duration.ofDays(1))).isEqualTo("ontem");
            assertThat(ha(Duration.ofDays(4))).isEqualTo("há 4 dias");
            assertThat(ha(Duration.ofDays(45))).isEqualTo("em 27/09/2026");
        }

        @Test
        void dataNoFuturoViraAgora() {
            assertThat(Fmt.haQuanto(agora.plusSeconds(30), relogio)).isEqualTo("agora mesmo");
        }
    }

    @Nested
    class Texto {

        @Test
        void iniciais() {
            assertThat(Fmt.iniciais("Maria das Graças Souza")).isEqualTo("MS");
            assertThat(Fmt.iniciais("  ana   paula ")).isEqualTo("AP");
            assertThat(Fmt.iniciais("Ângela")).isEqualTo("Â");
            assertThat(Fmt.iniciais("")).isEqualTo("?");
            assertThat(Fmt.iniciais(null)).isEqualTo("?");
        }
    }

    @Test
    void valorAusenteViraTraco() {
        assertThat(Fmt.moeda(null)).isEqualTo(Fmt.VAZIO);
        assertThat(Fmt.sacas(null)).isEqualTo(Fmt.VAZIO);
        assertThat(Fmt.data(null)).isEqualTo(Fmt.VAZIO);
        assertThat(Fmt.haQuanto(null)).isEqualTo(Fmt.VAZIO);
    }
}
