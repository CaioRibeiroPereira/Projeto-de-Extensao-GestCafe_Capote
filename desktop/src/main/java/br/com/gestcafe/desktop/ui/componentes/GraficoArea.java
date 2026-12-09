package br.com.gestcafe.desktop.ui.componentes;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Gráfico de área de uma série: linha de 2px com degradê vinho 20% → 0% embaixo (charts.css).
 * Os pontos ficam invisíveis e aparecem ao passar o mouse, com o valor no tooltip.
 */
public class GraficoArea extends AreaChart<String, Number> {

    private final Function<Number, String> formato;

    public GraficoArea(String classeCss, Function<Number, String> formato) {
        super(new CategoryAxis(), new NumberAxis());
        this.formato = Objects.requireNonNull(formato);
        getStyleClass().add(classeCss);
        setAnimated(false);
        setLegendVisible(false);
        setVerticalGridLinesVisible(false);
        setCreateSymbols(true);
        NumberAxis eixo = (NumberAxis) getYAxis();
        eixo.setForceZeroInRange(true);
        eixo.setMinorTickVisible(false);
        Graficos.formatarEixo(eixo);
    }

    /** Troca os dados; um valor por categoria ({@code null} conta como zero). */
    public void mostrar(List<String> categorias, String nomeSerie, List<? extends Number> valores) {
        if (valores.size() != categorias.size()) {
            throw new IllegalArgumentException(valores.size() + " valores para " + categorias.size() + " categorias");
        }
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName(nomeSerie);
        for (int i = 0; i < categorias.size(); i++) {
            Number valor = valores.get(i);
            serie.getData().add(new XYChart.Data<>(categorias.get(i), valor == null ? 0 : valor));
        }
        getData().setAll(List.of(serie));
        Graficos.tooltips(serie, false, formato);
    }
}
