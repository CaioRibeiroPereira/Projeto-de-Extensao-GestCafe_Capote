package br.com.gestcafe.core.insumo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de insumos, sempre ignorando os excluídos. */
public interface InsumoRepository extends JpaRepository<Insumo, UUID> {

    List<Insumo> findByExcluidoFalseOrderByNomeAsc();

    Optional<Insumo> findByIdAndExcluidoFalse(UUID id);

    boolean existsByNomeIgnoreCaseAndExcluidoFalse(String nome);

    boolean existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(String nome, UUID id);
}
