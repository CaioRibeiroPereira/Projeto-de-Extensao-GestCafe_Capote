package br.com.gestcafe.desktop.ui.telas.usuarios;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.usuario.Papel;
import br.com.gestcafe.core.usuario.UsuarioForm;
import br.com.gestcafe.core.usuario.UsuarioResumo;
import br.com.gestcafe.core.usuario.UsuarioService;
import br.com.gestcafe.desktop.sessao.Sessao;
import br.com.gestcafe.desktop.ui.componentes.Avatar;
import br.com.gestcafe.desktop.ui.componentes.Badge;
import br.com.gestcafe.desktop.ui.componentes.BotaoExcluir;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.CabecalhoPagina;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.Fmt;
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Select;
import br.com.gestcafe.desktop.ui.componentes.Status;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Tela Usuários: lista quem acessa o sistema. Administradores criam, editam e excluem;
 * usuários comuns só veem a lista. Ninguém exclui a si mesmo.
 */
@Component
public class UsuariosView implements FabricaTela {

    private final UsuarioService service;
    private final Sessao sessao;

    public UsuariosView(UsuarioService service, Sessao sessao) {
        this.service = service;
        this.sessao = sessao;
    }

    @Override
    public Rota rota() {
        return Rota.USUARIOS;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Uma instância por abertura da tela (guarda os nós dela). */
    private final class Tela {

        private final VBox lista = new VBox(8);
        private final VBox raiz;

        Tela() {
            CabecalhoPagina cabecalho = new CabecalhoPagina(Rota.USUARIOS.rotulo(), Rota.USUARIOS.subtitulo());
            if (sessao.isAdmin()) {
                Button novo = Botoes.primario("Novo Usuário", Feather.PLUS);
                novo.setOnAction(e -> abrirFormulario(null));
                cabecalho.getAcoes().getChildren().add(novo);
            }

            VBox card = new VBox(16, lista);
            card.getStyleClass().add("card");
            raiz = new VBox(24, cabecalho);
            if (!sessao.isAdmin()) {
                Label aviso = new Label("Somente administradores podem cadastrar, editar ou excluir usuários.");
                aviso.getStyleClass().add("text-xs");
                raiz.getChildren().add(aviso);
            }
            raiz.getChildren().add(card);
            carregar();
        }

        private void carregar() {
            Task<List<UsuarioResumo>> tarefa = Tarefas.de(service::listar);
            tarefa.setOnSucceeded(e -> mostrar(tarefa.getValue()));
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar os usuários."));
            Tarefas.executar(tarefa);
        }

        private void mostrar(List<UsuarioResumo> usuarios) {
            lista.getChildren().setAll(usuarios.stream().map(this::linha).toList());
        }

        private Node linha(UsuarioResumo usuario) {
            Label nome = new Label(usuario.nome());
            nome.getStyleClass().addAll("text-sm", "fonte-semibold");
            HBox titulo = new HBox(8, nome, Badge.categoria(usuario.papel().rotulo()));
            if (sessao.ehVoce(usuario.id())) {
                titulo.getChildren().add(new Badge(Status.VOCE));
            }
            titulo.setAlignment(Pos.CENTER_LEFT);

            Label email = new Label(usuario.email());
            email.getStyleClass().add("text-sm");
            Label criado = new Label("Criado em " + Fmt.data(java.time.LocalDate.ofInstant(
                    usuario.criadoEm(), java.time.ZoneId.systemDefault())));
            criado.getStyleClass().add("text-xs");

            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            HBox item = new HBox(16, new Avatar(usuario.nome()), new VBox(4, titulo, email, criado), espaco);
            item.setAlignment(Pos.CENTER_LEFT);
            item.getStyleClass().add("lista-item");

            if (sessao.isAdmin()) {
                Button editar = Botoes.criar(Botoes.Variante.CONTORNO, Botoes.Tamanho.PEQUENO, "Editar", Feather.EDIT_2);
                editar.setOnAction(e -> abrirFormulario(usuario));
                HBox acoes = new HBox(8, editar);
                if (!sessao.ehVoce(usuario.id())) {
                    BotaoExcluir excluir = new BotaoExcluir();
                    excluir.setAoConfirmar(() -> excluir(usuario));
                    acoes.getChildren().add(excluir);
                }
                acoes.setAlignment(Pos.CENTER_RIGHT);
                item.getChildren().add(acoes);
            }
            return item;
        }

        private void excluir(UsuarioResumo usuario) {
            Task<Void> tarefa = Tarefas.de(() -> {
                service.excluir(usuario.id());
                return null;
            });
            tarefa.setOnSucceeded(e -> {
                Toast.sucesso("Usuário " + usuario.nome() + " excluído.");
                carregar();
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir o usuário."));
            Tarefas.executar(tarefa);
        }

        /** Modal de criar ({@code existente} nulo) ou editar. */
        private void abrirFormulario(UsuarioResumo existente) {
            boolean novo = existente == null;
            TextField campoNome = new TextField(novo ? "" : existente.nome());
            TextField campoEmail = new TextField(novo ? "" : existente.email());
            campoEmail.setPromptText("nome@exemplo.com");
            Select<Papel> campoPapel = new Select<>("Selecione o tipo de acesso", Papel::rotulo);
            campoPapel.setItens(List.of(Papel.COMUM, Papel.ADMIN));
            campoPapel.setValue(novo ? Papel.COMUM : existente.papel());
            PasswordField campoSenha = new PasswordField();
            PasswordField campoConfirmacao = new PasswordField();

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(UsuarioForm.NOME, new CampoFormulario("Nome", campoNome));
            campos.put(UsuarioForm.EMAIL, new CampoFormulario("E-mail", campoEmail));
            campos.put(UsuarioForm.PAPEL, new CampoFormulario("Tipo de acesso", campoPapel));
            campos.put(UsuarioForm.SENHA, new CampoFormulario(
                    novo ? "Senha" : "Nova senha (deixe em branco para manter)", campoSenha));
            campos.put(UsuarioForm.CONFIRMACAO, new CampoFormulario(
                    novo ? "Confirme a senha" : "Confirme a nova senha", campoConfirmacao));
            campos.get(UsuarioForm.PAPEL).setAjuda("Administradores também podem cadastrar e excluir usuários.");
            campos.get(UsuarioForm.SENHA).setAjuda("Pelo menos " + UsuarioService.TAMANHO_MINIMO_SENHA + " caracteres.");

            VBox formulario = new VBox(16);
            formulario.getChildren().addAll(campos.values());

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrir(novo ? "Novo Usuário" : "Editar: " + existente.nome(),
                    novo ? "Cadastre quem vai usar o sistema." : null, formulario, cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                UUID id = novo ? null : existente.id();
                UsuarioForm form = new UsuarioForm(id, campoNome.getText(), campoEmail.getText(),
                        campoPapel.getValue(), campoSenha.getText(), campoConfirmacao.getText());
                Task<UsuarioResumo> tarefa = Tarefas.de(() -> service.salvar(form));
                tarefa.setOnSucceeded(ev -> {
                    UsuarioResumo salvo = tarefa.getValue();
                    sessao.atualizar(salvo);
                    modal.fechar();
                    Toast.sucesso(novo ? "Usuário " + salvo.nome() + " cadastrado." : "Alterações salvas.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar o usuário. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
        }
    }
}
