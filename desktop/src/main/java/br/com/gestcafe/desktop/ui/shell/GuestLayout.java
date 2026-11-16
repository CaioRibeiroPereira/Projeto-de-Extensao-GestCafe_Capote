package br.com.gestcafe.desktop.ui.shell;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Layout das telas de entrada (login, primeiro acesso): fundo vinho com círculos
 * decorativos, logo, título e um card branco no centro com o conteúdo.
 */
public class GuestLayout extends StackPane {

    public static final double LARGURA_CARD = 448;

    public GuestLayout(Node conteudoDoCard) {
        getStyleClass().add("guest");

        // Círculos decorativos saindo pelos cantos (recortados na borda da janela).
        Pane decoracao = new Pane();
        decoracao.setMouseTransparent(true);
        Circle superiorEsquerdo = circulo(320);
        superiorEsquerdo.centerXProperty().set(0);
        superiorEsquerdo.centerYProperty().set(0);
        Circle inferiorDireito = circulo(400);
        inferiorDireito.centerXProperty().bind(widthProperty());
        inferiorDireito.centerYProperty().bind(heightProperty());
        Circle superiorDireito = circulo(170);
        superiorDireito.centerXProperty().bind(widthProperty().multiply(0.82));
        superiorDireito.centerYProperty().set(-40);
        decoracao.getChildren().addAll(superiorEsquerdo, inferiorDireito, superiorDireito);

        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        FontIcon cafe = new FontIcon(Feather.COFFEE);
        StackPane logo = new StackPane(cafe);
        logo.getStyleClass().add("guest-logo");
        logo.setMaxSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);

        Label titulo = new Label("GestCafé Capote");
        titulo.getStyleClass().add("guest-titulo");
        Label subtitulo = new Label("Sistema de Gestão Cafeeira");
        subtitulo.getStyleClass().add("guest-subtitulo");

        VBox card = new VBox(conteudoDoCard);
        card.getStyleClass().add("guest-card");
        card.setMaxWidth(LARGURA_CARD);
        card.setPrefWidth(LARGURA_CARD);

        Label rodape = new Label("© 2026 GestCafé Capote — Tecnologia para o Campo");
        rodape.getStyleClass().add("guest-rodape");

        VBox centro = new VBox(12, logo, titulo, subtitulo, card, rodape);
        centro.setAlignment(Pos.CENTER);
        centro.setFillWidth(false);
        VBox.setMargin(card, new javafx.geometry.Insets(20, 0, 20, 0));

        getChildren().addAll(decoracao, centro);
    }

    private static Circle circulo(double raio) {
        Circle circulo = new Circle(raio);
        circulo.getStyleClass().add("guest-circulo");
        return circulo;
    }
}
