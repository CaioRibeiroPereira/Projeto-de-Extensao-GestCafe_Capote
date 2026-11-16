package br.com.gestcafe.desktop.ui.shell;

import javafx.scene.Node;
import javafx.scene.layout.VBox;

import br.com.gestcafe.desktop.ui.componentes.CabecalhoPagina;

/**
 * Tela provisória para as rotas que ainda não foram construídas: só o cabeçalho
 * da página (título e subtítulo). Sem botões que não fazem nada e sem números inventados.
 */
public final class TelaEmConstrucao {

    private TelaEmConstrucao() {
    }

    public static Node criar(Rota rota) {
        VBox tela = new VBox(new CabecalhoPagina(rota.rotulo(), rota.subtitulo()));
        tela.getStyleClass().add("tela-em-construcao");
        return tela;
    }
}
