package br.com.gestcafe.desktop.ui.componentes;

import javafx.animation.PauseTransition;
import javafx.scene.control.Button;
import javafx.util.Duration;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Exclusão em dois cliques, sem caixa de diálogo:
 * o primeiro clique deixa o botão vermelho escrito "Confirmar" por 3 segundos;
 * o segundo clique (dentro desse tempo) executa a ação. Passou o tempo, volta ao normal.
 */
public class BotaoExcluir extends Button {

    static final Duration TEMPO_PARA_CONFIRMAR = Duration.seconds(3);
    private static final String TEXTO = "Excluir";
    private static final String TEXTO_CONFIRMAR = "Confirmar";

    private final PauseTransition espera = new PauseTransition(TEMPO_PARA_CONFIRMAR);
    private Runnable aoConfirmar = () -> { };
    private boolean aguardandoConfirmacao;

    public BotaoExcluir() {
        super(TEXTO, new FontIcon(Feather.TRASH_2));
        getStyleClass().addAll("btn", "btn-ghost", "btn-sm", "botao-excluir");
        espera.setOnFinished(e -> voltarAoNormal());
        setOnAction(e -> clicar());
    }

    /** Ação executada no segundo clique. */
    public void setAoConfirmar(Runnable acao) {
        this.aoConfirmar = acao;
    }

    private void clicar() {
        if (aguardandoConfirmacao) {
            voltarAoNormal();
            aoConfirmar.run();
            return;
        }
        aguardandoConfirmacao = true;
        setText(TEXTO_CONFIRMAR);
        getStyleClass().remove("btn-ghost");
        getStyleClass().add("btn-destructive");
        espera.playFromStart();
    }

    private void voltarAoNormal() {
        espera.stop();
        aguardandoConfirmacao = false;
        setText(TEXTO);
        getStyleClass().remove("btn-destructive");
        if (!getStyleClass().contains("btn-ghost")) {
            getStyleClass().add("btn-ghost");
        }
    }
}
