package br.com.gestcafe.core.comum;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erros de preenchimento de formulário: mapa campo → mensagem.
 * A tela mostra cada mensagem embaixo do campo correspondente.
 */
public class ValidacaoException extends RuntimeException {

    private final Map<String, String> erros;

    public ValidacaoException(Map<String, String> erros) {
        super("Confira os campos destacados.");
        this.erros = Collections.unmodifiableMap(new LinkedHashMap<>(erros));
    }

    public Map<String, String> getErros() {
        return erros;
    }
}
