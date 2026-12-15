package br.com.gestcafe.core.estoque;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de itens de estoque, sempre ignorando os excluídos. */
public interface ItemEstoqueRepository extends JpaRepository<ItemEstoque, UUID> {

    List<ItemEstoque> findByExcluidoFalseOrderByNomeAsc();

    Optional<ItemEstoque> findByIdAndExcluidoFalse(UUID id);

    boolean existsByNomeIgnoreCaseAndExcluidoFalse(String nome);

    boolean existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(String nome, UUID id);
}
