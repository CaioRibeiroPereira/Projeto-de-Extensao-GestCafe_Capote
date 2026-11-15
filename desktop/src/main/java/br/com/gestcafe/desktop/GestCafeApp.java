package br.com.gestcafe.desktop;

import java.io.IOException;
import java.net.URL;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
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
    public void start(Stage janela) throws IOException {
        if (falhaAoIniciar != null) {
            mostrarErroDeInicializacao();
            return;
        }

        boolean dev = contexto.getEnvironment().matchesProfiles("dev");
        // Perfil dev: abre o Catálogo de Componentes (até o AppShell existir, na Parte 4).
        Parent tela = dev ? contexto.getBean(CatalogoComponentesView.class).criar() : carregarJanelaPrincipal();
        // Camadas: tela + modais + avisos (Modal e Toast aparecem por cima, na mesma janela).
        Camadas raiz = new Camadas(tela);

        Scene cena = new Scene(raiz, LARGURA_MINIMA, ALTURA_MINIMA);
        Tema.aplicar(cena);

        janela.setTitle(TITULO);
        janela.setScene(cena);
        janela.setMinWidth(LARGURA_MINIMA);
        janela.setMinHeight(ALTURA_MINIMA);
        janela.setMaximized(true);
        janela.show();

        if (dev) {
            CapturaTela.agendarSeSolicitado(raiz.lookup("#" + CatalogoComponentesView.ID_CONTEUDO));
        }
    }

    private Parent carregarJanelaPrincipal() throws IOException {
        FXMLLoader loader = new FXMLLoader(recurso("/fxml/janela-principal.fxml"));
        // Os controllers das telas passam a ser beans do Spring (recebem Services por injeção).
        loader.setControllerFactory(contexto::getBean);
        return loader.load();
    }

    @Override
    public void stop() {
        if (contexto != null) {
            contexto.close();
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

    private static URL recurso(String caminho) {
        URL url = GestCafeApp.class.getResource(caminho);
        if (url == null) {
            throw new IllegalStateException("Recurso não encontrado: " + caminho);
        }
        return url;
    }
}
