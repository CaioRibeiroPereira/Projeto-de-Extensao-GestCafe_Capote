package br.com.gestcafe.desktop.ui.componentes;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Pontos de quebra da {@link GradeResponsiva}: quantas colunas usar para cada largura.
 *
 * <p>Equivale aos breakpoints do Tailwind ({@code grid-cols-1 md:grid-cols-2 lg:grid-cols-4}),
 * mas medidos na largura da PRÓPRIA grade, não da janela inteira.</p>
 */
public final class Responsivo {

    /** KPIs: 1 coluna (estreito) → 2 → 4. */
    public static final Responsivo KPIS = new Responsivo(Map.of(0.0, 1, 520.0, 2, 960.0, 4));
    /** Cards de conteúdo: 1 → 2 → 3. */
    public static final Responsivo CARDS = new Responsivo(Map.of(0.0, 1, 600.0, 2, 1000.0, 3));
    /** Gráficos e painéis lado a lado: 1 → 2. */
    public static final Responsivo DUAS_COLUNAS = new Responsivo(Map.of(0.0, 1, 720.0, 2));

    private final NavigableMap<Double, Integer> colunasPorLargura;

    /** @param colunasPorLargura largura mínima → número de colunas (precisa ter a chave 0) */
    public Responsivo(Map<Double, Integer> colunasPorLargura) {
        if (!colunasPorLargura.containsKey(0.0)) {
            throw new IllegalArgumentException("Defina quantas colunas usar a partir da largura 0");
        }
        this.colunasPorLargura = new TreeMap<>(colunasPorLargura);
    }

    /** Número de colunas para a largura disponível (nunca menos que 1). */
    public int colunasPara(double largura) {
        Map.Entry<Double, Integer> faixa = colunasPorLargura.floorEntry(Math.max(0, largura));
        return Math.max(1, faixa.getValue());
    }
}
