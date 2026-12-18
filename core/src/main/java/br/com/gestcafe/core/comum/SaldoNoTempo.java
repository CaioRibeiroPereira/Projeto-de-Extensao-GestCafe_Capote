package br.com.gestcafe.core.comum;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * Saldo formado por lançamentos com data (entrada positiva, saída negativa).
 *
 * <p>As consultas "desde" existem por causa das datas passadas. Se hoje há 100, mas na semana
 * passada havia 10, uma saída com data da semana passada só pode levar 10. Por isso olhamos o
 * saldo no fim de cada dia, daquela data em diante.</p>
 */
public final class SaldoNoTempo {

    /** Quanto entrou (positivo) ou saiu (negativo) numa data. */
    public record Lancamento(LocalDate data, BigDecimal valor) {
    }

    private final List<Lancamento> lancamentos;

    public SaldoNoTempo(List<Lancamento> lancamentos) {
        this.lancamentos = List.copyOf(lancamentos);
    }

    /** Saldo de agora: a soma de tudo. */
    public BigDecimal atual() {
        return lancamentos.stream().map(Lancamento::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Menor saldo no fim de cada dia, de {@code data} em diante. */
    public BigDecimal menorDesde(LocalDate data) {
        return saldosDesde(data).stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    /** Maior saldo no fim de cada dia, de {@code data} em diante. */
    public BigDecimal maiorDesde(LocalDate data) {
        return saldosDesde(data).stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    /** Saldo no fim de {@code data} e no fim de cada dia seguinte que teve lançamento. */
    private List<BigDecimal> saldosDesde(LocalDate data) {
        // TreeMap = mapa ordenado pela chave (aqui, do dia mais antigo para o mais novo).
        TreeMap<LocalDate, BigDecimal> porDia = new TreeMap<>();
        porDia.put(data, BigDecimal.ZERO);
        for (Lancamento l : lancamentos) {
            // Tudo o que veio antes da data entra junto no primeiro saldo.
            porDia.merge(l.data().isBefore(data) ? data : l.data(), l.valor(), BigDecimal::add);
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
