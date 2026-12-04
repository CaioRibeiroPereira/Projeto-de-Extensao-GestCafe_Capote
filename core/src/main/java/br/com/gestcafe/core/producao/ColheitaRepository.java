package br.com.gestcafe.core.producao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de colheitas, sempre ignorando as excluídas. */
public interface ColheitaRepository extends JpaRepository<Colheita, UUID> {

    /** Mais recente primeiro, já com safra e terreno (evita uma consulta por colheita). */
    @EntityGraph(attributePaths = {"safra", "terreno"})
    List<Colheita> findByExcluidoFalseOrderByInicioDesc();

    @EntityGraph(attributePaths = {"safra", "terreno"})
    Optional<Colheita> findByIdAndExcluidoFalse(UUID id);

    boolean existsBySafraIdAndTerrenoIdAndExcluidoFalse(UUID safraId, UUID terrenoId);

    boolean existsBySafraIdAndTerrenoIdAndExcluidoFalseAndIdNot(UUID safraId, UUID terrenoId, UUID id);

    long countByTerrenoIdAndExcluidoFalse(UUID terrenoId);

    long countBySafraIdAndExcluidoFalse(UUID safraId);
}
