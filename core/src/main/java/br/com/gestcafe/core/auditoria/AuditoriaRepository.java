package br.com.gestcafe.core.auditoria;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso à tabela de auditoria. O Spring Data cria a implementação a partir do
 * NOME dos métodos (como um query builder automático).
 */
public interface AuditoriaRepository extends JpaRepository<Auditoria, UUID> {

    List<Auditoria> findTop20ByExcluidoFalseOrderByOcorridoEmDesc();

    /** As mais recentes, sem as ações listadas (ex.: entrar e sair do sistema). */
    List<Auditoria> findTop8ByExcluidoFalseAndAcaoNotInOrderByOcorridoEmDesc(Collection<AcaoAuditoria> acoes);

    List<Auditoria> findByEntidadeIdOrderByOcorridoEmAsc(UUID entidadeId);
}
