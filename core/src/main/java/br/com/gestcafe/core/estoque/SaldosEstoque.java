package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;

/**
 * Calcula saldos a partir das movimentações: o que entrou menos o que saiu.
 *
 * <p>As consultas "desde" existem por causa das datas passadas. Se o armazém tem 100 sacas hoje,
 * mas estava com 10 na semana passada, uma saída com data da semana passada só pode levar 10.
 * Por isso olhamos o saldo no fim de cada dia, daquela data em diante.</p>
 */
public final class SaldosEstoque {

    private final List<MovimentacaoResumo> movimentacoes;

    public SaldosEstoque(List<MovimentacaoResumo> movimentacoes) {
        this.movimentacoes = List.copyOf(movimentacoes);
    }

    /** Sacas guardadas no armazém, somando todos os itens. */
    public BigDecimal doArmazem(UUID armazem) {
        return somar(m -> efeito(m, armazem));
    }

    /** Sacas do item num armazém específico. */
    public BigDecimal de(UUID item, UUID armazem) {
        return somar(m -> m.itemId().equals(item) ? efeito(m, armazem) : BigDecimal.ZERO);
    }

    /** Menor saldo do item no armazém no fim de cada dia, de {@code data} em diante. */
    public BigDecimal menorDesde(UUID item, UUID armazem, LocalDate data) {
        return saldosDesde(data, m -> m.itemId().equals(item) ? efeito(m, armazem) : BigDecimal.ZERO)
                .stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    /** Maior ocupação do armazém no fim de cada dia, de {@code data} em diante. */
    public BigDecimal maiorOcupacaoDesde(UUID armazem, LocalDate data) {
        return saldosDesde(data, m -> efeito(m, armazem))
                .stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    /** Quanto a movimentação soma (ou tira) do armazém. */
    private static BigDecimal efeito(MovimentacaoResumo m, UUID armazem) {
        if (armazem.equals(m.destinoId())) {
            return m.sacas();
        }
        return armazem.equals(m.origemId()) ? m.sacas().negate() : BigDecimal.ZERO;
    }

    private BigDecimal somar(Function<MovimentacaoResumo, BigDecimal> efeito) {
        return movimentacoes.stream().map(efeito).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Saldo no fim de {@code data} e no fim de cada dia seguinte que teve movimentação. */
    private List<BigDecimal> saldosDesde(LocalDate data, Function<MovimentacaoResumo, BigDecimal> efeito) {
        // TreeMap = mapa ordenado pela chave (aqui, do dia mais antigo para o mais novo).
        TreeMap<LocalDate, BigDecimal> porDia = new TreeMap<>();
        porDia.put(data, BigDecimal.ZERO);
        for (MovimentacaoResumo m : movimentacoes) {
            // Tudo o que veio antes da data entra junto no primeiro saldo.
            LocalDate dia = m.data().isBefore(data) ? data : m.data();
            porDia.merge(dia, efeito.apply(m), BigDecimal::add);
        }
        List<BigDecimal> saldos = new ArrayList<>();
        BigDecimal acumulado = BigDecimal.ZERO;
        for (BigDecimal doDia : porDia.values()) {
            acumulado = acumulado.add(doDia);
            saldos.add(acumulado);
        }
        return saldos;
    }
}
