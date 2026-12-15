package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Uma movimentação pronta para a tela e para os cálculos de saldo.
 * Origem nula na entrada; destino nulo na saída.
 */
public record MovimentacaoResumo(UUID id, TipoMovimentacao tipo, UUID itemId, String itemNome, UUID origemId,
        String origemNome, UUID destinoId, String destinoNome, BigDecimal sacas, LocalDate data,
        String observacao) {

    static MovimentacaoResumo de(MovimentacaoEstoque m) {
        Armazem origem = m.getOrigem();
        Armazem destino = m.getDestino();
        return new MovimentacaoResumo(m.getId(), m.getTipo(), m.getItem().getId(), m.getItem().getNome(),
                origem == null ? null : origem.getId(), origem == null ? null : origem.getNome(),
                destino == null ? null : destino.getId(), destino == null ? null : destino.getNome(),
                m.getSacas(), m.getData(), m.getObservacao());
    }

    /** "Tulha → Armazém Sede", ou só o armazém que existir. */
    public String caminho() {
        if (origemNome == null) {
            return destinoNome;
        }
        return destinoNome == null ? origemNome : origemNome + " → " + destinoNome;
    }
}
