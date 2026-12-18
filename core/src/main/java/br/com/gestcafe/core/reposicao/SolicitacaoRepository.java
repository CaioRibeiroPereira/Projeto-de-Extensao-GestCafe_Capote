package br.com.gestcafe.core.reposicao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de pedidos de reposição, sempre ignorando os excluídos. */
public interface SolicitacaoRepository extends JpaRepository<SolicitacaoReposicao, UUID> {

    /** Do pedido mais antigo para o mais novo (quem espera há mais tempo vem primeiro). */
    @EntityGraph(attributePaths = {"cafe", "insumo"})
    List<SolicitacaoReposicao> findByStatusAndExcluidoFalseOrderByPedidaEmAscCriadoEmAsc(StatusReposicao status);

    @EntityGraph(attributePaths = {"cafe", "insumo"})
    Optional<SolicitacaoReposicao> findByIdAndExcluidoFalse(UUID id);
}
