package br.com.gestcafe.desktop.ui.componentes;

import javafx.scene.control.TextArea;

/** Campo de texto longo (observações) com o visual do tema e quebra de linha automática. */
public class AreaTexto extends TextArea {

    public AreaTexto(String textoVazio) {
        getStyleClass().add("campo");
        setPromptText(textoVazio);
        setWrapText(true);
        setPrefRowCount(3);
        setMaxWidth(Double.MAX_VALUE);
    }
}
