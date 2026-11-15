package br.com.gestcafe.desktop.ui.componentes;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Aviso rápido no canto superior direito: entra deslizando da direita, some sozinho em 4 s
 * (ou ao clicar nele).
 *
 * <pre>
 * Toast.sucesso("Terreno salvo com sucesso.");
 * Toast.erro("Não foi possível salvar. Tente novamente.", excecao); // detalhe vai só para o log
 * </pre>
 */
public final class Toast extends HBox {

    private static final Logger log = LoggerFactory.getLogger(Toast.class);

    static final Duration TEMPO_NA_TELA = Duration.seconds(4);
    private static final Duration ANIMACAO = Duration.millis(220);
    private static final int MAXIMO_NA_TELA = 3;

    private enum Tipo {
        SUCESSO("toast-sucesso", Feather.CHECK_CIRCLE),
        ERRO("toast-erro", Feather.X_CIRCLE);

        private final String classeCss;
        private final Ikon icone;

        Tipo(String classeCss, Ikon icone) {
            this.classeCss = classeCss;
            this.icone = icone;
        }
    }

    private boolean saindo;

    private Toast(Tipo tipo, String mensagem) {
        getStyleClass().addAll("toast", tipo.classeCss);
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);
        setMaxWidth(380);

        FontIcon icone = new FontIcon(tipo.icone);
        icone.getStyleClass().add("toast-icone");
        Label texto = new Label(mensagem);
        texto.getStyleClass().add("toast-texto");
        texto.setWrapText(true);
        getChildren().addAll(icone, texto);

        setAccessibleText(mensagem);
        setOnMouseClicked(e -> sair());
    }

    public static void sucesso(String mensagem) {
        mostrar(Tipo.SUCESSO, mensagem);
    }

    public static void erro(String mensagem) {
        mostrar(Tipo.ERRO, mensagem);
    }

    /** Erro inesperado: a usuária vê a mensagem amigável; o detalhe técnico vai para o log. */
    public static void erro(String mensagem, Throwable causa) {
        log.error(mensagem, causa);
        mostrar(Tipo.ERRO, mensagem);
    }

    private static void mostrar(Tipo tipo, String mensagem) {
        // Pode ser chamado de qualquer thread (ex.: de dentro de uma Tarefa).
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> mostrar(tipo, mensagem));
            return;
        }
        Camadas camadas = Camadas.atual();
        if (camadas == null) {
            log.warn("Toast sem Camadas na janela: {}", mensagem);
            return;
        }
        VBox pilha = camadas.toasts();
        while (pilha.getChildren().size() >= MAXIMO_NA_TELA) {
            pilha.getChildren().removeFirst();
        }
        Toast toast = new Toast(tipo, mensagem);
        pilha.getChildren().add(toast);
        toast.entrar();
    }

    private void entrar() {
        setOpacity(0);
        setTranslateX(40);
        TranslateTransition desliza = new TranslateTransition(ANIMACAO, this);
        desliza.setToX(0);
        FadeTransition aparece = new FadeTransition(ANIMACAO, this);
        aparece.setToValue(1);
        PauseTransition espera = new PauseTransition(TEMPO_NA_TELA);
        SequentialTransition ciclo = new SequentialTransition(new ParallelTransition(desliza, aparece), espera);
        ciclo.setOnFinished(e -> sair());
        ciclo.play();
    }

    private void sair() {
        if (saindo) {
            return;
        }
        saindo = true;
        TranslateTransition desliza = new TranslateTransition(ANIMACAO, this);
        desliza.setToX(40);
        FadeTransition some = new FadeTransition(ANIMACAO, this);
        some.setToValue(0);
        ParallelTransition saida = new ParallelTransition(desliza, some);
        saida.setOnFinished(e -> {
            if (getParent() instanceof VBox pilha) {
                pilha.getChildren().remove(this);
            }
        });
        saida.play();
    }
}
