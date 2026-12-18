package br.com.gestcafe.desktop.ui.componentes;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import org.kordamp.ikonli.feather.Feather;

/**
 * Janela de diálogo que aparece por cima da tela (criar, editar, detalhes).
 *
 * <p>Fundo escuro, card branco centralizado, botão X, animação de entrada
 * (aparece e cresce de 95% para 100%). Fecha com ESC, com o X ou clicando fora.</p>
 * <pre>
 * Button salvar = Botoes.primario("Salvar");
 * Modal modal = Modal.abrir("Novo Terreno", "Preencha os dados da área.", formulario,
 *         Botoes.secundario("Cancelar"), salvar);
 * ...
 * modal.fechar();
 * </pre>
 */
public class Modal extends VBox {

    public static final double LARGURA = 512;
    public static final double LARGURA_LARGA = 672;
    private static final Duration ANIMACAO = Duration.millis(160);
    private static final double MARGEM_VERTICAL = 64;
    /** O -fx-padding de .modal-card no components.css. */
    private static final double MARGEM_INTERNA = 24;

    private final StackPane camada = new StackPane();
    private Runnable aoFechar;
    private boolean fechando;

    private Modal(String titulo, String descricao, Node conteudo, Node[] rodape, double largura) {
        getStyleClass().add("modal-card");
        setSpacing(16);
        setMaxWidth(largura);
        setPrefWidth(largura);

        Label rotuloTitulo = new Label(titulo);
        rotuloTitulo.getStyleClass().add("modal-titulo");
        rotuloTitulo.setWrapText(true);
        VBox textos = new VBox(4, rotuloTitulo);
        if (descricao != null && !descricao.isBlank()) {
            Label rotuloDescricao = new Label(descricao);
            rotuloDescricao.getStyleClass().add("modal-descricao");
            rotuloDescricao.setWrapText(true);
            textos.getChildren().add(rotuloDescricao);
        }
        HBox.setHgrow(textos, Priority.ALWAYS);
        Button fecharBotao = Botoes.icone(Feather.X, Botoes.Variante.FANTASMA, "Fechar");
        fecharBotao.getStyleClass().add("btn-sm");
        fecharBotao.setOnAction(e -> fechar());
        HBox cabecalho = new HBox(12, textos, fecharBotao);
        cabecalho.setAlignment(Pos.TOP_LEFT);

        // Conteúdo rola se for maior que a janela; cabeçalho e rodapé ficam fixos.
        StackPane corpo = new StackPane(conteudo);
        corpo.getStyleClass().add("modal-conteudo");
        ScrollPane rolagem = new ScrollPane(corpo) {
            /** Altura do conteúdo JÁ com os textos quebrados na largura do modal (senão ficam cortados). */
            @Override
            protected double computePrefHeight(double larguraPedida) {
                return snapSizeY(corpo.prefHeight(largura - 2 * MARGEM_INTERNA));
            }
        };
        rolagem.setFitToWidth(true);
        rolagem.getStyleClass().add("modal-rolagem");
        VBox.setVgrow(rolagem, Priority.SOMETIMES);

        getChildren().addAll(cabecalho, rolagem);
        if (rodape != null && rodape.length > 0) {
            HBox barraRodape = new HBox(8, rodape);
            barraRodape.setAlignment(Pos.CENTER_RIGHT);
            barraRodape.getStyleClass().add("modal-rodape");
            getChildren().add(barraRodape);
        }

        Region fundo = new Region();
        fundo.getStyleClass().add("modal-fundo");
        fundo.setOnMouseClicked(e -> fechar());

        camada.getChildren().addAll(fundo, this);
        camada.heightProperty().addListener((obs, antes, depois) -> requestLayout());
        camada.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                e.consume();
                fechar();
            }
        });
    }

    /**
     * Altura máxima = altura do conteúdo, limitada à janela (menos uma margem).
     * Sem isso o StackPane esticaria o card até ocupar a tela toda.
     */
    @Override
    protected double computeMaxHeight(double largura) {
        double conteudo = computePrefHeight(largura);
        double disponivel = camada.getHeight() - MARGEM_VERTICAL;
        return disponivel > 0 ? Math.min(conteudo, disponivel) : conteudo;
    }

    /** Abre um modal de largura normal (512px). {@code rodape}: botões à direita, embaixo. */
    public static Modal abrir(String titulo, String descricao, Node conteudo, Node... rodape) {
        return mostrar(new Modal(titulo, descricao, conteudo, rodape, LARGURA));
    }

    /** Abre um modal largo (672px), para formulários e detalhes maiores. */
    public static Modal abrirLargo(String titulo, String descricao, Node conteudo, Node... rodape) {
        return mostrar(new Modal(titulo, descricao, conteudo, rodape, LARGURA_LARGA));
    }

    /** Ação executada depois que o modal termina de fechar (ex.: recarregar a lista). */
    public void setAoFechar(Runnable acao) {
        this.aoFechar = acao;
    }

    /** Fecha com a animação inversa e remove da tela. Chamar duas vezes não tem efeito. */
    public void fechar() {
        if (fechando) {
            return;
        }
        fechando = true;
        ParallelTransition saida = animacao(1, 0, 1, 0.95);
        saida.setOnFinished(e -> {
            if (camada.getParent() instanceof StackPane pai) {
                pai.getChildren().remove(camada);
            }
            if (aoFechar != null) {
                aoFechar.run();
            }
        });
        saida.play();
    }

    private static Modal mostrar(Modal modal) {
        Camadas camadas = Camadas.atual();
        if (camadas == null) {
            throw new IllegalStateException("A janela precisa usar Camadas para exibir modais");
        }
        camadas.modais().getChildren().add(modal.camada);
        modal.animacao(0, 1, 0.95, 1).play();
        // Foco dentro do modal: ESC funciona e o Tab começa pelo primeiro campo.
        Platform.runLater(() -> {
            Node primeiro = modal.lookup(".campo");
            if (primeiro != null) {
                primeiro.requestFocus();
            } else {
                modal.camada.requestFocus();
            }
        });
        return modal;
    }

    private ParallelTransition animacao(double opacidadeDe, double opacidadePara, double escalaDe, double escalaPara) {
        FadeTransition fade = new FadeTransition(ANIMACAO, camada);
        fade.setFromValue(opacidadeDe);
        fade.setToValue(opacidadePara);
        ScaleTransition zoom = new ScaleTransition(ANIMACAO, this);
        zoom.setFromX(escalaDe);
        zoom.setFromY(escalaDe);
        zoom.setToX(escalaPara);
        zoom.setToY(escalaPara);
        ParallelTransition juntas = new ParallelTransition(fade, zoom);
        juntas.setInterpolator(Interpolator.EASE_OUT);
        return juntas;
    }
}
