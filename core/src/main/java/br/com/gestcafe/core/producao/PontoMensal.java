package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Optional;

/**
 * Um mês num gráfico de produção.
 *
 * @param mes        o mês
 * @param sacas      sacas registradas no mês (zero se não houve colheita)
 * @param qualidade  nota SCA média ponderada do mês (vazio se nenhum lote teve nota)
 */
public record PontoMensal(YearMonth mes, BigDecimal sacas, Optional<BigDecimal> qualidade) {
}
