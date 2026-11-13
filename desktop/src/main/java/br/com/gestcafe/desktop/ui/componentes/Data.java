package br.com.gestcafe.desktop.ui.componentes;

import java.time.LocalDate;

import javafx.scene.control.DatePicker;

/**
 * Campo de data com o visual do tema e formato brasileiro (dd/mm/aaaa).
 * O calendário aparece em português porque o {@code Launcher} define o idioma pt-BR.
 */
public class Data extends DatePicker {

    public Data() {
        this(null);
    }

    public Data(LocalDate valorInicial) {
        super(valorInicial);
        getStyleClass().add("campo");
        setConverter(new ConversorData());
        setPromptText("dd/mm/aaaa");
        setShowWeekNumbers(false);
        setMaxWidth(Double.MAX_VALUE);
    }
}
