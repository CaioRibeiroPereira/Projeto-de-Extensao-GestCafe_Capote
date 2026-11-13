package br.com.gestcafe.desktop.ui.componentes;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Card de indicador (KPI) com faixa colorida de 4px à esquerda.
 *
 * <p>Começa mostrando "—" até a tela carregar o valor real (nunca número inventado).</p>
 * <pre>
 * KpiCard producao = new KpiCard("Produção Total", Feather.PACKAGE, KpiCard.Cor.VINHO);
 * producao.setValor(Fmt.sacas(total));
 * producao.setIndicador("+12% vs. ano anterior", KpiCard.Tendencia.POSITIVA);
 * </pre>
 */
public class KpiCard extends VBox {

    /** Cor da faixa. O nome da variante é a própria cor (sem "green" desenhando vinho). */
    public enum Cor {
        VINHO("kpi-vinho"),
        DOURADO("kpi-dourado"),
        AZUL("kpi-azul"),
        MARROM("kpi-marrom");

        private final String classeCss;

        Cor(String classeCss) {
            this.classeCss = classeCss;
        }

        public String classeCss() {
            return classeCss;
        }
    }

    /** Sentido do indicador abaixo do valor. */
    public enum Tendencia {
        POSITIVA("kpi-positivo", Feather.TRENDING_UP),
        NEGATIVA("kpi-negativo", Feather.TRENDING_DOWN),
        NEUTRA("kpi-neutro", Feather.MINUS);

        private final String classeCss;
        private final Ikon icone;

        Tendencia(String classeCss, Ikon icone) {
            this.classeCss = classeCss;
            this.icone = icone;
        }

        public String classeCss() {
            return classeCss;
        }

        public Ikon icone() {
            return icone;
        }
    }

    private final Label valor = new Label(Fmt.VAZIO);
    private final Label indicador = new Label();
    private Tendencia tendencia;

    public KpiCard(String titulo, Ikon icone, Cor cor) {
        getStyleClass().addAll("kpi-card", cor.classeCss());
        setSpacing(8);
        setMaxWidth(Double.MAX_VALUE);

        Label rotulo = new Label(titulo);
        rotulo.getStyleClass().add("kpi-titulo");
        rotulo.setWrapText(true);
        FontIcon figura = new FontIcon(icone);
        figura.getStyleClass().add("kpi-icone");
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        HBox topo = new HBox(8, rotulo, espaco, figura);
        topo.setAlignment(Pos.TOP_LEFT);

        valor.getStyleClass().add("kpi-valor");
        indicador.getStyleClass().add("kpi-indicador");
        indicador.setWrapText(true);
        indicador.setVisible(false);
        indicador.setManaged(false);

        getChildren().addAll(topo, valor, indicador);
    }

    /** Valor principal já formatado (use {@link Fmt}). {@code null} mostra "—". */
    public void setValor(String texto) {
        valor.setText(texto == null || texto.isBlank() ? Fmt.VAZIO : texto);
    }

    /** Linha de apoio abaixo do valor; {@code texto} nulo esconde a linha. */
    public void setIndicador(String texto, Tendencia novaTendencia) {
        if (tendencia != null) {
            indicador.getStyleClass().remove(tendencia.classeCss());
        }
        boolean visivel = texto != null && !texto.isBlank();
        indicador.setVisible(visivel);
        indicador.setManaged(visivel);
        if (!visivel) {
            tendencia = null;
            return;
        }
        tendencia = novaTendencia;
        indicador.setText(texto);
        indicador.getStyleClass().add(novaTendencia.classeCss());
        indicador.setGraphic(new FontIcon(novaTendencia.icone()));
    }
}
