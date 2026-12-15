package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * Um armazém com a ocupação calculada.
 *
 * @param ocupado sacas guardadas agora
 * @param itens   o que está guardado nele (só itens com saldo), do maior para o menor
 */
public record ArmazemResumo(UUID id, String nome, BigDecimal capacidade, BigDecimal ocupado, List<Guardado> itens) {

    /** A partir de quantos % o armazém conta como "quase cheio". */
    public static final int PERCENTUAL_QUASE_CHEIO = 90;

    /** Quanto de um café está guardado no armazém. */
    public record Guardado(UUID itemId, String itemNome, BigDecimal sacas) {
    }

    /** Ocupação em %, com uma casa. */
    public BigDecimal percentual() {
        return ocupado.multiply(BigDecimal.valueOf(100)).divide(capacidade, 1, RoundingMode.HALF_UP);
    }

    public BigDecimal livre() {
        return capacidade.subtract(ocupado).max(BigDecimal.ZERO);
    }

    public boolean quaseCheio() {
        return percentual().compareTo(BigDecimal.valueOf(PERCENTUAL_QUASE_CHEIO)) >= 0;
    }
}
