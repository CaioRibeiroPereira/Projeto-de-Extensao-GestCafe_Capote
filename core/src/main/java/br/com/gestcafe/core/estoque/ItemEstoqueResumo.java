package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Um café do estoque com o saldo calculado.
 *
 * @param saldo        sacas somando todos os armazéns
 * @param movimentado  já teve alguma movimentação (item recém-cadastrado não gera alerta)
 * @param locais       em quais armazéns está (só onde há saldo)
 */
public record ItemEstoqueResumo(UUID id, String nome, BigDecimal estoqueIdeal, BigDecimal saldo,
        boolean movimentado, List<Local> locais) {

    /** Quanto do café está em um armazém. */
    public record Local(UUID armazemId, String armazemNome, BigDecimal sacas) {
    }

    /** Saldo em relação ao estoque ideal, de 0 a 100. */
    public double percentual() {
        return NivelEstoque.percentual(saldo, estoqueIdeal);
    }

    public NivelEstoque nivel() {
        return NivelEstoque.de(saldo, estoqueIdeal);
    }

    /** Baixo ou crítico, e já movimentado alguma vez. */
    public boolean emAlerta() {
        return movimentado && nivel() != NivelEstoque.NORMAL;
    }

    public boolean critico() {
        return movimentado && nivel() == NivelEstoque.CRITICO;
    }
}
