package br.com.gestcafe.desktop.ui.componentes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import javafx.util.StringConverter;

/**
 * Converte texto ⇄ data no padrão brasileiro para o campo {@link Data}.
 *
 * <p>Aceita "06/11/2026" e também a forma curta "6/11/2026". Datas impossíveis
 * (31/02) são recusadas: o campo volta ao valor anterior em vez de inventar outra data.</p>
 */
public class ConversorData extends StringConverter<LocalDate> {

    private static final DateTimeFormatter COMPLETO =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter CURTO =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);

    @Override
    public String toString(LocalDate data) {
        return data == null ? "" : COMPLETO.format(data);
    }

    /**
     * @return a data, ou {@code null} se o texto estiver vazio
     * @throws DateTimeParseException se o texto não for uma data válida (o DatePicker
     *         trata isso mantendo o valor anterior)
     */
    @Override
    public LocalDate fromString(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.trim();
        try {
            return LocalDate.parse(limpo, COMPLETO);
        } catch (DateTimeParseException e) {
            return LocalDate.parse(limpo, CURTO);
        }
    }
}
