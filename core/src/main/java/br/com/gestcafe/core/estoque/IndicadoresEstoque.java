package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * KPIs da tela Estoque (e do "Estoque Atual" do Dashboard).
 *
 * @param totalSacas        café guardado em todos os armazéns
 * @param itensEmAlerta     itens com nível baixo ou crítico
 * @param itensCriticos     quantos deles estão no nível crítico
 * @param totalItens        itens cadastrados
 * @param capacidade        soma da capacidade dos armazéns
 * @param ocupacaoPct       % da capacidade em uso (vazio sem armazém cadastrado)
 * @param entradasMes       entradas no mês atual
 * @param saidasMes         saídas no mês atual
 * @param transferenciasMes transferências no mês atual
 */
public record IndicadoresEstoque(BigDecimal totalSacas, int itensEmAlerta, int itensCriticos, int totalItens,
        BigDecimal capacidade, Optional<BigDecimal> ocupacaoPct, int entradasMes, int saidasMes,
        int transferenciasMes) {

    public static IndicadoresEstoque calcular(List<ItemEstoqueResumo> itens, List<ArmazemResumo> armazens,
            List<MovimentacaoResumo> movimentacoes, LocalDate hoje) {
        BigDecimal total = armazens.stream().map(ArmazemResumo::ocupado).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal capacidade = armazens.stream().map(ArmazemResumo::capacidade)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Optional<BigDecimal> ocupacao = capacidade.signum() == 0 ? Optional.empty()
                : Optional.of(total.multiply(BigDecimal.valueOf(100)).divide(capacidade, 1, RoundingMode.HALF_UP));
        YearMonth mes = YearMonth.from(hoje);
        List<MovimentacaoResumo> doMes = movimentacoes.stream()
                .filter(m -> YearMonth.from(m.data()).equals(mes)).toList();
        return new IndicadoresEstoque(total,
                (int) itens.stream().filter(ItemEstoqueResumo::emAlerta).count(),
                (int) itens.stream().filter(ItemEstoqueResumo::critico).count(),
                itens.size(), capacidade, ocupacao, contar(doMes, TipoMovimentacao.ENTRADA),
                contar(doMes, TipoMovimentacao.SAIDA), contar(doMes, TipoMovimentacao.TRANSFERENCIA));
    }

    public int movimentacoesMes() {
        return entradasMes + saidasMes + transferenciasMes;
    }

    private static int contar(List<MovimentacaoResumo> lista, TipoMovimentacao tipo) {
        return (int) lista.stream().filter(m -> m.tipo() == tipo).count();
    }
}
