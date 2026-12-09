package br.com.gestcafe.desktop.ui.componentes;

import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

import javafx.scene.Node;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;
import javafx.util.StringConverter;

/** Apoio comum aos gráficos ({@link GraficoBarras}, {@link GraficoLinha}). */
public final class Graficos {

    private Graficos() {
    }

    /** Limites de um eixo numérico. */
    public record Faixa(double minimo, double maximo) {
    }

    /**
     * Faixa fixa do eixo (ex.: qualidade 78–96), ALARGADA se algum valor cair fora dela,
     * para nenhum ponto sumir do gráfico. Folga de 1 unidade além do valor extremo.
     */
    public static Faixa faixa(double minimo, double maximo, List<? extends Number> valores) {
        double menor = minimo;
        double maior = maximo;
        for (Number valor : valores) {
            if (valor == null) {
                continue;
            }
            double v = valor.doubleValue();
            if (v < menor) {
                menor = Math.floor(v) - 1;
            }
            if (v > maior) {
                maior = Math.ceil(v) + 1;
            }
        }
        return new Faixa(menor, maior);
    }

    /** Rótulo de mês no eixo: {@code "Out"} ou, se o gráfico atravessa anos, {@code "Out/26"}. */
    public static String mes(YearMonth mes, boolean comAno) {
        String nome = Fmt.mesAbreviado(mes.getMonth());
        return comAno ? nome + "/" + String.format("%02d", mes.getYear() % 100) : nome;
    }

    /** {@code true} se os meses não são todos do mesmo ano. */
    public static boolean variosAnos(List<YearMonth> meses) {
        return meses.stream().map(YearMonth::getYear).distinct().count() > 1;
    }

    /** Números do eixo no formato pt-BR (1.200 em vez de 1200). */
    static void formatarEixo(NumberAxis eixo) {
        eixo.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number valor) {
                return Fmt.numero(valor);
            }

            @Override
            public Number fromString(String texto) {
                return null;
            }
        });
    }

    /** Põe um tooltip em cada ponto/barra assim que o nó dele for criado. */
    static void tooltips(XYChart.Series<String, Number> serie, boolean comNomeDaSerie,
            Function<Number, String> formato) {
        for (XYChart.Data<String, Number> dado : serie.getData()) {
            String texto = dado.getXValue() + (comNomeDaSerie ? " · " + serie.getName() : "") + ": "
                    + formato.apply(dado.getYValue());
            dado.nodeProperty().addListener((obs, antigo, no) -> instalar(no, texto));
            instalar(dado.getNode(), texto);
        }
    }

    private static void instalar(Node no, String texto) {
        if (no == null) {
            return;
        }
        Tooltip dica = new Tooltip(texto);
        dica.getStyleClass().add("tooltip-grafico");
        dica.setShowDelay(Duration.millis(100));
        Tooltip.install(no, dica);
    }
}
