package br.com.gestcafe.desktop.ui.componentes;

import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * Círculo vinho com as iniciais do nome ("Maria Souza" → "MS").
 * Tamanhos: normal (40px) e pequeno (32px).
 */
public class Avatar extends StackPane {

    private final Label iniciais = new Label();

    public Avatar(String nome) {
        this(nome, false);
    }

    public Avatar(String nome, boolean pequeno) {
        getStyleClass().add("avatar");
        iniciais.getStyleClass().add("avatar-texto");
        if (pequeno) {
            getStyleClass().add("avatar-pequeno");
        }
        getChildren().add(iniciais);
        setNome(nome);
    }

    public void setNome(String nome) {
        iniciais.setText(Fmt.iniciais(nome));
        setAccessibleText(nome);
    }
}
