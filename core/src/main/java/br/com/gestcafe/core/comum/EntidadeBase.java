package br.com.gestcafe.core.comum;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;

/**
 * Colunas que TODA tabela de negócio tem (pense numa classe base de um ORM como o TypeORM).
 *
 * <ul>
 *   <li>{@code id}: UUID gerado no próprio app (não depende do banco para existir)</li>
 *   <li>{@code criadoEm} / {@code atualizadoEm}: preenchidos automaticamente</li>
 *   <li>{@code excluido}: exclusão lógica — nada é apagado de verdade</li>
 *   <li>{@code versao}: impede que uma edição antiga sobrescreva uma mais nova</li>
 * </ul>
 */
@MappedSuperclass
public abstract class EntidadeBase {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Column(nullable = false)
    private boolean excluido;

    /** {@code null} até ser gravada pela primeira vez: é assim que o Spring sabe que é nova. */
    @Version
    private Long versao;

    @PrePersist
    void aoCriar() {
        Instant agora = Instant.now();
        criadoEm = agora;
        atualizadoEm = agora;
    }

    @PreUpdate
    void aoAtualizar() {
        atualizadoEm = Instant.now();
    }

    /** Exclusão lógica: o registro some das listas, mas continua no banco. */
    public void excluir() {
        excluido = true;
    }

    public UUID getId() {
        return id;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public boolean isExcluido() {
        return excluido;
    }

    public Long getVersao() {
        return versao;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (outro == null || getClass() != outro.getClass()) {
            return false;
        }
        return Objects.equals(id, ((EntidadeBase) outro).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
