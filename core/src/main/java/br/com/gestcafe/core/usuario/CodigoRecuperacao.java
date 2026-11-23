package br.com.gestcafe.core.usuario;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.random.RandomGenerator;

/**
 * Código de recuperação de senha no formato {@code XXXX-XXXX-XXXX}.
 *
 * <p>Usa só letras e números fáceis de ler e copiar à mão (sem 0/O, 1/I/L).
 * Ao conferir, ignora maiúsculas/minúsculas, espaços e traços.</p>
 */
public final class CodigoRecuperacao {

    static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int BLOCOS = 3;
    static final int TAMANHO_BLOCO = 4;

    private CodigoRecuperacao() {
    }

    public static String gerar() {
        return gerar(new SecureRandom());
    }

    static String gerar(RandomGenerator aleatorio) {
        StringBuilder codigo = new StringBuilder();
        for (int bloco = 0; bloco < BLOCOS; bloco++) {
            if (bloco > 0) {
                codigo.append('-');
            }
            for (int i = 0; i < TAMANHO_BLOCO; i++) {
                codigo.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
            }
        }
        return codigo.toString();
    }

    /** {@code " k7qx-2mpa 9trd "} → {@code "K7QX2MPA9TRD"} (forma usada para gerar o hash e conferir). */
    public static String normalizar(String codigo) {
        if (codigo == null) {
            return "";
        }
        return codigo.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }
}
