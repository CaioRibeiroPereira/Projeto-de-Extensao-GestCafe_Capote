package br.com.gestcafe.core.auditoria;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Uma linha do histórico: quem fez o quê, em qual registro e quando. */
@Entity
@Table(name = "auditoria")
public class Auditoria extends EntidadeBase {

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AcaoAuditoria acao;

    @Column(nullable = false, length = 60)
    private String entidade;

    @Column(name = "entidade_id")
    private UUID entidadeId;

    @Column(nullable = false, length = 255)
    private String descricao;

    @Column(name = "ocorrido_em", nullable = false)
    private Instant ocorridoEm;

    protected Auditoria() {
        // exigido pelo JPA
    }

    public Auditoria(UUID usuarioId, AcaoAuditoria acao, String entidade, UUID entidadeId, String descricao) {
        this.usuarioId = usuarioId;
        this.acao = acao;
        this.entidade = entidade;
        this.entidadeId = entidadeId;
        this.descricao = descricao.length() > 255 ? descricao.substring(0, 255) : descricao;
        this.ocorridoEm = Instant.now();
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public AcaoAuditoria getAcao() {
        return acao;
    }

    public String getEntidade() {
        return entidade;
    }

    public UUID getEntidadeId() {
        return entidadeId;
    }

    public String getDescricao() {
        return descricao;
    }

    public Instant getOcorridoEm() {
        return ocorridoEm;
    }
}
