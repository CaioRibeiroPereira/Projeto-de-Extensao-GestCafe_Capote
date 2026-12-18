package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import br.com.gestcafe.core.comum.SaldoNoTempo;

/**
 * Calcula saldos de café a partir das movimentações: o que entrou menos o que saiu,
 * por item e armazém. A conta em si fica no {@link SaldoNoTempo}.
 */
public final class SaldosEstoque {

    private final List<MovimentacaoResumo> movimentacoes;

    public SaldosEstoque(List<MovimentacaoResumo> movimentacoes) {
        this.movimentacoes = List.copyOf(movimentacoes);
    }

    /** Sacas guardadas no armazém, somando todos os itens. */
    public BigDecimal doArmazem(UUID armazem) {
        return saldo(armazem, m -> true).atual();
    }

    /** Sacas do item num armazém específico. */
    public BigDecimal de(UUID item, UUID armazem) {
        return saldo(armazem, m -> m.itemId().equals(item)).atual();
    }

    /** Menor saldo do item no armazém no fim de cada dia, de {@code data} em diante. */
    public BigDecimal menorDesde(UUID item, UUID armazem, LocalDate data) {
        return saldo(armazem, m -> m.itemId().equals(item)).menorDesde(data);
    }

    /** Maior ocupação do armazém no fim de cada dia, de {@code data} em diante. */
    public BigDecimal maiorOcupacaoDesde(UUID armazem, LocalDate data) {
        return saldo(armazem, m -> true).maiorDesde(data);
    }

    private SaldoNoTempo saldo(UUID armazem, Predicate<MovimentacaoResumo> filtro) {
        return new SaldoNoTempo(movimentacoes.stream().filter(filtro)
                .map(m -> new SaldoNoTempo.Lancamento(m.data(), efeito(m, armazem))).toList());
    }

    /** Quanto a movimentação soma (ou tira) do armazém. */
    private static BigDecimal efeito(MovimentacaoResumo m, UUID armazem) {
        if (armazem.equals(m.destinoId())) {
            return m.sacas();
        }
        return armazem.equals(m.origemId()) ? m.sacas().negate() : BigDecimal.ZERO;
    }
}
