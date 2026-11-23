package br.com.gestcafe.core.auditoria;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.comum.UsuarioLogado;

/** Grava o histórico de atividades (usado pelos outros Services, na mesma transação). */
@Service
public class AuditoriaService {

    private final AuditoriaRepository repositorio;
    private final UsuarioLogado usuarioLogado;

    public AuditoriaService(AuditoriaRepository repositorio, UsuarioLogado usuarioLogado) {
        this.repositorio = repositorio;
        this.usuarioLogado = usuarioLogado;
    }

    /** Registra em nome do usuário logado. */
    @Transactional
    public void registrar(AcaoAuditoria acao, String entidade, UUID entidadeId, String descricao) {
        registrar(usuarioLogado.id().orElse(null), acao, entidade, entidadeId, descricao);
    }

    /** Registra em nome de um usuário específico (ex.: no login, antes de existir sessão). */
    @Transactional
    public void registrar(UUID usuarioId, AcaoAuditoria acao, String entidade, UUID entidadeId, String descricao) {
        repositorio.save(new Auditoria(usuarioId, acao, entidade, entidadeId, descricao));
    }
}
