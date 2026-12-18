package br.com.gestcafe.desktop.ui.componentes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

import br.com.gestcafe.core.insumo.UnidadeInsumo;

/**
 * Toda a formatação pt-BR do sistema num lugar só (moeda, números, datas...).
 *
 * <p>Regra: nenhuma tela formata valor "na mão". Valor ausente ({@code null}) vira
 * {@link #VAZIO}, nunca um número inventado.</p>
 */
public final class Fmt {

    public static final Locale PT_BR = Locale.of("pt", "BR");
    /** Mostrado quando o valor não existe. */
    public static final String VAZIO = "—";

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);
    private static final DateTimeFormatter EXTENSO =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", PT_BR);
    private static final DateTimeFormatter MES_ANO = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR);
    private static final char ESPACO_INQUEBRAVEL = ' ';

    private Fmt() {
    }

    // ------------------------------------------------------------------ Dinheiro

    /** {@code 1234.5 → "R$ 1.234,50"}; negativo: {@code "-R$ 1.234,50"}. */
    public static String moeda(Number valor) {
        if (valor == null) {
            return VAZIO;
        }
        NumberFormat formato = NumberFormat.getCurrencyInstance(PT_BR);
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return formato.format(valor).replace(ESPACO_INQUEBRAVEL, ' ');
    }

    /** Para eixos de gráfico: {@code 850 → "R$850"}, {@code 12500 → "R$12,5k"}, {@code 1.2M → "R$1,2M"}. */
    public static String moedaCompacta(Number valor) {
        if (valor == null) {
            return VAZIO;
        }
        double v = valor.doubleValue();
        String sinal = v < 0 ? "-" : "";
        double abs = Math.abs(v);
        if (abs >= 1_000_000) {
            return sinal + "R$" + numeroCasas(abs / 1_000_000, 0, 1) + "M";
        }
        if (abs >= 1_000) {
            return sinal + "R$" + numeroCasas(abs / 1_000, 0, 1) + "k";
        }
        return sinal + "R$" + numeroCasas(abs, 0, 0);
    }

    // ------------------------------------------------------------------ Números

    /** Até 2 casas decimais: {@code 1234.5 → "1.234,5"}. */
    public static String numero(Number valor) {
        return valor == null ? VAZIO : numeroCasas(valor, 0, 2);
    }

    /** Casas fixas: {@code numero(3, 2) → "3,00"}. */
    public static String numero(Number valor, int casas) {
        return valor == null ? VAZIO : numeroCasas(valor, casas, casas);
    }

    /** Recebe de 0 a 100: {@code 35.5 → "35,5%"}. */
    public static String percentual(Number valor) {
        return valor == null ? VAZIO : numeroCasas(valor, 0, 1) + "%";
    }

    /** {@code 1 → "1 saca"}, {@code 1234 → "1.234 sacas"}. Saca = 60 kg de café beneficiado. */
    public static String sacas(Number valor) {
        if (valor == null) {
            return VAZIO;
        }
        return numeroCasas(valor, 0, 1) + (ehUm(valor) ? " saca" : " sacas");
    }

    /** Quantidade de insumo com a unidade: {@code "1.200 kg"}, {@code "1 saco"}, {@code "2 sacos"}. */
    public static String quantidade(BigDecimal valor, UnidadeInsumo unidade) {
        return valor == null ? VAZIO : numeroCasas(valor, 0, 2) + " " + unidade.para(valor);
    }

    /** {@code 12.5 → "12,5 ha"}. */
    public static String hectares(Number valor) {
        return valor == null ? VAZIO : numeroCasas(valor, 0, 2) + " ha";
    }

    // ------------------------------------------------------------------ Datas

    /** {@code 2026-11-06 → "06/11/2026"}. */
    public static String data(LocalDate data) {
        return data == null ? VAZIO : DATA.format(data);
    }

    /** {@code 2026-11-06 → "Sexta-feira, 6 de novembro de 2026"}. */
    public static String dataPorExtenso(LocalDate data) {
        return data == null ? VAZIO : maiuscula(EXTENSO.format(data));
    }

    /** {@code 2026-11 → "Novembro de 2026"}. */
    public static String mesAno(YearMonth mes) {
        return mes == null ? VAZIO : maiuscula(MES_ANO.format(mes));
    }

    /** {@code NOVEMBER → "Nov"} (para eixos de gráfico). */
    public static String mesAbreviado(Month mes) {
        if (mes == null) {
            return VAZIO;
        }
        String curto = mes.getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
        return maiuscula(curto);
    }

    /** "agora mesmo", "há 5 minutos", "há 2 horas", "ontem", "há 3 dias" ou a data. */
    public static String haQuanto(Instant quando) {
        return haQuanto(quando, Clock.systemDefaultZone());
    }

    /** Versão testável: o "agora" vem do relógio informado. */
    public static String haQuanto(Instant quando, Clock relogio) {
        if (quando == null) {
            return VAZIO;
        }
        Duration passado = Duration.between(quando, relogio.instant());
        long minutos = passado.toMinutes();
        if (minutos < 1) {
            return "agora mesmo";
        }
        if (minutos < 60) {
            return minutos == 1 ? "há 1 minuto" : "há " + minutos + " minutos";
        }
        long horas = passado.toHours();
        if (horas < 24) {
            return horas == 1 ? "há 1 hora" : "há " + horas + " horas";
        }
        long dias = passado.toDays();
        if (dias == 1) {
            return "ontem";
        }
        if (dias < 30) {
            return "há " + dias + " dias";
        }
        return "em " + data(LocalDate.ofInstant(quando, relogio.getZone()));
    }

    // ------------------------------------------------------------------ Texto

    /** Iniciais para o Avatar: {@code "Maria das Graças Souza" → "MS"}, {@code "Ana" → "A"}. */
    public static String iniciais(String nome) {
        if (nome == null || nome.isBlank()) {
            return "?";
        }
        String[] partes = nome.trim().split("\\s+");
        String primeira = partes[0].substring(0, 1);
        if (partes.length == 1) {
            return primeira.toUpperCase(PT_BR);
        }
        String ultima = partes[partes.length - 1].substring(0, 1);
        return (primeira + ultima).toUpperCase(PT_BR);
    }

    /** Primeira letra maiúscula: {@code "sexta-feira" → "Sexta-feira"}. */
    public static String maiuscula(String texto) {
        if (texto == null || texto.isEmpty()) {
            return texto;
        }
        return texto.substring(0, 1).toUpperCase(PT_BR) + texto.substring(1);
    }

    // ------------------------------------------------------------------ Interno

    private static String numeroCasas(Object valor, int minimo, int maximo) {
        NumberFormat formato = NumberFormat.getNumberInstance(PT_BR);
        formato.setMinimumFractionDigits(minimo);
        formato.setMaximumFractionDigits(maximo);
        // Arredondamento "escolar" (1,25 → 1,3); o padrão do Java é o bancário (1,25 → 1,2).
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return formato.format(valor);
    }

    private static boolean ehUm(Number valor) {
        return new BigDecimal(valor.toString()).compareTo(BigDecimal.ONE) == 0;
    }
}
