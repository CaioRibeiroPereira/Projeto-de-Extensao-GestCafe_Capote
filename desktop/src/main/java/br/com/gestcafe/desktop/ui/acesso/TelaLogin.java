package br.com.gestcafe.desktop.ui.acesso;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;

import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.usuario.AutenticacaoService;
import br.com.gestcafe.core.usuario.UsuarioForm;
import br.com.gestcafe.core.usuario.UsuarioResumo;
import br.com.gestcafe.desktop.sessao.PreferenciasLocais;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.CampoComIcone;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.shell.GuestLayout;

/** Tela de login: e-mail, senha, "Lembrar acesso" e "Esqueceu sua senha?". */
class TelaLogin {

    private final AutenticacaoService autenticacao;
    private final PreferenciasLocais preferencias;
    private final Consumer<UsuarioResumo> aoEntrar;

    private final CampoComIcone campoEmail = CampoComIcone.texto(Feather.MAIL, "seu@email.com");
    private final CampoComIcone campoSenha = CampoComIcone.senha(Feather.LOCK, "Sua senha");
    private final CampoFormulario email = new CampoFormulario("E-mail", campoEmail);
    private final CampoFormulario senha = new CampoFormulario("Senha", campoSenha);
    private final CheckBox lembrar = new CheckBox("Lembrar acesso");
    private final Button entrar = Botoes.criar(Botoes.Variante.PRIMARIO, Botoes.Tamanho.GRANDE,
            "Entrar no Sistema", null);

    TelaLogin(AutenticacaoService autenticacao, PreferenciasLocais preferencias, Consumer<UsuarioResumo> aoEntrar) {
        this.autenticacao = autenticacao;
        this.preferencias = preferencias;
        this.aoEntrar = aoEntrar;
    }

    Node criar() {
        Label titulo = new Label("Bem-vindo de volta");
        titulo.getStyleClass().add("section-title");
        Label apoio = new Label("Entre com seu e-mail e senha para acessar o sistema.");
        apoio.getStyleClass().add("page-subtitle");
        apoio.setWrapText(true);

        Button esqueceu = Botoes.link("Esqueceu sua senha?");
        esqueceu.setOnAction(e -> mostrarAjudaSenha());
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        HBox opcoes = new HBox(lembrar, espaco, esqueceu);
        opcoes.setAlignment(Pos.CENTER_LEFT);

        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.setDefaultButton(true); // Enter em qualquer campo entra no sistema
        entrar.setOnAction(e -> entrar());

        preferencias.emailLembrado().ifPresent(lembrado -> {
            campoEmail.getCampo().setText(lembrado);
            lembrar.setSelected(true);
        });

        VBox formulario = new VBox(16, new VBox(4, titulo, apoio), email, senha, opcoes, entrar);
        formulario.setAlignment(Pos.CENTER_LEFT);

        // Foco no primeiro campo vazio.
        Platform.runLater(() -> (campoEmail.getText().isBlank() ? campoEmail : campoSenha).getCampo().requestFocus());
        return new GuestLayout(formulario);
    }

    private void entrar() {
        email.limparErro();
        senha.limparErro();
        String emailDigitado = campoEmail.getText().trim();
        String senhaDigitada = campoSenha.getText();
        if (emailDigitado.isEmpty()) {
            email.setErro("Informe o seu e-mail.");
        }
        if (senhaDigitada.isEmpty()) {
            senha.setErro("Informe a sua senha.");
        }
        if (email.temErro() || senha.temErro()) {
            return;
        }

        Task<UsuarioResumo> tarefa = Tarefas.de(() -> autenticacao.entrar(emailDigitado, senhaDigitada));
        tarefa.setOnSucceeded(e -> {
            if (lembrar.isSelected()) {
                preferencias.lembrarEmail(emailDigitado);
            } else {
                preferencias.esquecerEmail();
            }
            aoEntrar.accept(tarefa.getValue());
        });
        tarefa.setOnFailed(e -> {
            if (tarefa.getException() instanceof RegraNegocioException regra) {
                senha.setErro(regra.getMessage());
                campoSenha.getCampo().clear();
                campoSenha.getCampo().requestFocus();
            } else {
                Erros.tratar(tarefa.getException(), "Não foi possível entrar. Tente novamente.");
            }
        });
        Botoes.executar(entrar, "Entrando…", tarefa);
    }

