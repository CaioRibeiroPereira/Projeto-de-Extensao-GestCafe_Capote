package br.com.gestcafe.core.producao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso aos registros de produção, sempre ignorando os excluídos. */
public interface RegistroProducaoRepository extends JpaRepository<RegistroProducao, UUID> {

    /** Mais recente primeiro, já com a colheita, a safra e o terreno. */
    @EntityGraph(attributePaths = {"colheita", "colheita.safra", "colheita.terreno"})
    List<RegistroProducao> findByExcluidoFalseOrderByDataDescCriadoEmDesc();

    @EntityGraph(attributePaths = {"colheita", "colheita.safra", "colheita.terreno"})
    Optional<RegistroProducao> findByIdAndExcluidoFalse(UUID id);

    List<RegistroProducao> findByColheitaIdAndExcluidoFalse(UUID colheitaId);
}
