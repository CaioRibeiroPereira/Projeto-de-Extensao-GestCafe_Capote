package br.com.gestcafe.core.safra;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * KPIs da tela Safras, CALCULADOS a partir das safras cadastradas.
 *
 * <p>Qualidade SCA e % colhido dependem dos registros de produção (próxima etapa),
 * por isso ainda não estão aqui: a tela mostra "—" em vez de inventar número.</p>
 *
 * @param atual            a safra em andamento; se nenhuma estiver, a mais recente que já começou
 * @param anterior         a safra do ano anterior ao da atual (se existir)
 * @param variacaoMetaPct  quanto a meta da atual mudou em relação à anterior, em % (vazio sem anterior)
 */
public record IndicadoresSafras(
        Optional<SafraResumo> atual,
        Optional<SafraResumo> anterior,
        Optional<BigDecimal> variacaoMetaPct) {

    /** {@code safras} com o status já calculado para hoje (como o Service entrega). */
    public static IndicadoresSafras calcular(List<SafraResumo> safras) {
        Optional<SafraResumo> atual = safras.stream()
                .filter(s -> s.status() == StatusSafra.EM_ANDAMENTO)
                .max(Comparator.comparingInt(SafraResumo::ano));
        if (atual.isEmpty()) {
            atual = safras.stream()
                    .filter(s -> s.status() != StatusSafra.PLANEJADA)
                    .max(Comparator.comparingInt(SafraResumo::ano));
        }
        Optional<SafraResumo> anterior = atual.flatMap(a -> safras.stream()
                .filter(s -> s.ano() == a.ano() - 1)
                .findFirst());
        Optional<BigDecimal> variacao = atual.flatMap(a -> anterior.map(b -> variacao(b.metaSacas(), a.metaSacas())));
        return new IndicadoresSafras(atual, anterior, variacao);
    }

    /** {@code (depois - antes) / antes * 100}, com 1 casa decimal. */
    static BigDecimal variacao(int antes, int depois) {
        return BigDecimal.valueOf(depois - antes)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(antes), 1, RoundingMode.HALF_UP);
    }
}
