package br.com.gestcafe.core.terreno;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de variedades, sempre ignorando as excluídas. */
public interface VariedadeRepository extends JpaRepository<Variedade, UUID> {

    List<Variedade> findByExcluidoFalseOrderByNomeAsc();

    Optional<Variedade> findByIdAndExcluidoFalse(UUID id);

    boolean existsByNomeIgnoreCaseAndExcluidoFalse(String nome);
}
