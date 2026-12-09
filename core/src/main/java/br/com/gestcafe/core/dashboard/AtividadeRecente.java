package br.com.gestcafe.core.dashboard;

import java.time.Instant;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;

/**
 * Uma linha de "Atividades Recentes", vinda do log de auditoria.
 *
 * @param usuarioNome quem fez (vazio se a ação foi do sistema)
 */
public record AtividadeRecente(AcaoAuditoria acao, String descricao, String usuarioNome, Instant ocorridoEm) {
}
