package br.com.gestcafe.core.usuario;

import java.time.Instant;
import java.util.UUID;

/** O que as telas precisam saber de um usuário (nunca expõe o hash da senha). */
public record UsuarioResumo(UUID id, String nome, String email, Papel papel, Instant criadoEm) {

    public static UsuarioResumo de(Usuario usuario) {
        return new UsuarioResumo(usuario.getId(), usuario.getNome(), usuario.getEmail(),
                usuario.getPapel(), usuario.getCriadoEm());
    }

    public boolean isAdmin() {
        return papel == Papel.ADMIN;
    }
}
