package br.com.gestcafe.desktop;

import java.util.Locale;

import javafx.application.Application;

/**
 * Ponto de entrada do programa.
 *
 * <p>Por que não colocar o {@code main} direto em {@link GestCafeApp}? Quando a classe
 * principal estende {@code javafx.application.Application}, o Java exige que o JavaFX
 * venha como módulo e falha com "JavaFX runtime components are missing" ao rodar pelo
 * classpath (jar, VS Code, jpackage). Uma classe "comum" que só chama
 * {@code Application.launch} contorna isso.</p>
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        // Idioma do sistema: calendário, nomes de meses e dias em português do Brasil.
        Locale.setDefault(Locale.of("pt", "BR"));
        Application.launch(GestCafeApp.class, args);
    }
}
