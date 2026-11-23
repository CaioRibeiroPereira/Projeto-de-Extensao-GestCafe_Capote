package br.com.gestcafe.desktop.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.Auditoria;
import br.com.gestcafe.core.auditoria.AuditoriaRepository;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.ValidacaoException;
import br.com.gestcafe.core.usuario.AutenticacaoService;
import br.com.gestcafe.core.usuario.AutenticacaoService.PrimeiroAcesso;
import br.com.gestcafe.core.usuario.Papel;
import br.com.gestcafe.core.usuario.UsuarioForm;
import br.com.gestcafe.core.usuario.UsuarioResumo;
import br.com.gestcafe.core.usuario.UsuarioService;
import br.com.gestcafe.desktop.GestCafeDesktopApplication;
import br.com.gestcafe.desktop.sessao.Sessao;

/**
 * Testes com um PostgreSQL 16 de verdade, criado num container descartável
 * (as migrations do Flyway rodam nele). Precisa do Docker ligado.
 */
@SpringBootTest(classes = GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class UsuariosIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private UsuarioService usuarios;
    @Autowired
    private AutenticacaoService autenticacao;
    @Autowired
    private AuditoriaRepository auditoria;
    @Autowired
    private Sessao sessao;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void limparBanco() {
        jdbc.execute("DELETE FROM auditoria");
        jdbc.execute("DELETE FROM usuarios");
        sessao.encerrar();
    }

    private static UsuarioForm novo(String nome, String email, Papel papel, String senha) {
        return new UsuarioForm(null, nome, email, papel, senha, senha);
    }

    /** Faz o primeiro acesso e deixa o administrador logado. */
    private PrimeiroAcesso entrarComoAdmin() {
        PrimeiroAcesso criado = autenticacao.criarPrimeiroAdministrador(
                novo("Maria Souza", "maria@fazenda.com", Papel.ADMIN, "cafe123"));
        sessao.iniciar(criado.usuario());
        return criado;
    }

    // ------------------------------------------------------------------ Primeiro acesso e login

    @Test
    void primeiroAcessoCriaAdministradorComSenhaCriptografadaECodigo() {
        assertThat(usuarios.nenhumUsuarioCadastrado()).isTrue();

        PrimeiroAcesso criado = autenticacao.criarPrimeiroAdministrador(
                novo("Maria Souza", "  MARIA@Fazenda.com ", Papel.COMUM, "cafe123"));

        assertThat(criado.usuario().papel()).as("o primeiro usuário é sempre administrador").isEqualTo(Papel.ADMIN);
        assertThat(criado.usuario().email()).isEqualTo("maria@fazenda.com");
        assertThat(criado.codigoRecuperacao()).matches("[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}");
        String hash = jdbc.queryForObject("SELECT senha_hash FROM usuarios", String.class);
        assertThat(hash).doesNotContain("cafe123").startsWith("$2a$");
        assertThat(usuarios.nenhumUsuarioCadastrado()).isFalse();
    }

    @Test
    void primeiroAcessoSoPodeSerFeitoUmaVez() {
        entrarComoAdmin();
        sessao.encerrar();

        assertThatThrownBy(() -> autenticacao.criarPrimeiroAdministrador(
                novo("Intruso", "intruso@x.com", Papel.ADMIN, "123456")))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void loginConfereSenhaEIgnoraMaiusculasNoEmail() {
        entrarComoAdmin();

        UsuarioResumo logado = autenticacao.entrar("Maria@FAZENDA.com", "cafe123");

        assertThat(logado.nome()).isEqualTo("Maria Souza");
        assertThatThrownBy(() -> autenticacao.entrar("maria@fazenda.com", "errada"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("E-mail ou senha incorretos.");
        assertThatThrownBy(() -> autenticacao.entrar("ninguem@fazenda.com", "cafe123"))
                .hasMessage("E-mail ou senha incorretos.");
    }

    @Test
    void recuperaSenhaComCodigoEGeraCodigoNovo() {
        String codigo = entrarComoAdmin().codigoRecuperacao();

        String novoCodigo = autenticacao.redefinirSenhaComCodigo(
                "maria@fazenda.com", codigo.toLowerCase().replace("-", " "), "novaSenha", "novaSenha");

        assertThat(autenticacao.entrar("maria@fazenda.com", "novaSenha")).isNotNull();
        assertThat(novoCodigo).isNotEqualTo(codigo);
        assertThatThrownBy(() -> autenticacao.redefinirSenhaComCodigo(
                "maria@fazenda.com", codigo, "outraSenha", "outraSenha"))
                .as("o código antigo deixa de valer")
                .isInstanceOf(ValidacaoException.class);
    }

    // ------------------------------------------------------------------ Cadastro de usuários

    @Test
    void validaCamposComMensagensEmPortugues() {
        entrarComoAdmin();

        assertThatThrownBy(() -> usuarios.salvar(new UsuarioForm(null, " ", "email-ruim", null, "123", "321")))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry("nome", "Informe o nome.")
                        .containsEntry("email", "Digite um e-mail válido, como nome@exemplo.com.")
                        .containsEntry("papel", "Escolha o tipo de acesso.")
                        .containsEntry("senha", "A senha precisa ter pelo menos 6 caracteres.")
                        .containsEntry("confirmacaoSenha",
                                "As senhas não conferem. Digite a mesma senha duas vezes."));
    }

    @Test
    void naoAceitaEmailRepetidoMasPermiteReusarDeUsuarioExcluido() {
        entrarComoAdmin();
        UsuarioResumo joao = usuarios.salvar(novo("João", "joao@fazenda.com", Papel.COMUM, "123456"));

        assertThatThrownBy(() -> usuarios.salvar(novo("Outro João", "JOAO@fazenda.com", Papel.COMUM, "123456")))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKey("email"));

        usuarios.excluir(joao.id());
        assertThat(usuarios.salvar(novo("João de novo", "joao@fazenda.com", Papel.COMUM, "123456"))).isNotNull();
    }

    @Test
    void edicaoComSenhaEmBrancoMantemASenhaAtual() {
        entrarComoAdmin();
        UsuarioResumo joao = usuarios.salvar(novo("João", "joao@fazenda.com", Papel.COMUM, "123456"));

        usuarios.salvar(new UsuarioForm(joao.id(), "João Pedro", "joao@fazenda.com", Papel.COMUM, "", ""));

        assertThat(autenticacao.entrar("joao@fazenda.com", "123456").nome()).isEqualTo("João Pedro");
    }

    @Test
    void exclusaoELogicaENaoApareceNaLista() {
        entrarComoAdmin();
        UsuarioResumo joao = usuarios.salvar(novo("João", "joao@fazenda.com", Papel.COMUM, "123456"));

        usuarios.excluir(joao.id());

        assertThat(usuarios.listar()).extracting(UsuarioResumo::nome).containsExactly("Maria Souza");
        assertThat(jdbc.queryForObject("SELECT excluido FROM usuarios WHERE id = ?", Boolean.class, joao.id()))
                .as("o registro continua no banco, marcado como excluído").isTrue();
    }

    @Test
    void ninguemExcluiASiMesmoEMantemPeloMenosUmAdministrador() {
        UsuarioResumo maria = entrarComoAdmin().usuario();

        assertThatThrownBy(() -> usuarios.excluir(maria.id()))
                .hasMessage("Você não pode excluir o próprio usuário.");
        assertThatThrownBy(() -> usuarios.salvar(
                new UsuarioForm(maria.id(), "Maria Souza", "maria@fazenda.com", Papel.COMUM, "", "")))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsEntry("papel", "É preciso ter pelo menos um administrador."));
    }

    @Test
    void usuarioComumNaoGerenciaUsuarios() {
        entrarComoAdmin();
        UsuarioResumo joao = usuarios.salvar(novo("João", "joao@fazenda.com", Papel.COMUM, "123456"));
        sessao.iniciar(joao);

        assertThatThrownBy(() -> usuarios.salvar(novo("Ana", "ana@fazenda.com", Papel.COMUM, "123456")))
                .hasMessage("Somente administradores podem gerenciar usuários.");
    }

    @Test
    void registraAsAcoesNaAuditoria() {
        UsuarioResumo maria = entrarComoAdmin().usuario();
        UsuarioResumo joao = usuarios.salvar(novo("João", "joao@fazenda.com", Papel.COMUM, "123456"));
        usuarios.excluir(joao.id());

        List<Auditoria> historico = auditoria.findByEntidadeIdOrderByOcorridoEmAsc(joao.id());

        assertThat(historico).extracting(Auditoria::getAcao)
                .containsExactly(AcaoAuditoria.CRIOU, AcaoAuditoria.EXCLUIU);
        assertThat(historico).extracting(Auditoria::getUsuarioId).containsOnly(maria.id());
        assertThat(historico.getFirst().getDescricao()).isEqualTo("Cadastrou o usuário João");
    }
}
