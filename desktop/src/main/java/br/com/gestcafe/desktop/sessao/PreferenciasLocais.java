package br.com.gestcafe.desktop.sessao;

import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Pequenas preferências guardadas no Windows do usuário (como o localStorage do navegador).
 * Hoje: o e-mail do "Lembrar acesso". Nunca guarda senha.
 */
@Component
public class PreferenciasLocais {

    private static final Logger log = LoggerFactory.getLogger(PreferenciasLocais.class);
    private static final String EMAIL_LEMBRADO = "login.email";

    private final Preferences preferencias = Preferences.userRoot().node("br/com/gestcafe");

    public Optional<String> emailLembrado() {
        String email = preferencias.get(EMAIL_LEMBRADO, null);
        return Optional.ofNullable(email).filter(e -> !e.isBlank());
    }

    public void lembrarEmail(String email) {
        preferencias.put(EMAIL_LEMBRADO, email);
        gravar();
    }

    public void esquecerEmail() {
        preferencias.remove(EMAIL_LEMBRADO);
        gravar();
    }

    private void gravar() {
        try {
            preferencias.flush();
        } catch (BackingStoreException e) {
            log.warn("Não foi possível gravar as preferências locais", e);
        }
    }
}
