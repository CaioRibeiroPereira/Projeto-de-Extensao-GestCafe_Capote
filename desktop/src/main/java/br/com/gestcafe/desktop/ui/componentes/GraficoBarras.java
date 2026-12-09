package br.com.gestcafe.desktop.ui.componentes;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Gráfico de barras com o visual do tema (barras arredondadas no topo, grade tracejada).
 * A cor de cada série vem da classe CSS em charts.css (ex.: {@code grafico-producao-mensal}).
 *
 * <pre>
 * GraficoBarras grafico = new GraficoBarras("grafico-producao-mensal", Fmt::sacas);
 * grafico.mostrar(List.of("Out", "Nov"), List.of(new GraficoBarras.Serie("Sacas", List.of(200, 95))));
 * </pre>
 */
public class GraficoBarras extends BarChart<String, Number> {

    /** Uma série: nome (aparece na legenda) e um valor por categoria. */
    public record Serie(String nome, List<? extends Number> valores) {
    }

    private final Function<Number, String> formato;

    /** @param formato texto do valor no tooltip (ex.: {@code Fmt::sacas}) */
    public GraficoBarras(String classeCss, Function<Number, String> formato) {
        super(new CategoryAxis(), new NumberAxis());
        this.formato = Objects.requireNonNull(formato);
        getStyleClass().add(classeCss);
        setAnimated(false);
        setCategoryGap(24);
        setBarGap(4);
        setVerticalGridLinesVisible(false);
        NumberAxis eixo = (NumberAxis) getYAxis();
        eixo.setForceZeroInRange(true);
        eixo.setMinorTickVisible(false);
        Graficos.formatarEixo(eixo);
    }

    /** Troca os dados. Cada série precisa ter um valor por categoria. */
    public void mostrar(List<String> categorias, List<Serie> series) {
        getData().clear();
        for (Serie serie : series) {
            if (serie.valores().size() != categorias.size()) {
                throw new IllegalArgumentException("A série " + serie.nome() + " tem " + serie.valores().size()
                        + " valores para " + categorias.size() + " categorias");
            }
            XYChart.Series<String, Number> dados = new XYChart.Series<>();
            dados.setName(serie.nome());
            for (int i = 0; i < categorias.size(); i++) {
                Number valor = serie.valores().get(i);
                dados.getData().add(new XYChart.Data<>(categorias.get(i), valor == null ? 0 : valor));
            }
            getData().add(dados);
        }
        // Legenda só faz sentido com mais de uma série.
        setLegendVisible(series.size() > 1);
        getData().forEach(s -> Graficos.tooltips(s, series.size() > 1, formato));
    }
}
