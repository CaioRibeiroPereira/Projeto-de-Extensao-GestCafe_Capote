package br.com.gestcafe.desktop.ui.componentes;

import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Grade de informações "rótulo em cima, valor embaixo", em 2 colunas iguais
 * (cards de terreno e modais de Detalhes).
 *
 * <pre>
 * InfoGrid info = new InfoGrid();
 * info.adicionar("Área", Fmt.hectares(t.areaHa()));
 * Label valor = info.adicionar("Produtividade", "32 sc/ha");
 * valor.getStyleClass().add("produtividade-alta");   // dá para estilizar o valor
 * </pre>
 */
public class InfoGrid extends GridPane {

    private static final int COLUNAS = 2;
    private int quantidade;

    public InfoGrid() {
        getStyleClass().add("info-grid");
        setHgap(12);
        setVgap(12);
        for (int i = 0; i < COLUNAS; i++) {
            ColumnConstraints coluna = new ColumnConstraints();
            coluna.setPercentWidth(100.0 / COLUNAS);
            coluna.setHgrow(Priority.ALWAYS);
            getColumnConstraints().add(coluna);
        }
    }

    /** Acrescenta uma célula; devolve o Label do valor. {@code null} ou vazio mostra "—". */
    public Label adicionar(String rotulo, String valor) {
        Label textoRotulo = new Label(rotulo);
        textoRotulo.getStyleClass().add("info-rotulo");
        Label textoValor = new Label(valor == null || valor.isBlank() ? Fmt.VAZIO : valor);
        textoValor.getStyleClass().add("info-valor");
        textoValor.setWrapText(true);

        VBox celula = new VBox(4, textoRotulo, textoValor);
        celula.getStyleClass().add("info-celula");
        celula.setMaxWidth(Double.MAX_VALUE);
        add(celula, quantidade % COLUNAS, quantidade / COLUNAS);
        quantidade++;
        return textoValor;
    }
}
