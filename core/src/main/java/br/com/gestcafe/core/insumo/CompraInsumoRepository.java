package br.com.gestcafe.core.insumo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de compras, sempre ignorando as excluídas. */
public interface CompraInsumoRepository extends JpaRepository<CompraInsumo, UUID> {

    /** Mais recente primeiro. */
    @EntityGraph(attributePaths = "insumo")
    List<CompraInsumo> findByExcluidoFalseOrderByDataDescCriadoEmDesc();

    @EntityGraph(attributePaths = {"insumo", "transacao"})
    Optional<CompraInsumo> findByIdAndExcluidoFalse(UUID id);
}
