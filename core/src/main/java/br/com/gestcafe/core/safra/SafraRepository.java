package br.com.gestcafe.core.safra;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de safras, sempre ignorando as excluídas. */
public interface SafraRepository extends JpaRepository<Safra, UUID> {

    /** Mais recente primeiro, já com a variedade (evita uma consulta por safra). */
    @EntityGraph(attributePaths = "variedade")
    List<Safra> findByExcluidoFalseOrderByAnoDesc();

    Optional<Safra> findByIdAndExcluidoFalse(UUID id);

    boolean existsByAnoAndExcluidoFalse(int ano);

    boolean existsByAnoAndExcluidoFalseAndIdNot(int ano, UUID id);

    long countByVariedadeIdAndExcluidoFalse(UUID variedadeId);
}
