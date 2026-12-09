package br.com.gestcafe.desktop.ui.componentes;

import java.util.Objects;

import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

/**
 * Botões grudados em que só um fica marcado (como um "segmented control" do iOS).
 *
 * <pre>
 * ControleSegmentado modo = new ControleSegmentado();
 * modo.adicionar("Normal", true);
 * modo.adicionarDesabilitado("Comparar Anos", "Em breve");
 * </pre>
 */
public class ControleSegmentado extends HBox {

    private final ToggleGroup grupo = new ToggleGroup();

    public ControleSegmentado() {
        getStyleClass().add("controle-segmentado");
        // Clicar no item já marcado não pode deixar o controle sem nada marcado.
        grupo.selectedToggleProperty().addListener((obs, antes, depois) -> {
            if (depois == null && antes != null) {
                grupo.selectToggle(antes);
            }
        });
    }

    /** Acrescenta uma opção; {@code marcada} = começa escolhida. */
    public ToggleButton adicionar(String texto, boolean marcada) {
        ToggleButton botao = new ToggleButton(Objects.requireNonNull(texto));
        botao.getStyleClass().add("segmento");
        botao.setToggleGroup(grupo);
        botao.setSelected(marcada);
        getChildren().add(botao);
        return botao;
    }

    /** Acrescenta uma opção que ainda não funciona, com a explicação no tooltip. */
    public ToggleButton adicionarDesabilitado(String texto, String motivo) {
        ToggleButton botao = adicionar(texto + " · " + motivo.toLowerCase(Fmt.PT_BR), false);
        botao.setDisable(true);
        // Tooltip não aparece em nó desabilitado; por isso o motivo vai no próprio texto também.
        Tooltip.install(this, new Tooltip(texto + ": " + motivo));
        return botao;
    }

    public Toggle getSelecionado() {
        return grupo.getSelectedToggle();
    }
}
