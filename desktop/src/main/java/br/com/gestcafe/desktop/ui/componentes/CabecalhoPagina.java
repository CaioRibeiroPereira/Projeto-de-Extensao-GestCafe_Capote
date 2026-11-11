package br.com.gestcafe.desktop.ui.componentes;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Cabeçalho padrão de toda tela: título e subtítulo à esquerda, ações à direita
 * (normalmente o botão vinho com ícone Plus).
 *
 * <pre>
 * new CabecalhoPagina("Terrenos", "Gerencie as áreas da fazenda",
 *         Botoes.primario("Adicionar Terreno", Feather.PLUS));
 * </pre>
 */
public class CabecalhoPagina extends HBox {

    private final Label titulo = new Label();
    private final Label subtitulo = new Label();
    private final HBox acoes = new HBox(8);

    public CabecalhoPagina(String titulo, String subtitulo, Node... acoes) {
        getStyleClass().add("cabecalho-pagina");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(16);

        this.titulo.getStyleClass().add("page-title");
        this.subtitulo.getStyleClass().add("page-subtitle");
        this.subtitulo.setWrapText(true);
        this.acoes.setAlignment(Pos.CENTER_RIGHT);

        VBox textos = new VBox(4, this.titulo, this.subtitulo);
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        getChildren().addAll(textos, espaco, this.acoes);

        setTitulo(titulo);
        setSubtitulo(subtitulo);
        this.acoes.getChildren().addAll(acoes);
    }

    public void setTitulo(String texto) {
        titulo.setText(texto);
    }

    /** Subtítulo some quando vazio (não deixa espaço em branco). */
    public void setSubtitulo(String texto) {
        boolean temTexto = texto != null && !texto.isBlank();
        subtitulo.setText(temTexto ? texto : "");
        subtitulo.setVisible(temTexto);
        subtitulo.setManaged(temTexto);
    }

    public HBox getAcoes() {
        return acoes;
    }
}
