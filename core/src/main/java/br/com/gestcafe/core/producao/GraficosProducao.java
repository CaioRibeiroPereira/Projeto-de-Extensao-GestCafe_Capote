package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.gestcafe.core.safra.SafraResumo;

/**
 * Séries dos gráficos de Safras e Produção, CALCULADAS a partir dos registros.
 * Mês sem colheita aparece com zero (o eixo não "pula" meses); nada é inventado.
 */
public final class GraficosProducao {

    /** No máximo quantos meses o gráfico mensal de uma safra mostra. */
    public static final int MAXIMO_MESES_SAFRA = 12;
    /** Quantas safras o gráfico de comparação mostra (as mais recentes). */
    public static final int MAXIMO_SAFRAS = 5;

    private GraficosProducao() {
    }

    /** Os {@code meses} meses que terminam em {@code ate} (inclusive), do mais antigo ao mais novo. */
    public static List<PontoMensal> ultimosMeses(Collection<RegistroResumo> registros, YearMonth ate, int meses) {
        return mensal(registros, ate.minusMonths(meses - 1L), ate);
    }

    /**
     * Produção mês a mês de uma safra: do mês do início até o mês da previsão de término
     * (ou até hoje, se não houver previsão), limitado a {@link #MAXIMO_MESES_SAFRA}.
     */
    public static List<PontoMensal> daSafra(Collection<RegistroResumo> registros, SafraResumo safra, LocalDate hoje) {
        YearMonth inicio = YearMonth.from(safra.inicio());
        YearMonth fim = YearMonth.from(safra.previsaoTermino() != null ? safra.previsaoTermino() : hoje);
        if (fim.isBefore(inicio)) {
            fim = inicio;
        }
        if (fim.isAfter(inicio.plusMonths(MAXIMO_MESES_SAFRA - 1L))) {
            fim = inicio.plusMonths(MAXIMO_MESES_SAFRA - 1L);
        }
        List<RegistroResumo> daSafra = registros.stream().filter(r -> r.safraId().equals(safra.id())).toList();
        return mensal(daSafra, inicio, fim);
    }

    /**
     * Meta, colhido e qualidade das {@link #MAXIMO_SAFRAS} safras mais recentes que já começaram,
     * da mais antiga para a mais nova (ordem de leitura do gráfico).
     */
    public static List<PontoSafra> comparacao(List<SafraResumo> safras, Map<UUID, ProducaoAcumulada> producao,
            LocalDate hoje) {
        return safras.stream()
                .filter(s -> !hoje.isBefore(s.inicio()))
                .sorted(Comparator.comparingInt(SafraResumo::ano).reversed())
                .limit(MAXIMO_SAFRAS)
                .sorted(Comparator.comparingInt(SafraResumo::ano))
                .map(s -> {
                    ProducaoAcumulada p = producao.getOrDefault(s.id(), ProducaoAcumulada.VAZIA);
                    return new PontoSafra(s.ano(), s.metaSacas(), p.sacas(), p.qualidadeMedia());
                })
                .toList();
    }

    private static List<PontoMensal> mensal(Collection<RegistroResumo> registros, YearMonth de, YearMonth ate) {
        List<PontoMensal> pontos = new ArrayList<>();
        for (YearMonth mes = de; !mes.isAfter(ate); mes = mes.plusMonths(1)) {
            YearMonth atual = mes;
            List<RegistroResumo> doMes = registros.stream().filter(r -> YearMonth.from(r.data()).equals(atual))
                    .toList();
            BigDecimal sacas = doMes.stream().map(RegistroResumo::sacas).reduce(BigDecimal.ZERO, BigDecimal::add);
            pontos.add(new PontoMensal(mes, sacas, ProducaoAcumulada.qualidadeMedia(doMes)));
        }
        return pontos;
    }
}
