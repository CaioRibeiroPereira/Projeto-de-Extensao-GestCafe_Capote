package br.com.gestcafe.desktop.ui.componentes;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Converte o número digitado num campo de texto (jeito brasileiro) em {@link BigDecimal}.
 * É o caminho inverso do {@link Fmt}.
 *
 * <ul>
 *   <li>{@code "12,5"} → 12.5 &nbsp; {@code "1.234,56"} → 1234.56 (ponto = milhar quando há vírgula)</li>
 *   <li>{@code "12.5"} → 12.5 (sem vírgula, o ponto vale como decimal: muita gente digita assim)</li>
 *   <li>vazio → {@code null} (campo opcional não preenchido)</li>
 * </ul>
 */
public final class LeituraNumero {

    private LeituraNumero() {
    }

    /** Lança {@link NumberFormatException} se o texto não for um número. */
    public static BigDecimal decimal(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.trim().replace(" ", "");
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(',', '.');
        }
        if (!limpo.matches("-?\\d+(\\.\\d+)?")) {
            throw new NumberFormatException("Número inválido: " + texto);
        }
        return new BigDecimal(limpo);
    }

    /**
     * Para formulários: se o texto não for um número, põe a mensagem em {@code erros} (na chave
     * {@code campo}) e devolve {@code null}.
     */
    public static BigDecimal decimal(String texto, String campo, Map<String, String> erros) {
        try {
            return decimal(texto);
        } catch (NumberFormatException e) {
            erros.put(campo, "Digite só números, como 120 ou 86,5.");
            return null;
        }
    }

    /**
     * Número inteiro (ano, sacas): aqui o ponto é sempre separador de milhar,
     * então {@code "1.200"} → 1200. Vazio → {@code null}; com vírgula ou letras → erro.
     */
    public static Integer inteiro(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.trim().replace(" ", "").replace(".", "");
        if (!limpo.matches("-?\\d{1,9}")) {
            throw new NumberFormatException("Inteiro inválido: " + texto);
        }
        return Integer.valueOf(limpo);
    }

    /** Texto para preencher o campo na edição ({@code 12.50 → "12,5"}); {@code null} vira vazio. */
    public static String paraCampo(BigDecimal valor) {
        if (valor == null) {
            return "";
        }
        return valor.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
