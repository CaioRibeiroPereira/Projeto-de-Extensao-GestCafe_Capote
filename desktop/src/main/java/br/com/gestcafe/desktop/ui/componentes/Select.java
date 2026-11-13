package br.com.gestcafe.desktop.ui.componentes;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

/**
 * Lista de seleção com o visual do tema.
 *
 * <p>O {@code rotulador} diz qual texto mostrar para cada item, sem precisar de
 * {@code toString()} no objeto (como o {@code getOptionLabel} de um select no React):</p>
 * <pre>
 * Select&lt;Variedade&gt; variedade = new Select&lt;&gt;("Selecione a variedade", Variedade::getNome);
 * variedade.setItens(service.listarVariedades());
 * </pre>
 */
public class Select<T> extends ComboBox<T> {

    private final Function<T, String> rotulador;

    public Select(String textoVazio, Function<T, String> rotulador) {
        this.rotulador = Objects.requireNonNull(rotulador);
        getStyleClass().add("campo");
        setPromptText(textoVazio);
        setMaxWidth(Double.MAX_VALUE);
        setVisibleRowCount(8);
        setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : Select.this.rotulador.apply(item);
            }

            @Override
            public T fromString(String texto) {
                // Lista não editável: nunca converte texto digitado em item.
                return null;
            }
        });
    }

    /** Substitui as opções da lista. */
    public void setItens(Collection<T> itens) {
        setItems(FXCollections.observableArrayList(itens));
    }
}
