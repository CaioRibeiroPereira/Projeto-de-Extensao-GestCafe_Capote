package br.com.gestcafe.desktop.ui.shell;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import br.com.gestcafe.core.usuario.UsuarioResumo;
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
    private final ChangeListener<Rota> aoTrocarDeTela = (obs, antes, depois) -> mostrar(depois);

    public AppShell(Navegador navegador, ReadOnlyObjectProperty<UsuarioResumo> usuario, Runnable aoSair) {
        this.navegador = navegador;
        this.sidebar = new Sidebar(navegador, usuario, aoSair);
        getStyleClass().add("app-shell");

        corpo.getStyleClass().add("area-conteudo-corpo");
        rolagem.setFitToWidth(true);
        rolagem.getStyleClass().add("area-conteudo");

        setLeft(sidebar);
        setCenter(rolagem);

        navegador.rotaAtualProperty().addListener(aoTrocarDeTela);
    }

    /** Abre a tela inicial e deixa o foco no menu (assim a página não abre rolada). */
    public void iniciar(Rota rotaInicial) {
        if (rotaInicial == navegador.getRotaAtual()) {
            mostrar(rotaInicial); // mesma rota da sessão anterior: o navegador não avisaria a troca
        } else {
            navegador.ir(rotaInicial);
        }
        Platform.runLater(sidebar::focarItemAtivo);
    }

    /** Para de observar o navegador (chamado ao sair do sistema). */
    public void descartar() {
        navegador.rotaAtualProperty().removeListener(aoTrocarDeTela);
        sidebar.descartar();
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
