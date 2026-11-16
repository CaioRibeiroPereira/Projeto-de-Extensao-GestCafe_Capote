package br.com.gestcafe.desktop.ui.shell;

import java.util.EnumMap;
import java.util.Map;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Menu lateral fixo (260px, verde-escuro): logo, itens de navegação e rodapé.
 * O item da tela aberta fica vinho.
 */
public class Sidebar extends VBox {

    private final Navegador navegador;
    private final ToggleGroup grupo = new ToggleGroup();
    private final Map<Rota, ToggleButton> itens = new EnumMap<>(Rota.class);

    public Sidebar(Navegador navegador) {
        this.navegador = navegador;
        getStyleClass().add("sidebar");

        VBox menu = new VBox(4);
        VBox desenvolvimento = new VBox(4);
        VBox rodape = new VBox(4);
        rodape.getStyleClass().add("sidebar-rodape");

        for (Rota rota : Rota.values()) {
            if (!navegador.visivelNoMenu(rota)) {
                continue;
            }
            ToggleButton item = criarItem(rota);
            switch (rota.grupo()) {
                case MENU -> menu.getChildren().add(item);
                case RODAPE -> rodape.getChildren().add(item);
                case DESENVOLVIMENTO -> desenvolvimento.getChildren().add(item);
            }
        }
        rodape.getChildren().add(botaoSair());

        Region espaco = new Region();
        VBox.setVgrow(espaco, Priority.ALWAYS);
        getChildren().addAll(logo(), menu);
        if (!desenvolvimento.getChildren().isEmpty()) {
            Label secao = new Label("DESENVOLVIMENTO");
            secao.getStyleClass().add("sidebar-secao");
            desenvolvimento.getChildren().addFirst(secao);
            getChildren().add(desenvolvimento);
        }
        getChildren().addAll(espaco, rodape);

        // Quando a tela muda (por clique ou por código), o item certo fica vinho.
        navegador.rotaAtualProperty().addListener((obs, antes, depois) -> marcar(depois));
        marcar(navegador.getRotaAtual());
    }

    /** Coloca o foco do teclado no item da tela aberta. */
    public void focarItemAtivo() {
        ToggleButton ativo = itens.get(navegador.getRotaAtual());
        if (ativo != null) {
            ativo.requestFocus();
        }
    }

    private Node logo() {
        FontIcon cafe = new FontIcon(Feather.COFFEE);
        StackPane quadrado = new StackPane(cafe);
        quadrado.getStyleClass().add("sidebar-logo-quadrado");

        Label nome = new Label("GestCafé Capote");
        nome.getStyleClass().add("sidebar-titulo");
        Label subtitulo = new Label("Gestão Cafeeira");
        subtitulo.getStyleClass().add("sidebar-subtitulo");

        HBox logo = new HBox(12, quadrado, new VBox(2, nome, subtitulo));
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.getStyleClass().add("sidebar-logo");
        return logo;
    }

    private ToggleButton criarItem(Rota rota) {
        ToggleButton item = new ToggleButton(rota.rotulo(), new FontIcon(rota.icone()));
        item.getStyleClass().add("sidebar-item");
        item.setToggleGroup(grupo);
        item.setMaxWidth(Double.MAX_VALUE);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setOnAction(e -> {
            navegador.ir(rota);
            // Clicar de novo no item ativo não pode "desmarcá-lo".
            item.setSelected(true);
        });
        itens.put(rota, item);
        return item;
    }

    /** "Sair" só funciona quando houver login (próxima etapa); até lá fica desabilitado. */
    private Button botaoSair() {
        Button sair = new Button("Sair  ·  em breve", new FontIcon(Feather.LOG_OUT));
        sair.getStyleClass().add("sidebar-item");
        sair.setMaxWidth(Double.MAX_VALUE);
        sair.setAlignment(Pos.CENTER_LEFT);
        sair.setDisable(true);
        return sair;
    }

    private void marcar(Rota rota) {
        ToggleButton item = rota == null ? null : itens.get(rota);
        grupo.selectToggle(item);
    }
}
