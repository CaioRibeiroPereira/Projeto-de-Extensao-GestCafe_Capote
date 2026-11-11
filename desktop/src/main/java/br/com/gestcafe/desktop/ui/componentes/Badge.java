package br.com.gestcafe.desktop.ui.componentes;

import javafx.scene.control.Label;

import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Selo em pílula (12px) com a cor do {@link Status}.
 *
 * <pre>
 * new Badge(Status.EM_PRODUCAO)          // "Em Produção", verde
 * Badge.categoria("Fertilizante")        // texto livre, cinza
 * </pre>
 */
public class Badge extends Label {

    private Status status;

    public Badge(Status status) {
        getStyleClass().add("badge");
        setStatus(status);
    }

    /** Selo cinza com texto livre (categoria de insumo, de transação etc.). */
    public static Badge categoria(String texto) {
        Badge badge = new Badge(Status.CATEGORIA);
        badge.setText(texto);
        return badge;
    }

    public Status getStatus() {
        return status;
    }

    /** Troca o status: atualiza texto, cor e ícone. */
    public void setStatus(Status novo) {
        if (status != null) {
            getStyleClass().remove(status.classeCss());
        }
        status = novo;
        getStyleClass().add(novo.classeCss());
        setText(novo.rotulo());
        setGraphic(novo.icone() == null ? null : new FontIcon(novo.icone()));
    }
}
