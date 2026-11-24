package br.com.gestcafe.desktop.ui.acesso;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.Toast;

/**
 * Mostra o código de recuperação de senha em destaque, com o aviso para anotar
 * e um botão de copiar.
 */
class CaixaCodigoRecuperacao extends VBox {

    CaixaCodigoRecuperacao(String codigo) {
        getStyleClass().add("caixa-codigo");
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);

        FontIcon chave = new FontIcon(Feather.KEY);
        chave.getStyleClass().add("caixa-codigo-icone");
        Label titulo = new Label("Seu código de recuperação de senha");
        titulo.getStyleClass().add("caixa-codigo-titulo");
        HBox cabecalho = new HBox(8, chave, titulo);
        cabecalho.setAlignment(Pos.CENTER_LEFT);

        Label valor = new Label(codigo);
        valor.getStyleClass().add("caixa-codigo-valor");
        Button copiar = Botoes.icone(Feather.COPY, Botoes.Variante.CONTORNO, "Copiar código");
        copiar.setOnAction(e -> {
            ClipboardContent conteudo = new ClipboardContent();
            conteudo.putString(codigo);
            Clipboard.getSystemClipboard().setContent(conteudo);
            Toast.sucesso("Código copiado.");
        });
        HBox linhaCodigo = new HBox(12, valor, copiar);
        linhaCodigo.setAlignment(Pos.CENTER_LEFT);

        Label aviso = new Label("Anote este código e guarde em um lugar seguro. Se você esquecer a senha, "
                + "ele permite criar uma senha nova sem precisar de outra pessoa.");
        aviso.getStyleClass().add("caixa-codigo-aviso");
        aviso.setWrapText(true);

        getChildren().addAll(cabecalho, linhaCodigo, aviso);
    }
}
