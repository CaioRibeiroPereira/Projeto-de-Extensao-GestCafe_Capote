package br.com.gestcafe.desktop.ui.componentes;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Card com título, subtítulo e um gráfico — ou, sem dados, uma mensagem no lugar
 * (nunca um gráfico com número inventado).
 */
public class CardGrafico extends VBox {

    private final StackPane area = new StackPane();

    public CardGrafico(String titulo, String subtitulo) {
        getStyleClass().add("card");
        setSpacing(4);
        Label rotulo = new Label(titulo);
        rotulo.getStyleClass().add("card-title");
        Label apoio = new Label(subtitulo);
        apoio.getStyleClass().add("text-xs");
        apoio.setWrapText(true);
        area.getStyleClass().add("grafico-area");
        getChildren().addAll(rotulo, apoio, area);
    }

    /** Mostra o gráfico. */
    public void mostrar(Node grafico) {
        area.getChildren().setAll(grafico);
    }

    /** Mostra uma mensagem no lugar do gráfico (ex.: "Nenhuma colheita registrada"). */
    public void mostrarVazio(String mensagem) {
        FontIcon icone = new FontIcon(Feather.BAR_CHART_2);
        icone.getStyleClass().add("grafico-vazio-icone");
        Label texto = new Label(mensagem);
        texto.getStyleClass().add("grafico-vazio");
        texto.setWrapText(true);
        VBox vazio = new VBox(8, icone, texto);
        vazio.setAlignment(Pos.CENTER);
        area.getChildren().setAll(vazio);
    }
}
