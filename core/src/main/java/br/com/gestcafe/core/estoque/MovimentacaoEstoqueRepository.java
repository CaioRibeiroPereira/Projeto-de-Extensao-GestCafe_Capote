package br.com.gestcafe.core.estoque;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de movimentações, sempre ignorando as excluídas. */
public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, UUID> {

    /** Mais recente primeiro, já com item e armazéns (evita uma consulta por linha). */
    @EntityGraph(attributePaths = {"item", "origem", "destino"})
    List<MovimentacaoEstoque> findByExcluidoFalseOrderByDataDescCriadoEmDesc();

    @EntityGraph(attributePaths = {"item", "origem", "destino"})
    Optional<MovimentacaoEstoque> findByIdAndExcluidoFalse(UUID id);
}
