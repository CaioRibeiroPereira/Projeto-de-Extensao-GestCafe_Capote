package br.com.gestcafe.desktop.ui.componentes;

import javafx.scene.control.ProgressBar;

import br.com.gestcafe.core.estoque.NivelEstoque;

/**
 * Barra de progresso de 8px (trilho cinza, barra vinho).
 *
 * <pre>
 * new BarraProgresso(65)              // colheita 65%: sempre vinho
 * BarraProgresso.porNivel(15)         // estoque 15%: vermelha (regra do NivelEstoque)
 * </pre>
 */
public class BarraProgresso extends ProgressBar {

    static final String CLASSE_ATENCAO = "atencao";
    static final String CLASSE_PERIGO = "perigo";

    private boolean colorirPorNivel;

    /** Barra vinho; {@code percentual} de 0 a 100. */
    public BarraProgresso(double percentual) {
        getStyleClass().add("barra-progresso");
        setMaxWidth(Double.MAX_VALUE);
        setPercentual(percentual);
    }

    /** Barra que fica âmbar (≤ 40%) ou vermelha (≤ 20%), pela regra única do {@link NivelEstoque}. */
    public static BarraProgresso porNivel(double percentual) {
        BarraProgresso barra = new BarraProgresso(percentual);
        barra.colorirPorNivel = true;
        barra.setPercentual(percentual);
        return barra;
    }

    /** Barra com a cor do nível informado (insumo abaixo do mínimo é "baixo" mesmo com % alto). */
    public static BarraProgresso comNivel(double percentual, NivelEstoque nivel) {
        BarraProgresso barra = new BarraProgresso(percentual);
        String classe = classePara(nivel);
        if (classe != null) {
            barra.getStyleClass().add(classe);
        }
        return barra;
    }

    /** Ocupação de um armazém: aqui o aviso é o contrário, a barra fica âmbar quando está quase cheia. */
    public static BarraProgresso ocupacao(double percentual, boolean quaseCheio) {
        BarraProgresso barra = new BarraProgresso(percentual);
        if (quaseCheio) {
            barra.getStyleClass().add(CLASSE_ATENCAO);
        }
        return barra;
    }

    /** Atualiza o valor (0 a 100) e, se for o caso, a cor. */
    public void setPercentual(double percentual) {
        double limitado = Math.max(0, Math.min(100, percentual));
        setProgress(limitado / 100.0);
        getStyleClass().removeAll(CLASSE_ATENCAO, CLASSE_PERIGO);
        if (colorirPorNivel) {
            String classe = classePara(NivelEstoque.de(limitado));
            if (classe != null) {
                getStyleClass().add(classe);
            }
        }
    }

    /** Classe CSS da barra para cada nível ({@code null} = cor padrão vinho). */
    static String classePara(NivelEstoque nivel) {
        return switch (nivel) {
            case CRITICO -> CLASSE_PERIGO;
            case BAIXO -> CLASSE_ATENCAO;
            case NORMAL -> null;
        };
    }
}
