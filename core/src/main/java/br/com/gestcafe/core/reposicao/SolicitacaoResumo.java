package br.com.gestcafe.core.reposicao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Um pedido pronto para a tela.
 *
 * @param unidade a palavra que acompanha a quantidade ("sacas", "kg")
 */
public record SolicitacaoResumo(UUID id, AlvoReposicao alvo, UUID alvoId, String nome, BigDecimal quantidade,
        String unidade, String observacao, LocalDate pedidaEm) {

    static SolicitacaoResumo de(SolicitacaoReposicao s) {
        boolean cafe = s.getCafe() != null;
        BigDecimal quantidade = s.getQuantidade();
        String unidade = !cafe ? s.getInsumo().getUnidade().para(quantidade)
                : quantidade.compareTo(BigDecimal.ONE) == 0 ? "saca" : "sacas";
        return new SolicitacaoResumo(s.getId(), cafe ? AlvoReposicao.CAFE : AlvoReposicao.INSUMO,
                cafe ? s.getCafe().getId() : s.getInsumo().getId(),
                cafe ? s.getCafe().getNome() : s.getInsumo().getNome(), quantidade, unidade, s.getObservacao(),
                s.getPedidaEm());
    }
}
