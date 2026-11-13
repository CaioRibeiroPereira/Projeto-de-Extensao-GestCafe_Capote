package br.com.gestcafe.desktop.ui.componentes;

import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.Pane;

/**
 * Grade que muda o número de colunas conforme a largura disponível.
 * Todas as células de uma mesma linha ficam com a mesma altura (cards alinhados).
 *
 * <pre>
 * GradeResponsiva kpis = new GradeResponsiva(Responsivo.KPIS, card1, card2, card3, card4);
 * </pre>
 */
public class GradeResponsiva extends Pane {

    /** Espaço entre células (16px, padrão do guia). */
    public static final double ESPACO = 16;

    private final Responsivo regra;

    public GradeResponsiva(Responsivo regra, Node... filhos) {
        this.regra = regra;
        getStyleClass().add("grade-responsiva");
        getChildren().addAll(filhos);
    }

    /** A altura depende da largura (como texto que quebra linha). */
    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computeMinWidth(double altura) {
        Insets p = getInsets();
        return p.getLeft() + p.getRight();
    }

    @Override
    protected double computePrefWidth(double altura) {
        Insets p = getInsets();
        double maior = visiveis().stream().mapToDouble(n -> n.prefWidth(-1)).max().orElse(0);
        return p.getLeft() + p.getRight() + maior;
    }

    @Override
    protected double computePrefHeight(double largura) {
        Insets p = getInsets();
        double util = largura < 0 ? computePrefWidth(-1) : largura;
        util -= p.getLeft() + p.getRight();
        return p.getTop() + p.getBottom() + alturaTotal(util);
    }

    @Override
    protected double computeMinHeight(double largura) {
        return computePrefHeight(largura);
    }

    @Override
    protected void layoutChildren() {
        Insets p = getInsets();
        double util = getWidth() - p.getLeft() - p.getRight();
        List<Node> nos = visiveis();
        int colunas = regra.colunasPara(util);
        double larguraCelula = larguraCelula(util, colunas);

        double y = p.getTop();
        for (int inicio = 0; inicio < nos.size(); inicio += colunas) {
            List<Node> linha = nos.subList(inicio, Math.min(inicio + colunas, nos.size()));
            double alturaLinha = alturaDaLinha(linha, larguraCelula);
            double x = p.getLeft();
            for (Node no : linha) {
                no.resizeRelocate(snapPositionX(x), snapPositionY(y),
                        snapSizeX(larguraCelula), snapSizeY(alturaLinha));
                x += larguraCelula + ESPACO;
            }
            y += alturaLinha + ESPACO;
        }
    }

    private double alturaTotal(double util) {
        List<Node> nos = visiveis();
        if (nos.isEmpty()) {
            return 0;
        }
        int colunas = regra.colunasPara(util);
        double larguraCelula = larguraCelula(util, colunas);
        double total = 0;
        int linhas = 0;
        for (int inicio = 0; inicio < nos.size(); inicio += colunas) {
            List<Node> linha = nos.subList(inicio, Math.min(inicio + colunas, nos.size()));
            total += alturaDaLinha(linha, larguraCelula);
            linhas++;
        }
        return total + ESPACO * (linhas - 1);
    }

    private static double larguraCelula(double util, int colunas) {
        return Math.max(0, (util - ESPACO * (colunas - 1)) / colunas);
    }

    private static double alturaDaLinha(List<Node> linha, double larguraCelula) {
        return linha.stream().mapToDouble(n -> n.prefHeight(larguraCelula)).max().orElse(0);
    }

    private List<Node> visiveis() {
        return getManagedChildren();
    }
}
