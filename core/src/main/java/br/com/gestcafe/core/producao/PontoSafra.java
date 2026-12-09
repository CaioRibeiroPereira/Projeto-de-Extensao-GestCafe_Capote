package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Uma safra nos gráficos de comparação.
 *
 * @param ano        ano da safra
 * @param metaSacas  meta cadastrada
 * @param colhido    sacas registradas na safra
 * @param qualidade  nota SCA média ponderada da safra (vazio sem notas)
 */
public record PontoSafra(int ano, int metaSacas, BigDecimal colhido, Optional<BigDecimal> qualidade) {
}
