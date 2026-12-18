package br.com.gestcafe.desktop.ui.componentes;

import java.util.List;

import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * Dois campos de formulário na mesma linha, dividindo a largura por igual.
 * Se um deles estiver escondido, o outro ocupa a linha toda.
 *
 * <pre>
 * new VBox(16, new LinhaCampos(tipo, cafe), new LinhaCampos(sacas, data), observacao)
 * </pre>
 */
public class LinhaCampos extends HBox {

    /** Metade do modal largo: com a mesma largura de partida, os dois crescem igual. */
    private static final double LARGURA_CAMPO = 300;

    public LinhaCampos(CampoFormulario esquerda, CampoFormulario direita) {
        super(16, esquerda, direita);
        for (CampoFormulario campo : List.of(esquerda, direita)) {
            campo.setMinWidth(0);
            campo.setPrefWidth(LARGURA_CAMPO);
            HBox.setHgrow(campo, Priority.ALWAYS);
        }
    }
}
