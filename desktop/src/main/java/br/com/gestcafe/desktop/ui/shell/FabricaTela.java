package br.com.gestcafe.desktop.ui.shell;

import javafx.scene.Node;

/**
 * Contrato de uma tela do sistema. Cada tela pronta é um bean do Spring que
 * implementa esta interface; o {@link Navegador} recebe todas por injeção.
 *
 * <p>É o equivalente a registrar {@code <Route path="/terrenos" element={<Terrenos/>}/>}
 * no React Router, só que cada tela se registra sozinha (basta ser um {@code @Component}).</p>
 */
public interface FabricaTela {

    /** Qual rota esta tela atende. */
    Rota rota();

    /**
     * Monta a tela. Chamado a cada navegação, na thread da interface.
     * Não precisa colocar barra de rolagem: o AppShell já faz isso.
     */
    Node criar();
}
