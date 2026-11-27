package br.com.gestcafe.core.terreno;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de terrenos, sempre ignorando os excluídos. */
public interface TerrenoRepository extends JpaRepository<Terreno, UUID> {

    /** Já traz a variedade junto (evita uma consulta por terreno). */
    @EntityGraph(attributePaths = "variedade")
    List<Terreno> findByExcluidoFalseOrderByNomeAsc();

    Optional<Terreno> findByIdAndExcluidoFalse(UUID id);

    boolean existsByNomeIgnoreCaseAndExcluidoFalse(String nome);

    boolean existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(String nome, UUID id);

    long countByVariedadeIdAndExcluidoFalse(UUID variedadeId);
}
