package br.com.gestcafe.desktop.ui.componentes;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * O que aparece quando não há dados: ícone grande cinza, frase amigável e,
 * opcionalmente, um botão de ação. Nunca mostramos números inventados.
 *
 * <pre>
 * new EstadoVazio(Feather.MAP, "Nenhum terreno cadastrado ainda.",
 *         "Adicionar o primeiro", this::abrirModalNovo);
 * </pre>
 */
public class EstadoVazio extends VBox {

    /** Sem botão de ação. */
    public EstadoVazio(Ikon icone, String mensagem) {
        this(icone, mensagem, null, null);
    }

    public EstadoVazio(Ikon icone, String mensagem, String textoAcao, Runnable acao) {
        getStyleClass().add("estado-vazio");
        setAlignment(Pos.CENTER);
        setSpacing(12);

        FontIcon figura = new FontIcon(icone);
        figura.getStyleClass().add("estado-vazio-icone");

        Label texto = new Label(mensagem);
        texto.getStyleClass().add("estado-vazio-texto");
        texto.setWrapText(true);

        getChildren().addAll(figura, texto);

        if (textoAcao != null && acao != null) {
            Button botao = Botoes.primario(textoAcao, Feather.PLUS);
            botao.setOnAction(e -> acao.run());
            getChildren().add(botao);
        }
    }
}
