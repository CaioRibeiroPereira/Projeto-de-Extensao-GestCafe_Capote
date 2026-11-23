package br.com.gestcafe.core.usuario;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso à tabela de usuários. Sempre ignorando os excluídos (exclusão lógica). */
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmailIgnoreCaseAndExcluidoFalse(String email);

    Optional<Usuario> findByIdAndExcluidoFalse(UUID id);

    List<Usuario> findByExcluidoFalseOrderByNomeAsc();

    boolean existsByExcluidoFalse();

    boolean existsByEmailIgnoreCaseAndExcluidoFalse(String email);

    boolean existsByEmailIgnoreCaseAndExcluidoFalseAndIdNot(String email, UUID id);

    long countByPapelAndExcluidoFalse(Papel papel);
}
