package br.com.gestcafe.desktop.ui.componentes;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Campo de texto (ou senha) com um ícone à esquerda, dentro do campo.
 * O ícone fica vinho quando o campo recebe o foco.
 *
 * <pre>
 * CampoComIcone email = CampoComIcone.texto(Feather.MAIL, "seu@email.com");
 * CampoComIcone senha = CampoComIcone.senha(Feather.LOCK, "Sua senha");
 * </pre>
 */
public class CampoComIcone extends StackPane {

    private final TextField campo;

    private CampoComIcone(Ikon icone, TextField campo, String textoVazio) {
        this.campo = campo;
        getStyleClass().add("campo-com-icone");
        campo.getStyleClass().add("campo");
        campo.setPromptText(textoVazio);
        campo.setMaxWidth(Double.MAX_VALUE);

        FontIcon figura = new FontIcon(icone);
        figura.getStyleClass().add("campo-icone");
        figura.setMouseTransparent(true); // clicar no ícone foca o campo
        StackPane.setAlignment(figura, Pos.CENTER_LEFT);
        StackPane.setMargin(figura, new Insets(0, 0, 0, 12));

        getChildren().addAll(campo, figura);
        setMaxWidth(Double.MAX_VALUE);
    }

    public static CampoComIcone texto(Ikon icone, String textoVazio) {
        return new CampoComIcone(icone, new TextField(), textoVazio);
    }

    public static CampoComIcone senha(Ikon icone, String textoVazio) {
        return new CampoComIcone(icone, new PasswordField(), textoVazio);
    }

    /** O campo de texto de verdade (para ler o valor, validar, dar foco). */
    public TextField getCampo() {
        return campo;
    }

    public String getText() {
        return campo.getText();
    }
}
