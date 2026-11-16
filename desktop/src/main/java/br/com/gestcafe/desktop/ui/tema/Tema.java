package br.com.gestcafe.desktop.ui.tema;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.List;

import javafx.scene.Scene;
import javafx.scene.text.Font;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Carrega o visual do GestCafé: fontes Inter embutidas e as folhas de estilo.
 *
 * <p>Uso: {@code Tema.aplicar(cena)} logo depois de criar cada {@link Scene}.
 * As fontes são carregadas uma única vez, na primeira chamada.</p>
 *
 * <p>Ordem das folhas importa (como no web): primeiro os tokens (variáveis),
 * depois quem os usa.</p>
 */
public final class Tema {

    private static final Logger log = LoggerFactory.getLogger(Tema.class);

    /** Pesos embutidos em {@code resources/fonts}. */
    static final List<String> FONTES = List.of(
            "Inter-Regular.ttf",
            "Inter-Medium.ttf",
            "Inter-SemiBold.ttf",
            "Inter-Bold.ttf");

    /** Folhas de estilo, na ordem em que são aplicadas. */
    static final List<String> FOLHAS_DE_ESTILO = List.of(
            "/css/tokens.css",
            "/css/components.css",
            "/css/charts.css",
            "/css/layout.css");

    /** Classe aplicada na raiz quando a Inter não pôde ser carregada (cai para Segoe UI). */
    static final String CLASSE_SEM_INTER = "sem-inter";

    private static boolean fontesCarregadas;
    private static boolean interDisponivel;

    private Tema() {
    }

    /** Aplica fontes e CSS na cena. Chame na thread da interface. */
    public static void aplicar(Scene cena) {
        carregarFontes();
        cena.getStylesheets().setAll(FOLHAS_DE_ESTILO.stream().map(Tema::url).toList());
        if (!interDisponivel && !cena.getRoot().getStyleClass().contains(CLASSE_SEM_INTER)) {
            cena.getRoot().getStyleClass().add(CLASSE_SEM_INTER);
        }
    }

    /** Carrega os TTF da Inter (idempotente). */
    public static synchronized void carregarFontes() {
        if (fontesCarregadas) {
            return;
        }
        int carregadas = 0;
        for (String arquivo : FONTES) {
            try (InputStream entrada = Tema.class.getResourceAsStream("/fonts/" + arquivo)) {
                Font fonte = entrada == null ? null : Font.loadFont(entrada, 14);
                if (fonte == null) {
                    log.warn("Fonte não carregada: {}", arquivo);
                } else {
                    carregadas++;
                    log.debug("Fonte carregada: {} (família \"{}\")", arquivo, fonte.getFamily());
                }
            } catch (IOException e) {
                log.warn("Erro ao ler a fonte {}", arquivo, e);
            }
        }
        interDisponivel = carregadas == FONTES.size();
        fontesCarregadas = true;
        log.info("Tema: {}/{} fontes Inter carregadas", carregadas, FONTES.size());
    }

    private static String url(String caminho) {
        URL url = Tema.class.getResource(caminho);
        if (url == null) {
            throw new IllegalStateException("Folha de estilo não encontrada: " + caminho);
        }
        return url.toExternalForm();
    }
}
