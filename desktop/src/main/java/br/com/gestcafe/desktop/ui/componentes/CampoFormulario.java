package br.com.gestcafe.desktop.ui.componentes;

import java.util.LinkedHashMap;
import java.util.Map;

import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Bloco padrão de formulário: rótulo em cima, campo no meio e, quando houver,
 * a mensagem de erro em vermelho logo abaixo (o campo ganha borda vermelha).
 *
 * <pre>
 * CampoFormulario nome = new CampoFormulario("Nome", new TextField());
 * nome.setErro("Informe o nome do terreno.");   // mostra o erro
 * nome.limparErro();                              // esconde
 * </pre>
 */
public class CampoFormulario extends VBox {

    static final String CLASSE_ERRO = "erro";

    private final Label rotulo = new Label();
    private final Region controle;
    private final Label mensagemErro = new Label();
    private final Label ajuda = new Label();

    public CampoFormulario(String rotulo, Region controle) {
        this.controle = controle;
        getStyleClass().add("campo-formulario");
        setSpacing(6);

        this.rotulo.setText(rotulo);
        this.rotulo.getStyleClass().add("campo-rotulo");
        this.rotulo.setLabelFor(controle);

        mensagemErro.getStyleClass().add("campo-mensagem-erro");
        mensagemErro.setWrapText(true);
        ajuda.getStyleClass().add("campo-ajuda");
        ajuda.setWrapText(true);
        esconder(mensagemErro);
        esconder(ajuda);

        controle.setMaxWidth(Double.MAX_VALUE);
        // Um TextField comum também ganha o visual do tema (o CampoComIcone já cuida do seu).
        if (!(controle instanceof CampoComIcone) && !controle.getStyleClass().contains("campo")) {
            controle.getStyleClass().add("campo");
        }
        getChildren().addAll(this.rotulo, controle, mensagemErro, ajuda);
    }

    /**
     * Mostra os erros vindos do Service (mapa campo → mensagem) embaixo de cada campo
     * e limpa os campos que não têm erro. Devolve os erros que não tinham campo na tela.
     */
    public static Map<String, String> mostrarErros(Map<String, CampoFormulario> campos, Map<String, String> erros) {
        campos.values().forEach(CampoFormulario::limparErro);
        Map<String, String> semCampo = new LinkedHashMap<>();
        erros.forEach((nome, mensagem) -> {
            CampoFormulario campo = campos.get(nome);
            if (campo != null) {
                campo.setErro(mensagem);
            } else {
                semCampo.put(nome, mensagem);
            }
        });
        campos.entrySet().stream()
                .filter(e -> erros.containsKey(e.getKey()))
                .findFirst()
                .ifPresent(e -> e.getValue().getControle().requestFocus());
        return semCampo;
    }

    /** Mostra a mensagem de erro e pinta a borda do campo de vermelho. */
    public void setErro(String mensagem) {
        if (mensagem == null || mensagem.isBlank()) {
            limparErro();
            return;
        }
        mensagemErro.setText(mensagem);
        mostrar(mensagemErro);
        esconder(ajuda);
        Region alvo = alvoDoEstilo();
        if (!alvo.getStyleClass().contains(CLASSE_ERRO)) {
            alvo.getStyleClass().add(CLASSE_ERRO);
        }
    }

    public void limparErro() {
        mensagemErro.setText("");
        esconder(mensagemErro);
        if (!ajuda.getText().isEmpty()) {
            mostrar(ajuda);
        }
        alvoDoEstilo().getStyleClass().remove(CLASSE_ERRO);
    }

    public boolean temErro() {
        return mensagemErro.isVisible();
    }

    /** Texto cinza de apoio embaixo do campo (some enquanto houver erro). */
    public void setAjuda(String texto) {
        ajuda.setText(texto == null ? "" : texto);
        if (ajuda.getText().isEmpty() || temErro()) {
            esconder(ajuda);
        } else {
            mostrar(ajuda);
        }
    }

    public Region getControle() {
        return controle;
    }

    /** No campo com ícone, a borda vermelha vai no campo de texto de dentro. */
    private Region alvoDoEstilo() {
        return controle instanceof CampoComIcone comIcone ? comIcone.getCampo() : controle;
    }

    private static void mostrar(Label label) {
        label.setVisible(true);
        label.setManaged(true);
    }

    private static void esconder(Label label) {
        label.setVisible(false);
        label.setManaged(false);
    }
}
