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
    private static final String DASHBOARD_ANO = "dashboard.ano";
    private static final String DASHBOARD_MES = "dashboard.mes";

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

    // ------------------------------------------------------------------ Filtro do Dashboard

    /** Ano escolhido por último no Dashboard (vazio na primeira vez). */
    public Optional<Integer> dashboardAno() {
        int ano = preferencias.getInt(DASHBOARD_ANO, 0);
        return ano == 0 ? Optional.empty() : Optional.of(ano);
    }

    /** Mês escolhido por último no Dashboard (1 a 12); vazio = ano inteiro. */
    public Optional<Integer> dashboardMes() {
        int mes = preferencias.getInt(DASHBOARD_MES, 0);
        return mes < 1 || mes > 12 ? Optional.empty() : Optional.of(mes);
    }

    /** Guarda o filtro do Dashboard; {@code mes} nulo = ano inteiro. */
    public void lembrarFiltroDashboard(int ano, Integer mes) {
        preferencias.putInt(DASHBOARD_ANO, ano);
        preferencias.putInt(DASHBOARD_MES, mes == null ? 0 : mes);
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
