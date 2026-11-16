package br.com.gestcafe.desktop.ui.componentes;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Raiz da janela com três camadas empilhadas, nesta ordem:
 * <ol>
 *   <li>conteúdo (a tela atual)</li>
 *   <li>camada de modais ({@link Modal})</li>
 *   <li>camada de avisos ({@link Toast}), no canto superior direito</li>
 * </ol>
 *
 * <p>Modal e Toast não abrem janelas separadas do Windows: aparecem por cima da tela,
 * como um portal do React ({@code createPortal}). O sistema tem uma única janela,
 * então a última {@code Camadas} criada fica registrada como a ativa.</p>
 */
public class Camadas extends StackPane {

    private static Camadas atual;

    private final StackPane modais = new StackPane();
    private final VBox toasts = new VBox(8);

    public Camadas(Node conteudo) {
        getStyleClass().add("camadas");

        // As camadas vazias deixam o clique passar para a tela de baixo.
        modais.setPickOnBounds(false);
        toasts.setPickOnBounds(false);
        toasts.setFillWidth(false);
        toasts.setAlignment(Pos.TOP_RIGHT);
        toasts.setPadding(new Insets(24));

        getChildren().addAll(conteudo, modais, toasts);
        atual = this;
    }

    /** O que está na camada de baixo (o AppShell ou o layout de login). */
    public Node getConteudo() {
        return getChildren().getFirst();
    }

    /** Troca a camada de baixo (ex.: do login para o sistema). Modais abertos são fechados. */
    public void setConteudo(Node conteudo) {
        modais.getChildren().clear();
        getChildren().set(0, conteudo);
    }

    /** As camadas da janela aberta, ou {@code null} se ainda não existir. */
    public static Camadas atual() {
        return atual;
    }

    StackPane modais() {
        return modais;
    }

    VBox toasts() {
        return toasts;
    }
}
