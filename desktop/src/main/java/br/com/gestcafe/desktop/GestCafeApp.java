package br.com.gestcafe.desktop;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import br.com.gestcafe.desktop.dev.CapturaTela;
import br.com.gestcafe.desktop.dev.CatalogoComponentesView;
import br.com.gestcafe.desktop.ui.componentes.Camadas;
import br.com.gestcafe.desktop.ui.shell.AppShell;
import br.com.gestcafe.desktop.ui.shell.Navegador;
import br.com.gestcafe.desktop.ui.shell.Rota;
import br.com.gestcafe.desktop.ui.tema.Tema;

/**
 * Aplicação JavaFX que carrega o Spring por dentro.
 *
 * <p>Ciclo de vida do JavaFX: {@code init()} (thread de fundo) → {@code start()}
 * (thread da interface) → {@code stop()} (ao fechar a janela).</p>
 */
public class GestCafeApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(GestCafeApp.class);

    static final String TITULO = "GestCafé Capote";
    static final double LARGURA_MINIMA = 1100;
    static final double ALTURA_MINIMA = 700;
    /** Ferramenta de dev: {@code -Dgestcafe.rota.inicial=CATALOGO} abre direto numa tela. */
    static final String PROPRIEDADE_ROTA_INICIAL = "gestcafe.rota.inicial";

    private ConfigurableApplicationContext contexto;
    private Exception falhaAoIniciar;

    /** Sobe o Spring fora da thread da interface (conecta no banco, cria os beans). */
    @Override
    public void init() {
        try {
            String[] args = getParameters().getRaw().toArray(String[]::new);
            contexto = new SpringApplicationBuilder(GestCafeDesktopApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run(args);
        } catch (Exception e) {
            log.error("Falha ao iniciar o Spring", e);
            falhaAoIniciar = e;
        }
    }

    @Override
    public void start(Stage janela) {
        if (falhaAoIniciar != null) {
            mostrarErroDeInicializacao();
            return;
        }

        // Menu lateral + área de conteúdo, dentro das camadas (modais e avisos por cima).
        AppShell shell = new AppShell(contexto.getBean(Navegador.class));
        Camadas raiz = new Camadas(shell);

        Scene cena = new Scene(raiz, LARGURA_MINIMA, ALTURA_MINIMA);
        Tema.aplicar(cena);

        janela.setTitle(TITULO);
        janela.setScene(cena);
        janela.setMinWidth(LARGURA_MINIMA);
        janela.setMinHeight(ALTURA_MINIMA);
        janela.setMaximized(true);
        shell.iniciar(rotaInicial());
        janela.show();

        if (contexto.getEnvironment().matchesProfiles("dev")) {
            Node catalogo = raiz.lookup("#" + CatalogoComponentesView.ID_CONTEUDO);
            CapturaTela.agendarSeSolicitado(catalogo != null ? catalogo : raiz);
        }
    }

    @Override
    public void stop() {
        if (contexto != null) {
            contexto.close();
        }
    }

    private static Rota rotaInicial() {
        String nome = System.getProperty(PROPRIEDADE_ROTA_INICIAL);
        if (nome == null || nome.isBlank()) {
            return Rota.DASHBOARD;
        }
        try {
            return Rota.valueOf(nome.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Rota inicial desconhecida: {}. Abrindo o Dashboard.", nome);
            return Rota.DASHBOARD;
        }
    }

    private void mostrarErroDeInicializacao() {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(TITULO);
        alerta.setHeaderText("Não foi possível abrir o sistema");
        alerta.setContentText("""
                O GestCafé não conseguiu acessar o banco de dados.

                Se você está desenvolvendo: confira se o Docker está aberto e rode \
                "docker compose up -d" na pasta do projeto.

                Os detalhes técnicos foram gravados no arquivo de log.""");
        alerta.showAndWait();
        Platform.exit();
    }
}