    // ------------------------------------------------------------------ Esqueceu a senha

    private void mostrarAjudaSenha() {
        Label texto = new Label("""
                Você pode criar uma senha nova de duas formas:

                1. Peça a um administrador do sistema para definir uma senha nova na tela Usuários.

                2. Se você é o administrador, use o código de recuperação que anotou no primeiro acesso.""");
        texto.setWrapText(true);
        texto.getStyleClass().add("text-sm");

        Button fechar = Botoes.secundario("Fechar");
        Button usarCodigo = Botoes.primario("Usar código de recuperação", Feather.KEY);
        Modal modal = Modal.abrir("Esqueceu sua senha?", null, texto, fechar, usarCodigo);
        fechar.setOnAction(e -> modal.fechar());
        usarCodigo.setOnAction(e -> {
            modal.fechar();
            mostrarRecuperacao();
        });
    }

    private void mostrarRecuperacao() {
        TextField campoEmailRecuperacao = new TextField(campoEmail.getText());
        campoEmailRecuperacao.setPromptText("seu@email.com");
        TextField campoCodigo = new TextField();
        campoCodigo.setPromptText("XXXX-XXXX-XXXX");
        PasswordField campoNova = new PasswordField();
        PasswordField campoConfirmacao = new PasswordField();

        Map<String, CampoFormulario> campos = new LinkedHashMap<>();
        campos.put(UsuarioForm.EMAIL, new CampoFormulario("E-mail", campoEmailRecuperacao));
        campos.put(AutenticacaoService.CAMPO_CODIGO, new CampoFormulario("Código de recuperação", campoCodigo));
        campos.put(UsuarioForm.SENHA, new CampoFormulario("Nova senha", campoNova));
        campos.put(UsuarioForm.CONFIRMACAO, new CampoFormulario("Confirme a nova senha", campoConfirmacao));
        campos.get(UsuarioForm.SENHA).setAjuda("Pelo menos 6 caracteres.");

        VBox formulario = new VBox(16);
        formulario.getChildren().addAll(campos.values());

        Button cancelar = Botoes.secundario("Cancelar");
        Button salvar = Botoes.primario("Criar nova senha");
        Modal modal = Modal.abrir("Recuperar senha", "Use o código que você anotou no primeiro acesso.",
                formulario, cancelar, salvar);
        cancelar.setOnAction(e -> modal.fechar());
        salvar.setOnAction(e -> {
            Task<String> tarefa = Tarefas.de(() -> autenticacao.redefinirSenhaComCodigo(
                    campoEmailRecuperacao.getText(), campoCodigo.getText(), campoNova.getText(),
                    campoConfirmacao.getText()));
            tarefa.setOnSucceeded(ev -> {
                modal.fechar();
                campoEmail.getCampo().setText(campoEmailRecuperacao.getText().trim());
                campoSenha.getCampo().clear();
                mostrarNovoCodigo(tarefa.getValue());
            });
            tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                    "Não foi possível criar a nova senha. Tente novamente."));
            Botoes.executar(salvar, "Salvando…", tarefa);
        });
    }

    private void mostrarNovoCodigo(String codigo) {
        Label texto = new Label("Senha criada. O código antigo deixou de valer: anote o código novo abaixo.");
        texto.setWrapText(true);
        texto.getStyleClass().add("text-sm");
        VBox conteudo = new VBox(16, texto, new CaixaCodigoRecuperacao(codigo));

        Button ok = Botoes.primario("Já anotei");
        Modal modal = Modal.abrir("Senha redefinida", null, conteudo, ok);
        ok.setOnAction(e -> {
            modal.fechar();
            campoSenha.getCampo().requestFocus();
        });
        Toast.sucesso("Senha redefinida. Entre com a nova senha.");
    }
}
