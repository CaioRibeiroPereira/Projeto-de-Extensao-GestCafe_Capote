package br.com.gestcafe.desktop.ui.componentes;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.concurrent.Task;
import javafx.concurrent.WorkerStateEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Fábrica de botões do tema. Nenhuma tela monta botão "na mão".
 *
 * <pre>
 * Button novo = Botoes.primario("Adicionar Terreno", Feather.PLUS);
 * Botoes.executar(salvar, "Salvando…", Tarefas.de(() -> service.salvar(dto)));
 * </pre>
 */
public final class Botoes {

    /** Variantes visuais (cada uma é uma classe CSS em components.css). */
    public enum Variante {
        PRIMARIO("btn-default"),
        CONTORNO("btn-outline"),
        DESTRUTIVO("btn-destructive"),
        AMBAR("btn-amber"),
        SECUNDARIO("btn-secondary"),
        FANTASMA("btn-ghost"),
        LINK("btn-link");

        private final String classeCss;

        Variante(String classeCss) {
            this.classeCss = classeCss;
        }

        public String classeCss() {
            return classeCss;
        }
    }

    /** Tamanhos: pequeno 32px, normal 36px, grande 44px. */
    public enum Tamanho {
        PEQUENO("btn-sm"),
        NORMAL(null),
        GRANDE("btn-lg");

        private final String classeCss;

        Tamanho(String classeCss) {
            this.classeCss = classeCss;
        }

        public String classeCss() {
            return classeCss;
        }
    }

    static final String CLASSE_OCUPADO = "ocupado";

    private Botoes() {
    }

    // ------------------------------------------------------------------ Atalhos por variante

    public static Button primario(String texto, Ikon icone) {
        return criar(Variante.PRIMARIO, Tamanho.NORMAL, texto, icone);
    }

    public static Button primario(String texto) {
        return primario(texto, null);
    }

    public static Button contorno(String texto, Ikon icone) {
        return criar(Variante.CONTORNO, Tamanho.NORMAL, texto, icone);
    }

    public static Button destrutivo(String texto, Ikon icone) {
        return criar(Variante.DESTRUTIVO, Tamanho.NORMAL, texto, icone);
    }

    public static Button ambar(String texto, Ikon icone) {
        return criar(Variante.AMBAR, Tamanho.NORMAL, texto, icone);
    }

    public static Button secundario(String texto) {
        return criar(Variante.SECUNDARIO, Tamanho.NORMAL, texto, null);
    }

    public static Button fantasma(String texto, Ikon icone) {
        return criar(Variante.FANTASMA, Tamanho.NORMAL, texto, icone);
    }

    public static Button link(String texto) {
        return criar(Variante.LINK, Tamanho.NORMAL, texto, null);
    }

    /**
     * Botão só com ícone. A {@code dica} aparece ao passar o mouse e é lida por
     * leitores de tela (acessibilidade), já que não há texto visível.
     */
    public static Button icone(Ikon icone, Variante variante, String dica) {
        Button botao = criar(variante, Tamanho.NORMAL, null, icone);
        botao.getStyleClass().add("btn-icon");
        botao.setTooltip(new Tooltip(dica));
        botao.setAccessibleText(dica);
        return botao;
    }

    /** Forma completa: qualquer variante, tamanho, texto e ícone (ambos opcionais). */
    public static Button criar(Variante variante, Tamanho tamanho, String texto, Ikon icone) {
        Button botao = new Button(texto);
        botao.getStyleClass().addAll("btn", variante.classeCss());
        if (tamanho.classeCss() != null) {
            botao.getStyleClass().add(tamanho.classeCss());
        }
        if (icone != null) {
            botao.setGraphic(new FontIcon(icone));
        }
        return botao;
    }

    // ------------------------------------------------------------------ Estado "Salvando…"

    /**
     * Executa a tarefa em segundo plano com o botão em estado ocupado.
     *
     * <p>Enquanto roda: botão desabilitado (evita clique duplo), texto trocado
     * (ex.: "Salvando…") e um ícone girando. Ao terminar — com sucesso, erro ou
     * cancelamento — tudo volta ao normal. Os {@code setOnSucceeded/setOnFailed}
     * que a tela registrar na tarefa continuam funcionando.</p>
     */
    public static <T> Task<T> executar(Button botao, String textoOcupado, Task<T> tarefa) {
        String textoOriginal = botao.getText();
        Node graficoOriginal = botao.getGraphic();
        boolean estavaDesabilitado = botao.isDisable();

        FontIcon girando = new FontIcon(Feather.LOADER);
        RotateTransition rotacao = new RotateTransition(Duration.seconds(1), girando);
        rotacao.setByAngle(360);
        rotacao.setCycleCount(Animation.INDEFINITE);
        rotacao.setInterpolator(Interpolator.LINEAR);

        botao.setDisable(true);
        botao.setText(textoOcupado);
        botao.setGraphic(girando);
        botao.getStyleClass().add(CLASSE_OCUPADO);
        rotacao.play();

        EventHandler<WorkerStateEvent> restaurar = evento -> {
            rotacao.stop();
            botao.setText(textoOriginal);
            botao.setGraphic(graficoOriginal);
            botao.setDisable(estavaDesabilitado);
            botao.getStyleClass().remove(CLASSE_OCUPADO);
        };
        tarefa.addEventHandler(WorkerStateEvent.WORKER_STATE_SUCCEEDED, restaurar);
        tarefa.addEventHandler(WorkerStateEvent.WORKER_STATE_FAILED, restaurar);
        tarefa.addEventHandler(WorkerStateEvent.WORKER_STATE_CANCELLED, restaurar);

        return Tarefas.executar(tarefa);
    }
}
