package br.com.gestcafe.desktop.ui.acesso;

import java.util.Optional;
import java.util.UUID;

import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.usuario.AutenticacaoService;
import br.com.gestcafe.core.usuario.UsuarioResumo;
import br.com.gestcafe.core.usuario.UsuarioService;
import br.com.gestcafe.desktop.sessao.PreferenciasLocais;
import br.com.gestcafe.desktop.sessao.Sessao;
import br.com.gestcafe.desktop.ui.componentes.Camadas;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.shell.AppShell;
import br.com.gestcafe.desktop.ui.shell.GuestLayout;
import br.com.gestcafe.desktop.ui.shell.Navegador;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Decide o que aparece ao abrir o sistema e faz as trocas de tela de acesso:
 * <pre>
 * banco sem usuários → Primeiro acesso ─┐
 * com usuários       → Login ───────────┴→ Sistema (menu + telas) ── Sair → Login
 * </pre>
 */
@Component
public class FluxoAcesso {

    private static final Logger log = LoggerFactory.getLogger(FluxoAcesso.class);

    private final Navegador navegador;
    private final UsuarioService usuarios;
    private final AutenticacaoService autenticacao;
    private final Sessao sessao;
    private final PreferenciasLocais preferencias;
    private final Environment ambiente;

    private Camadas camadas;
    private Rota rotaInicial = Rota.DASHBOARD;
    private AppShell shellAtual;

    public FluxoAcesso(Navegador navegador, UsuarioService usuarios, AutenticacaoService autenticacao,
            Sessao sessao, PreferenciasLocais preferencias, Environment ambiente) {
        this.navegador = navegador;
        this.usuarios = usuarios;
        this.autenticacao = autenticacao;
        this.sessao = sessao;
        this.preferencias = preferencias;
        this.ambiente = ambiente;
    }

    /** Tela mostrada por um instante enquanto o sistema verifica o banco. */
    public static Node telaCarregando() {
        Label texto = new Label("Carregando…");
        texto.getStyleClass().add("page-subtitle");
        return new GuestLayout(texto);
    }

    public void iniciar(Camadas camadasDaJanela, Rota rotaDepoisDoLogin) {
        this.camadas = camadasDaJanela;
        this.rotaInicial = rotaDepoisDoLogin;
        Task<Boolean> verificacao = Tarefas.de(usuarios::nenhumUsuarioCadastrado);
        verificacao.setOnSucceeded(e -> {
            if (verificacao.getValue()) {
                mostrarPrimeiroAcesso();
            } else if (!entrarAutomaticamenteEmDev()) {
                mostrarLogin();
            }
        });
        verificacao.setOnFailed(e -> {
            Erros.tratar(verificacao.getException(), "Não foi possível acessar os dados do sistema.");
            mostrarLogin();
        });
        Tarefas.executar(verificacao);
    }

    private void mostrarPrimeiroAcesso() {
        camadas.setConteudo(new TelaPrimeiroAcesso(autenticacao, this::entrou).criar());
    }

    private void mostrarLogin() {
        camadas.setConteudo(new TelaLogin(autenticacao, preferencias, this::entrou).criar());
    }

    private void entrou(UsuarioResumo usuario) {
        log.info("Sessão iniciada: {}", usuario.email());
        sessao.iniciar(usuario);
        shellAtual = new AppShell(navegador, sessao.usuarioProperty(), this::sair);
        camadas.setConteudo(shellAtual);
        shellAtual.iniciar(rotaInicial);
    }

    private void sair() {
        Optional<UUID> quemSaiu = sessao.id();
        sessao.encerrar();
        if (shellAtual != null) {
            shellAtual.descartar();
            shellAtual = null;
        }
        quemSaiu.ifPresent(id -> Tarefas.executar(Tarefas.de(() -> {
            autenticacao.sair(id);
            return null;
        })));
        mostrarLogin();
    }

    /**
     * Ferramenta SÓ do perfil dev (para prints e testes visuais):
     * {@code -Dgestcafe.dev.email=... -Dgestcafe.dev.senha=...} entra direto no sistema.
     */
    private boolean entrarAutomaticamenteEmDev() {
        String email = System.getProperty("gestcafe.dev.email");
        String senha = System.getProperty("gestcafe.dev.senha");
        if (!ambiente.matchesProfiles("dev") || email == null || senha == null) {
            return false;
        }
        Task<UsuarioResumo> login = Tarefas.de(() -> autenticacao.entrar(email, senha));
        login.setOnSucceeded(e -> entrou(login.getValue()));
        login.setOnFailed(e -> mostrarLogin());
        Tarefas.executar(login);
        return true;
    }
}
