package br.com.gestcafe.core.reposicao;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.NumeroBr;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.Validacao;
import br.com.gestcafe.core.estoque.ItemEstoque;
import br.com.gestcafe.core.estoque.ItemEstoqueRepository;
import br.com.gestcafe.core.insumo.Insumo;
import br.com.gestcafe.core.insumo.InsumoRepository;

/**
 * Pedidos de reposição de cafés e insumos. Cada item tem no máximo um pedido pendente;
 * ele sai da lista quando é marcado como atendido ou cancelado. O pedido não mexe no saldo:
 * quem muda o saldo é a compra ou a entrada.
 */
@Service
@Transactional
public class ReposicaoService {

    static final String ENTIDADE = "SolicitacaoReposicao";

    private final SolicitacaoRepository solicitacoes;
    private final ItemEstoqueRepository cafes;
    private final InsumoRepository insumos;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final Clock relogio;

    public ReposicaoService(SolicitacaoRepository solicitacoes, ItemEstoqueRepository cafes,
            InsumoRepository insumos, Validacao validacao, AuditoriaService auditoria,
            ObjectProvider<Clock> relogio) {
        this.solicitacoes = solicitacoes;
        this.cafes = cafes;
        this.insumos = insumos;
        this.validacao = validacao;
        this.auditoria = auditoria;
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    /** Pedidos esperando, do mais antigo para o mais novo. */
    @Transactional(readOnly = true)
    public List<SolicitacaoResumo> pendentes(AlvoReposicao alvo) {
        return solicitacoes.findByStatusAndExcluidoFalseOrderByPedidaEmAscCriadoEmAsc(StatusReposicao.PENDENTE)
                .stream()
                // Um item excluído depois do pedido não precisa mais de reposição.
                .filter(s -> s.getCafe() != null ? !s.getCafe().isExcluido() : !s.getInsumo().isExcluido())
                .map(SolicitacaoResumo::de)
                .filter(s -> s.alvo() == alvo)
                .toList();
    }

    public SolicitacaoResumo solicitar(SolicitacaoForm form) {
        Validacao.exigirSemErros(validarCampos(form));
        ItemEstoque cafe = form.alvo() != AlvoReposicao.CAFE ? null
                : cafes.findByIdAndExcluidoFalse(form.alvoId()).orElseThrow(ReposicaoService::itemSumiu);
        Insumo insumo = form.alvo() != AlvoReposicao.INSUMO ? null
                : insumos.findByIdAndExcluidoFalse(form.alvoId()).orElseThrow(ReposicaoService::itemSumiu);
        if (pendentes(form.alvo()).stream().anyMatch(s -> s.alvoId().equals(form.alvoId()))) {
            throw new RegraNegocioException("Já existe um pedido de reposição pendente para "
                    + (cafe != null ? cafe.getNome() : insumo.getNome()) + ".");
        }
        SolicitacaoReposicao nova = solicitacoes.save(new SolicitacaoReposicao(cafe, insumo, form.quantidade(),
                form.observacao() == null || form.observacao().isBlank() ? null : form.observacao().strip(),
                LocalDate.now(relogio)));
        SolicitacaoResumo resumo = SolicitacaoResumo.de(nova);
        auditoria.registrar(AcaoAuditoria.CRIOU, ENTIDADE, nova.getId(), "Pediu a reposição de " + descrever(resumo));
        return resumo;
    }

    /** O pedido chegou: sai da lista de pendentes. */
    public void atender(UUID id) {
        SolicitacaoReposicao solicitacao = buscarPendente(id);
        solicitacao.atender(LocalDate.now(relogio));
        auditoria.registrar(AcaoAuditoria.EDITOU, ENTIDADE, id,
                "Marcou como atendida a reposição de " + descrever(SolicitacaoResumo.de(solicitacao)));
    }

    /** Desistiu do pedido (exclusão lógica). */
    public void cancelar(UUID id) {
        SolicitacaoReposicao solicitacao = buscarPendente(id);
        solicitacao.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE, id,
                "Cancelou o pedido de reposição de " + descrever(SolicitacaoResumo.de(solicitacao)));
    }

    // ------------------------------------------------------------------ Interno

    private Map<String, String> validarCampos(SolicitacaoForm form) {
        Map<String, String> erros = validacao.verificar(form);
        // As sacas de café têm só uma casa decimal (ex.: 10,5).
        if (form.alvo() == AlvoReposicao.CAFE && form.quantidade() != null
                && form.quantidade().stripTrailingZeros().scale() > 1) {
            erros.putIfAbsent(SolicitacaoForm.QUANTIDADE, "Use no máximo uma casa depois da vírgula.");
        }
        return erros;
    }

    private SolicitacaoReposicao buscarPendente(UUID id) {
        return solicitacoes.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .filter(s -> s.getStatus() == StatusReposicao.PENDENTE)
                .orElseThrow(() -> new RegraNegocioException("Este pedido não está mais pendente. Atualize a lista."));
    }

    private static RegraNegocioException itemSumiu() {
        return new RegraNegocioException("Este item não existe mais. Atualize a lista.");
    }

    private static String descrever(SolicitacaoResumo s) {
        BigDecimal quantidade = s.quantidade();
        return NumeroBr.texto(quantidade) + " " + s.unidade() + " de "
                + s.nome();
    }
}
