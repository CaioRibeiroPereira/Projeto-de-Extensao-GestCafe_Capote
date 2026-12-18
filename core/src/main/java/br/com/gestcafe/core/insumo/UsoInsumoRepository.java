package br.com.gestcafe.core.insumo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de usos, sempre ignorando os excluídos. */
public interface UsoInsumoRepository extends JpaRepository<UsoInsumo, UUID> {

    /** Mais recente primeiro. */
    @EntityGraph(attributePaths = {"insumo", "terreno"})
    List<UsoInsumo> findByExcluidoFalseOrderByDataDescCriadoEmDesc();

    @EntityGraph(attributePaths = {"insumo", "terreno"})
    Optional<UsoInsumo> findByIdAndExcluidoFalse(UUID id);
}
