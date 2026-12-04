package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/**
 * Soma de um grupo de registros (de uma colheita, de uma safra ou de um terreno).
 *
 * @param sacas           total de sacas
 * @param qualidadeMedia  nota SCA média PONDERADA pelas sacas (lote maior pesa mais);
 *                        vazio se nenhum registro tiver nota
 * @param ultimaData      data do registro mais recente (vazio sem registros)
 */
public record ProducaoAcumulada(BigDecimal sacas, Optional<BigDecimal> qualidadeMedia, Optional<LocalDate> ultimaData) {

    public static final ProducaoAcumulada VAZIA = new ProducaoAcumulada(BigDecimal.ZERO, Optional.empty(),
            Optional.empty());

    public static ProducaoAcumulada de(Collection<RegistroResumo> registros) {
        BigDecimal total = registros.stream().map(RegistroResumo::sacas).reduce(BigDecimal.ZERO, BigDecimal::add);
        Optional<LocalDate> ultima = registros.stream().map(RegistroResumo::data).max(Comparator.naturalOrder());
        return new ProducaoAcumulada(total, qualidadeMedia(registros), ultima);
    }

    /** {@code soma(nota × sacas) / soma(sacas)}, só dos registros com nota; 1 casa decimal. */
    static Optional<BigDecimal> qualidadeMedia(Collection<RegistroResumo> registros) {
        BigDecimal pesos = BigDecimal.ZERO;
        BigDecimal soma = BigDecimal.ZERO;
        for (RegistroResumo r : registros) {
            if (r.qualidadeSca() != null) {
                pesos = pesos.add(r.sacas());
                soma = soma.add(r.qualidadeSca().multiply(r.sacas()));
            }
        }
        if (pesos.signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(soma.divide(pesos, 1, RoundingMode.HALF_UP));
    }

    /** Quanto as sacas representam da meta, em % com 1 casa (pode passar de 100). */
    public BigDecimal percentualDe(int metaSacas) {
        return sacas.multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(metaSacas), 1, RoundingMode.HALF_UP);
    }
}
