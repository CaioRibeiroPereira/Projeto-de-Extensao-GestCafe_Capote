package br.com.gestcafe.desktop.ui.componentes;

import java.util.List;

import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Tabela simples só de leitura: cabeçalho em MAIÚSCULAS cinza e linhas com hover.
 * Cada coluna tem uma largura em % (como um {@code grid-template-columns} do CSS).
 *
 * <pre>
 * Tabela tabela = new Tabela(List.of(
 *         new Tabela.Coluna("Safra", 12), new Tabela.Coluna("Meta", 15, HPos.RIGHT)));
 * tabela.adicionarLinha(Tabela.destaque("2026"), Tabela.texto("1.200 sacas"));
 * </pre>
 */
public class Tabela extends VBox {

    /** Uma coluna: título, largura em % e alinhamento do conteúdo. */
    public record Coluna(String titulo, double larguraPct, HPos alinhamento) {
        public Coluna(String titulo, double larguraPct) {
            this(titulo, larguraPct, HPos.LEFT);
        }
    }

    private final List<Coluna> colunas;

    public Tabela(List<Coluna> colunas) {
        this.colunas = List.copyOf(colunas);
        getStyleClass().add("tabela");
        GridPane cabecalho = linhaVazia();
        cabecalho.getStyleClass().add("tabela-titulo-linha");
        for (int i = 0; i < this.colunas.size(); i++) {
            Label titulo = new Label(this.colunas.get(i).titulo().toUpperCase(Fmt.PT_BR));
            titulo.getStyleClass().add("tabela-cabecalho");
            colocar(cabecalho, titulo, i);
        }
        getChildren().add(cabecalho);
    }

    /** Acrescenta uma linha; precisa de uma célula por coluna. */
    public void adicionarLinha(Node... celulas) {
        if (celulas.length != colunas.size()) {
            throw new IllegalArgumentException("Esperava " + colunas.size() + " células, veio " + celulas.length);
        }
        GridPane linha = linhaVazia();
        linha.getStyleClass().add("tabela-linha");
        for (int i = 0; i < celulas.length; i++) {
            colocar(linha, celulas[i], i);
        }
        getChildren().add(linha);
    }

    /** Remove todas as linhas (o cabeçalho fica). */
    public void limpar() {
        getChildren().remove(1, getChildren().size());
    }

    /** Célula de texto comum. {@code null} mostra "—". */
    public static Label texto(String valor) {
        Label label = new Label(valor == null || valor.isBlank() ? Fmt.VAZIO : valor);
        label.getStyleClass().add("tabela-celula");
        return label;
    }

    /** Célula de texto em destaque (primeira coluna, por exemplo). */
    public static Label destaque(String valor) {
        Label label = texto(valor);
        label.getStyleClass().setAll("label", "tabela-celula-destaque");
        return label;
    }

    /** Vários nós lado a lado numa célula (ex.: botões de ação). */
    public static HBox grupo(Node... nos) {
        HBox caixa = new HBox(4, nos);
        caixa.setAlignment(Pos.CENTER_RIGHT);
        return caixa;
    }

    private GridPane linhaVazia() {
        GridPane grade = new GridPane();
        grade.setHgap(12);
        grade.setAlignment(Pos.CENTER_LEFT);
        for (Coluna coluna : colunas) {
            ColumnConstraints restricao = new ColumnConstraints();
            restricao.setPercentWidth(coluna.larguraPct());
            restricao.setHalignment(coluna.alinhamento());
            restricao.setHgrow(Priority.ALWAYS);
            grade.getColumnConstraints().add(restricao);
        }
        return grade;
    }

    private static void colocar(GridPane grade, Node no, int coluna) {
        GridPane.setFillWidth(no, false);
        grade.add(no, coluna, 0);
    }
}
