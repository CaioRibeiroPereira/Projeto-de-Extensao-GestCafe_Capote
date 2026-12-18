package br.com.gestcafe.core.financeiro;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de lançamentos, sempre ignorando os excluídos. */
public interface TransacaoRepository extends JpaRepository<Transacao, UUID> {

    List<Transacao> findByExcluidoFalseOrderByDataDescCriadoEmDesc();
}
