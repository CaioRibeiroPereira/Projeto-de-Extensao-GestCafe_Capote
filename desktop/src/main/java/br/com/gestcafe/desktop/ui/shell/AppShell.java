package br.com.gestcafe.desktop.ui.shell;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import br.com.gestcafe.desktop.ui.componentes.Toast;

/**
 * Layout das telas do sistema: menu lateral fixo à esquerda e área de conteúdo
 * à direita. Só a área de conteúdo rola; a janela e o menu ficam parados.
 *
 * <p>Fica dentro das {@code Camadas} (que cuidam de modais e avisos).</p>
 */
public class AppShell extends BorderPane {

    private static final Logger log = LoggerFactory.getLogger(AppShell.class);

    private final Navegador navegador;
    private final Sidebar sidebar;
    private final StackPane corpo = new StackPane();
    private final ScrollPane rolagem = new ScrollPane(corpo);

    public AppShell(Navegador navegador) {
        this.navegador = navegador;
        this.sidebar = new Sidebar(navegador);
        getStyleClass().add("app-shell");

        corpo.getStyleClass().add("area-conteudo-corpo");
        rolagem.setFitToWidth(true);
        rolagem.getStyleClass().add("area-conteudo");

        setLeft(sidebar);
        setCenter(rolagem);

        navegador.rotaAtualProperty().addListener((obs, antes, depois) -> mostrar(depois));
        if (navegador.getRotaAtual() != null) {
            mostrar(navegador.getRotaAtual());
        }
    }

    /** Abre a tela inicial e deixa o foco no menu (assim a página não abre rolada). */
    public void iniciar(Rota rotaInicial) {
        navegador.ir(rotaInicial);
        Platform.runLater(sidebar::focarItemAtivo);
    }

    private void mostrar(Rota rota) {
        Node tela;
        try {
            tela = navegador.criarTela(rota);
        } catch (RuntimeException e) {
            log.error("Erro ao abrir a tela {}", rota, e);
            Toast.erro("Não foi possível abrir a tela " + rota.rotulo() + ". Tente novamente.");
            tela = TelaEmConstrucao.criar(rota);
        }
        corpo.getChildren().setAll(tela);
        rolagem.setVvalue(0);
    }
}
