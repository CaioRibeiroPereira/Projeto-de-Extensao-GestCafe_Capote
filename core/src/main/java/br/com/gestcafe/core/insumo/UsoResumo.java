package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Um uso pronto para a tela.
 *
 * @param terrenoNome nulo = uso geral da fazenda
 * @param custo       preço por unidade no momento do uso; nulo se o insumo não tinha preço
 */
public record UsoResumo(UUID id, UUID insumoId, String insumoNome, UnidadeInsumo unidade, String terrenoNome,
        LocalDate data, BigDecimal quantidade, BigDecimal custo, String observacao) {

    static UsoResumo de(UsoInsumo u) {
        return new UsoResumo(u.getId(), u.getInsumo().getId(), u.getInsumo().getNome(), u.getInsumo().getUnidade(),
                u.getTerreno() == null ? null : u.getTerreno().getNome(), u.getData(), u.getQuantidade(),
                u.getCusto(), u.getObservacao());
    }

    /** Quanto custou o que foi usado; nulo sem preço. */
    public BigDecimal valor() {
        return CompraResumo.total(quantidade, custo);
    }
}
