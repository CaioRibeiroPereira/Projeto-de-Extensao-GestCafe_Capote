package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

import br.com.gestcafe.core.estoque.NivelEstoque;

/**
 * KPIs da tela Insumos.
 *
 * @param tipos          insumos cadastrados
 * @param categorias     quantas categorias diferentes
 * @param emAlerta       nível baixo ou crítico
 * @param criticos       quantos deles estão críticos
 * @param valorEmEstoque soma de saldo × preço
 * @param semPreco       insumos com saldo e sem preço (ficam fora do valor)
 * @param valorUsadoMes  custo do que foi usado no mês atual
 * @param usosMes        registros de uso no mês atual
 */
public record IndicadoresInsumos(int tipos, int categorias, int emAlerta, int criticos, BigDecimal valorEmEstoque,
        int semPreco, BigDecimal valorUsadoMes, int usosMes) {

    public static IndicadoresInsumos calcular(List<InsumoResumo> insumos, List<UsoResumo> usos, LocalDate hoje) {
        YearMonth mes = YearMonth.from(hoje);
        List<UsoResumo> doMes = usos.stream().filter(u -> YearMonth.from(u.data()).equals(mes)).toList();
        return new IndicadoresInsumos(insumos.size(),
                (int) insumos.stream().map(InsumoResumo::categoria).distinct().count(),
                (int) insumos.stream().filter(InsumoResumo::emAlerta).count(),
                (int) insumos.stream().filter(i -> i.emAlerta() && i.nivel() == NivelEstoque.CRITICO).count(),
                somar(insumos.stream().map(InsumoResumo::valorEmEstoque).toList()),
                (int) insumos.stream().filter(i -> i.saldo().signum() > 0 && i.preco() == null).count(),
                somar(doMes.stream().map(UsoResumo::valor).toList()), doMes.size());
    }

    private static BigDecimal somar(List<BigDecimal> valores) {
        return valores.stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
