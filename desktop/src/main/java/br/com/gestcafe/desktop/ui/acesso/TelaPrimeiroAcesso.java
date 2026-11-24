package br.com.gestcafe.desktop.ui.acesso;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import br.com.gestcafe.core.usuario.AutenticacaoService;
import br.com.gestcafe.core.usuario.AutenticacaoService.PrimeiroAcesso;
import br.com.gestcafe.core.usuario.Papel;
import br.com.gestcafe.core.usuario.UsuarioForm;
import br.com.gestcafe.core.usuario.UsuarioResumo;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.shell.GuestLayout;

/**
 * Primeira vez que o sistema abre (banco sem usuários): cria o administrador e
 * mostra o código de recuperação de senha para anotar.
 */
class TelaPrimeiroAcesso {

    private final AutenticacaoService autenticacao;
    private final Consumer<UsuarioResumo> aoEntrar;
    private final VBox conteudoCard = new VBox(16);

    TelaPrimeiroAcesso(AutenticacaoService autenticacao, Consumer<UsuarioResumo> aoEntrar) {
        this.autenticacao = autenticacao;
        this.aoEntrar = aoEntrar;
    }

    Node criar() {
        mostrarFormulario();
        return new GuestLayout(conteudoCard);
    }

    private void mostrarFormulario() {
        Label titulo = new Label("Primeiro acesso");
        titulo.getStyleClass().add("section-title");
        Label apoio = new Label("Crie o usuário administrador do sistema. Depois ele poderá cadastrar outras pessoas.");
        apoio.getStyleClass().add("page-subtitle");
        apoio.setWrapText(true);

        TextField campoNome = new TextField();
        campoNome.setPromptText("Seu nome completo");
        TextField campoEmail = new TextField();
        campoEmail.setPromptText("seu@email.com");
        PasswordField campoSenha = new PasswordField();
        PasswordField campoConfirmacao = new PasswordField();

        Map<String, CampoFormulario> campos = new LinkedHashMap<>();
        campos.put(UsuarioForm.NOME, new CampoFormulario("Nome", campoNome));
        campos.put(UsuarioForm.EMAIL, new CampoFormulario("E-mail", campoEmail));
        campos.put(UsuarioForm.SENHA, new CampoFormulario("Senha", campoSenha));
        campos.put(UsuarioForm.CONFIRMACAO, new CampoFormulario("Confirme a senha", campoConfirmacao));
        campos.get(UsuarioForm.SENHA).setAjuda("Pelo menos 6 caracteres.");

        Button criar = Botoes.criar(Botoes.Variante.PRIMARIO, Botoes.Tamanho.GRANDE, "Criar administrador", null);
        criar.setMaxWidth(Double.MAX_VALUE);
        criar.setDefaultButton(true);
        criar.setOnAction(e -> {
            UsuarioForm form = new UsuarioForm(null, campoNome.getText(), campoEmail.getText(), Papel.ADMIN,
                    campoSenha.getText(), campoConfirmacao.getText());
            Task<Resultado> tarefa = Tarefas.de(() -> {
                PrimeiroAcesso criado = autenticacao.criarPrimeiroAdministrador(form);
                // Já entra no sistema com o usuário recém-criado (registra o acesso na auditoria).
                UsuarioResumo logado = autenticacao.entrar(form.email(), form.senha());
                return new Resultado(logado, criado.codigoRecuperacao());
            });
            tarefa.setOnSucceeded(ev -> mostrarCodigo(tarefa.getValue()));
            tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                    "Não foi possível criar o administrador. Tente novamente."));
            Botoes.executar(criar, "Criando…", tarefa);
        });

        VBox textos = new VBox(4, titulo, apoio);
        conteudoCard.getChildren().setAll(textos);
        conteudoCard.getChildren().addAll(campos.values());
        conteudoCard.getChildren().add(criar);
        conteudoCard.setAlignment(Pos.CENTER_LEFT);
        campoNome.requestFocus();
    }

    private void mostrarCodigo(Resultado resultado) {
        Label titulo = new Label("Tudo pronto, " + primeiroNome(resultado.usuario().nome()) + "!");
        titulo.getStyleClass().add("section-title");
        Label apoio = new Label("Seu usuário administrador foi criado.");
        apoio.getStyleClass().add("page-subtitle");

        CheckBox anotei = new CheckBox("Anotei o código em um lugar seguro");
        Button entrar = Botoes.criar(Botoes.Variante.PRIMARIO, Botoes.Tamanho.GRANDE, "Entrar no Sistema", null);
        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.disableProperty().bind(anotei.selectedProperty().not());
        entrar.setOnAction(e -> aoEntrar.accept(resultado.usuario()));

        conteudoCard.getChildren().setAll(new VBox(4, titulo, apoio),
                new CaixaCodigoRecuperacao(resultado.codigoRecuperacao()), anotei, entrar);
    }

    private static String primeiroNome(String nome) {
        return nome.trim().split("\\s+")[0];
    }

    private record Resultado(UsuarioResumo usuario, String codigoRecuperacao) {
    }
}
