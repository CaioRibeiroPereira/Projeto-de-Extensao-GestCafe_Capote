package br.com.gestcafe.desktop.sessao;

import java.util.Optional;
import java.util.UUID;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import org.springframework.stereotype.Component;

import br.com.gestcafe.core.comum.UsuarioLogado;
import br.com.gestcafe.core.usuario.UsuarioResumo;

/**
 * Quem está logado agora (fica só na memória; ao fechar o app, a sessão acaba).
 *
 * <p>Os Services leem o usuário de threads de fundo ({@link #id()}), por isso existe
 * a cópia {@code volatile}. A propriedade observável é para a tela (ex.: nome no menu)
 * e só deve ser alterada na thread da interface.</p>
 */
@Component
public class Sessao implements UsuarioLogado {

    private final ReadOnlyObjectWrapper<UsuarioResumo> usuario = new ReadOnlyObjectWrapper<>();
    private volatile UsuarioResumo atual;

    public void iniciar(UsuarioResumo usuarioQueEntrou) {
        atual = usuarioQueEntrou;
        usuario.set(usuarioQueEntrou);
    }

    /** Atualiza os dados do próprio usuário (ex.: depois de editar o nome). */
    public void atualizar(UsuarioResumo dados) {
        if (atual != null && atual.id().equals(dados.id())) {
            iniciar(dados);
        }
    }

    public void encerrar() {
        atual = null;
        usuario.set(null);
    }

    public Optional<UsuarioResumo> getUsuario() {
        return Optional.ofNullable(atual);
    }

    public ReadOnlyObjectProperty<UsuarioResumo> usuarioProperty() {
        return usuario.getReadOnlyProperty();
    }

    @Override
    public Optional<UUID> id() {
        return getUsuario().map(UsuarioResumo::id);
    }

    @Override
    public boolean isAdmin() {
        return getUsuario().map(UsuarioResumo::isAdmin).orElse(false);
    }

    /** O registro mostrado é o do próprio usuário logado? (selo "Você") */
    public boolean ehVoce(UUID usuarioId) {
        return id().filter(usuarioId::equals).isPresent();
    }
}
