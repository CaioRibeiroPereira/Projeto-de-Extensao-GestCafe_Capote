package br.com.gestcafe.desktop.ui.shell;

import java.util.EnumMap;
import java.util.Map;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import br.com.gestcafe.core.usuario.UsuarioResumo;
import br.com.gestcafe.desktop.ui.componentes.Avatar;

/**
 * Menu lateral fixo (260px, verde-escuro): logo, itens de navegação, usuário logado e Sair.
 * O item da tela aberta fica vinho.
 */
public class Sidebar extends VBox {

    private final Navegador navegador;
    private final ToggleGroup grupo = new ToggleGroup();
    private final Map<Rota, ToggleButton> itens = new EnumMap<>(Rota.class);
    private final ChangeListener<Rota> aoTrocarDeTela = (obs, antes, depois) -> marcar(depois);

    private final Avatar avatar = new Avatar("", true);
    private final Label nomeUsuario = new Label();
    private final Label papelUsuario = new Label();
    private final ReadOnlyObjectProperty<UsuarioResumo> usuario;
    private final ChangeListener<UsuarioResumo> aoMudarUsuario = (obs, antes, depois) -> mostrarUsuario(depois);

    public Sidebar(Navegador navegador, ReadOnlyObjectProperty<UsuarioResumo> usuario, Runnable aoSair) {
        this.navegador = navegador;
        this.usuario = usuario;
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
        rodape.getChildren().addAll(blocoUsuario(), botaoSair(aoSair));

        // Logo e rodapé ficam fixos; só a lista de telas rola se a janela for baixa.
        VBox navegacao = new VBox(16, menu);
        if (!desenvolvimento.getChildren().isEmpty()) {
            Label secao = new Label("DESENVOLVIMENTO");
            secao.getStyleClass().add("sidebar-secao");
            desenvolvimento.getChildren().addFirst(secao);
            navegacao.getChildren().add(desenvolvimento);
        }
        ScrollPane rolagem = new ScrollPane(navegacao);
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.getStyleClass().add("sidebar-rolagem");
        VBox.setVgrow(rolagem, Priority.ALWAYS);

        getChildren().addAll(logo(), rolagem, rodape);

        // Quando a tela muda (por clique ou por código), o item certo fica vinho.
        navegador.rotaAtualProperty().addListener(aoTrocarDeTela);
        marcar(navegador.getRotaAtual());
        usuario.addListener(aoMudarUsuario);
        mostrarUsuario(usuario.get());
    }

    /** Coloca o foco do teclado no item da tela aberta. */
    public void focarItemAtivo() {
        ToggleButton ativo = itens.get(navegador.getRotaAtual());
        if (ativo != null) {
            ativo.requestFocus();
        }
    }

    /** Para de observar o navegador e a sessão (chamado ao sair do sistema). */
    public void descartar() {
        navegador.rotaAtualProperty().removeListener(aoTrocarDeTela);
        usuario.removeListener(aoMudarUsuario);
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

    private Node blocoUsuario() {
        nomeUsuario.getStyleClass().add("sidebar-usuario-nome");
        papelUsuario.getStyleClass().add("sidebar-usuario-papel");
        VBox textos = new VBox(2, nomeUsuario, papelUsuario);
        HBox bloco = new HBox(10, avatar, textos);
        bloco.setAlignment(Pos.CENTER_LEFT);
        bloco.getStyleClass().add("sidebar-usuario");
        return bloco;
    }

    private void mostrarUsuario(UsuarioResumo dados) {
        avatar.setNome(dados == null ? "" : dados.nome());
        nomeUsuario.setText(dados == null ? "" : dados.nome());
        papelUsuario.setText(dados == null ? "" : dados.papel().rotulo());
    }

    private Button botaoSair(Runnable aoSair) {
        Button sair = new Button("Sair", new FontIcon(Feather.LOG_OUT));
        sair.getStyleClass().add("sidebar-item");
        sair.setMaxWidth(Double.MAX_VALUE);
        sair.setAlignment(Pos.CENTER_LEFT);
        sair.setOnAction(e -> aoSair.run());
        return sair;
    }

    private void marcar(Rota rota) {
        ToggleButton item = rota == null ? null : itens.get(rota);
        grupo.selectToggle(item);
    }
}
