package br.com.gestcafe.core.estoque;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de armazéns, sempre ignorando os excluídos. */
public interface ArmazemRepository extends JpaRepository<Armazem, UUID> {

    List<Armazem> findByExcluidoFalseOrderByNomeAsc();

    Optional<Armazem> findByIdAndExcluidoFalse(UUID id);

    boolean existsByNomeIgnoreCaseAndExcluidoFalse(String nome);

    boolean existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(String nome, UUID id);
}
