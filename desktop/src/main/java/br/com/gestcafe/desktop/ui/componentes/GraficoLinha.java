package br.com.gestcafe.desktop.ui.componentes;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import javafx.collections.FXCollections;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Gráfico de linha de uma série, com eixo numérico de faixa fixa (ex.: qualidade SCA 78–96).
 * Valor {@code null} = sem ponto naquela categoria (o mês continua no eixo, a linha liga os vizinhos).
 *
 * <pre>
 * GraficoLinha qualidade = new GraficoLinha("grafico-qualidade", v -&gt; Fmt.numero(v, 1) + " pts", 85, 96, 2);
 * qualidade.mostrar(List.of("Out", "Nov", "Dez"), "Qualidade SCA", Arrays.asList(86.2, null, 87.0));
 * </pre>
 */
public class GraficoLinha extends LineChart<String, Number> {

    private final Function<Number, String> formato;
    private final double minimo;
    private final double maximo;

    public GraficoLinha(String classeCss, Function<Number, String> formato, double minimo, double maximo,
            double passo) {
        super(new CategoryAxis(), new NumberAxis(minimo, maximo, passo));
        this.formato = Objects.requireNonNull(formato);
        this.minimo = minimo;
        this.maximo = maximo;
        getStyleClass().add(classeCss);
        setAnimated(false);
        setLegendVisible(false);
        setVerticalGridLinesVisible(false);
        NumberAxis eixo = (NumberAxis) getYAxis();
        eixo.setAutoRanging(false);
        eixo.setMinorTickVisible(false);
        Graficos.formatarEixo(eixo);
    }

    /** Troca os dados; {@code valores} tem um item por categoria ({@code null} = sem ponto). */
    public void mostrar(List<String> categorias, String nomeSerie, List<? extends Number> valores) {
        if (valores.size() != categorias.size()) {
            throw new IllegalArgumentException(valores.size() + " valores para " + categorias.size() + " categorias");
        }
        // Todas as categorias no eixo, mesmo as sem ponto.
        ((CategoryAxis) getXAxis()).setCategories(FXCollections.observableArrayList(categorias));
        Graficos.Faixa faixa = Graficos.faixa(minimo, maximo, valores);
        NumberAxis eixo = (NumberAxis) getYAxis();
        eixo.setLowerBound(faixa.minimo());
        eixo.setUpperBound(faixa.maximo());

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName(nomeSerie);
        for (int i = 0; i < categorias.size(); i++) {
            if (valores.get(i) != null) {
                serie.getData().add(new XYChart.Data<>(categorias.get(i), valores.get(i)));
            }
        }
        getData().setAll(List.of(serie));
        Graficos.tooltips(serie, false, formato);
    }
}
