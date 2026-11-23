package br.com.gestcafe.core.comum;

import java.util.Optional;
import java.util.UUID;

/**
 * Quem está usando o sistema agora. O {@code core} só conhece esta interface;
 * quem a implementa é a sessão do aplicativo desktop.
 */
public interface UsuarioLogado {

    /** Id do usuário logado (vazio antes do login). */
    Optional<UUID> id();

    /** O usuário logado é administrador? */
    boolean isAdmin();
}
