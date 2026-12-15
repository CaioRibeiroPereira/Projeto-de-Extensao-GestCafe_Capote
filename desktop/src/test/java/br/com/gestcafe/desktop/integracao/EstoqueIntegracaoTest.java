package br.com.gestcafe.desktop.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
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
import br.com.gestcafe.core.dashboard.Alerta;
import br.com.gestcafe.core.dashboard.DashboardService;
import br.com.gestcafe.core.dashboard.DashboardService.PainelDashboard;
import br.com.gestcafe.core.estoque.ArmazemForm;
import br.com.gestcafe.core.estoque.ArmazemResumo;
import br.com.gestcafe.core.estoque.EstoqueService;
import br.com.gestcafe.core.estoque.EstoqueService.PainelEstoque;
import br.com.gestcafe.core.estoque.ItemEstoqueForm;
import br.com.gestcafe.core.estoque.ItemEstoqueResumo;
import br.com.gestcafe.core.estoque.MovimentacaoForm;
import br.com.gestcafe.core.estoque.MovimentacaoResumo;
import br.com.gestcafe.core.estoque.NivelEstoque;
import br.com.gestcafe.core.estoque.TipoMovimentacao;
import br.com.gestcafe.desktop.GestCafeDesktopApplication;

/** Estoque contra um PostgreSQL 16 de verdade (container descartável). */
@SpringBootTest(classes = GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class EstoqueIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private EstoqueService estoque;
    @Autowired
    private DashboardService dashboard;
    @Autowired
    private AuditoriaRepository auditoria;
    @Autowired
    private JdbcTemplate jdbc;

    private static final LocalDate HOJE = LocalDate.now();

    private UUID tulha;
    private UUID sede;
    private UUID bourbon;

    @BeforeEach
    void prepararBanco() {
        jdbc.execute("DELETE FROM auditoria");
        jdbc.execute("DELETE FROM movimentacoes_estoque");
        jdbc.execute("DELETE FROM itens_estoque");
        jdbc.execute("DELETE FROM armazens");
        tulha = estoque.salvarArmazem(new ArmazemForm(null, "Tulha", new BigDecimal("200")));
        sede = estoque.salvarArmazem(new ArmazemForm(null, "Armazém Sede", new BigDecimal("100")));
        bourbon = estoque.salvarItem(new ItemEstoqueForm(null, "Bourbon", new BigDecimal("300")));
    }

    private MovimentacaoResumo entrada(String sacas, LocalDate data) {
        return mover(TipoMovimentacao.ENTRADA, null, tulha, sacas, data);
    }

    private MovimentacaoResumo saida(String sacas, LocalDate data) {
        return mover(TipoMovimentacao.SAIDA, tulha, null, sacas, data);
    }

    private MovimentacaoResumo mover(TipoMovimentacao tipo, UUID origem, UUID destino, String sacas,
            LocalDate data) {
        return estoque.movimentar(new MovimentacaoForm(tipo, bourbon, origem, destino, new BigDecimal(sacas), data,
                null));
    }

    private static void comErro(ThrowingCallable acao, String campo, String mensagem) {
        assertThatThrownBy(acao).isInstanceOfSatisfying(ValidacaoException.class,
                e -> assertThat(e.getErros()).containsEntry(campo, mensagem));
    }

    @Test
    void saldoVemDasMovimentacoes() {
        entrada("150", HOJE.minusDays(3));
        mover(TipoMovimentacao.TRANSFERENCIA, tulha, sede, "40", HOJE.minusDays(1));
        saida("10.5", HOJE);

        PainelEstoque painel = estoque.painel();

        assertThat(painel.armazens()).extracting(ArmazemResumo::nome).containsExactly("Armazém Sede", "Tulha");
        assertThat(painel.armazens().get(0).ocupado()).isEqualByComparingTo("40");
        assertThat(painel.armazens().get(1).ocupado()).isEqualByComparingTo("99.5");
        ItemEstoqueResumo item = painel.itens().getFirst();
        assertThat(item.saldo()).isEqualByComparingTo("139.5");
        assertThat(item.nivel()).isEqualTo(NivelEstoque.NORMAL);
        assertThat(item.locais()).extracting(ItemEstoqueResumo.Local::armazemNome)
                .containsExactly("Armazém Sede", "Tulha");
        assertThat(painel.movimentacoes()).extracting(MovimentacaoResumo::tipo).containsExactly(
                TipoMovimentacao.SAIDA, TipoMovimentacao.TRANSFERENCIA, TipoMovimentacao.ENTRADA);
        assertThat(painel.indicadores().totalSacas()).isEqualByComparingTo("139.5");
        assertThat(painel.indicadores().ocupacaoPct()).hasValueSatisfying(p -> assertThat(p)
                .isEqualByComparingTo("46.5"));
    }

    @Test
    void naoSaiMaisDoQueExisteNemEntraMaisDoQueCabe() {
        comErro(() -> saida("1", HOJE), MovimentacaoForm.SACAS, "Não há Bourbon em Tulha.");
        entrada("50", HOJE);

        comErro(() -> saida("50.1", HOJE), MovimentacaoForm.SACAS, "Só há 50 sacas de Bourbon em Tulha.");
        comErro(() -> entrada("150.1", HOJE), MovimentacaoForm.SACAS, "O espaço livre em Tulha é de 150 sacas.");
        entrada("150", HOJE);
        comErro(() -> entrada("1", HOJE), MovimentacaoForm.SACAS, "Tulha está cheio.");
        comErro(() -> mover(TipoMovimentacao.TRANSFERENCIA, tulha, sede, "120", HOJE), MovimentacaoForm.SACAS,
                "O espaço livre em Armazém Sede é de 100 sacas.");
        saida("200", HOJE);
    }

    @Test
    void saidaComDataPassadaRespeitaOSaldoDaquelaData() {
        entrada("10", HOJE.minusDays(10));
        entrada("100", HOJE);

        comErro(() -> saida("11", HOJE.minusDays(5)), MovimentacaoForm.SACAS,
                "Só há 10 sacas de Bourbon em Tulha nessa data.");
        saida("10", HOJE.minusDays(5));
    }

    @Test
    void validaOsCamposDaMovimentacao() {
        assertThatThrownBy(() -> estoque.movimentar(new MovimentacaoForm(TipoMovimentacao.TRANSFERENCIA, null, null,
                null, BigDecimal.ZERO, HOJE.plusDays(1), null)))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(MovimentacaoForm.ITEM, "Escolha o café.")
                        .containsEntry(MovimentacaoForm.ORIGEM, "Escolha de qual armazém o café sai.")
                        .containsEntry(MovimentacaoForm.DESTINO, "Escolha para qual armazém o café vai.")
                        .containsEntry(MovimentacaoForm.SACAS, "As sacas precisam ser maiores que zero.")
                        .containsEntry(MovimentacaoForm.DATA, "A data não pode estar no futuro."));
        comErro(() -> mover(TipoMovimentacao.TRANSFERENCIA, tulha, tulha, "1", HOJE), MovimentacaoForm.DESTINO,
                "Escolha um armazém diferente do de saída.");
        comErro(() -> entrada("1.25", HOJE), MovimentacaoForm.SACAS, "Use no máximo uma casa depois da vírgula.");
    }

    @Test
    void entradaIgnoraOArmazemDeSaidaQueSobrouNoFormulario() {
        MovimentacaoResumo m = mover(TipoMovimentacao.ENTRADA, sede, tulha, "5", HOJE);

        assertThat(m.origemId()).isNull();
        assertThat(m.caminho()).isEqualTo("Tulha");
    }

    @Test
    void excluirMovimentacaoDesfazOSaldoSoSeContinuarValido() {
        MovimentacaoResumo primeira = entrada("100", HOJE.minusDays(2));
        MovimentacaoResumo venda = saida("80", HOJE.minusDays(1));

        assertThatThrownBy(() -> estoque.excluirMovimentacao(primeira.id()))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("já saiu de Tulha");
        estoque.excluirMovimentacao(venda.id());
        assertThat(estoque.painel().indicadores().totalSacas()).isEqualByComparingTo("100");

        MovimentacaoResumo outraVenda = saida("80", HOJE.minusDays(1));
        entrada("180", HOJE);
        assertThatThrownBy(() -> estoque.excluirMovimentacao(outraVenda.id()))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("não tem mais espaço");
    }

    @Test
    void nomesNaoRepetemECapacidadeNaoFicaMenorQueOGuardado() {
        comErro(() -> estoque.salvarArmazem(new ArmazemForm(null, " tulha ", BigDecimal.TEN)), ArmazemForm.NOME,
                "Já existe um armazém com este nome.");
        comErro(() -> estoque.salvarItem(new ItemEstoqueForm(null, "BOURBON", BigDecimal.TEN)),
                ItemEstoqueForm.NOME, "Já existe um café com este nome no estoque.");
        entrada("120", HOJE);
        comErro(() -> estoque.salvarArmazem(new ArmazemForm(tulha, "Tulha", new BigDecimal("119"))),
                ArmazemForm.CAPACIDADE,
                "O armazém já guarda 120 sacas. A capacidade não pode ser menor que isso.");
        estoque.salvarArmazem(new ArmazemForm(tulha, "Tulha Nova", new BigDecimal("120")));
        assertThat(estoque.painel().armazens()).extracting(ArmazemResumo::nome).contains("Tulha Nova");
    }

    @Test
    void armazemEItemComMovimentacaoNaoPodemSerExcluidos() {
        entrada("10", HOJE);

        assertThatThrownBy(() -> estoque.excluirArmazem(tulha)).isInstanceOf(RegraNegocioException.class)
                .hasMessage("Tulha tem 1 movimentação registrada e não pode ser excluído.");
        assertThatThrownBy(() -> estoque.excluirItem(bourbon)).isInstanceOf(RegraNegocioException.class);
        estoque.excluirArmazem(sede);
        assertThat(estoque.painel().armazens()).hasSize(1);
    }

    @Test
    void nomesNoLimiteCabemNaAuditoria() {
        String longo = "x".repeat(59);
        UUID a = estoque.salvarArmazem(new ArmazemForm(null, longo + "a", new BigDecimal("1000000")));
        UUID b = estoque.salvarArmazem(new ArmazemForm(null, longo + "b", new BigDecimal("1000000")));
        UUID cafe = estoque.salvarItem(new ItemEstoqueForm(null, longo + "c", BigDecimal.TEN));
        BigDecimal muito = new BigDecimal("999999.5");
        estoque.movimentar(new MovimentacaoForm(TipoMovimentacao.ENTRADA, cafe, null, a, muito, HOJE, null));

        MovimentacaoResumo m = estoque.movimentar(new MovimentacaoForm(TipoMovimentacao.TRANSFERENCIA, cafe, a, b,
                muito, HOJE, null));

        assertThat(auditoria.findByEntidadeIdOrderByOcorridoEmAsc(m.id())).hasSize(1);
    }

    @Test
    void registraAsAcoesNaAuditoria() {
        MovimentacaoResumo m = entrada("120", HOJE);
        estoque.excluirMovimentacao(m.id());

        List<Auditoria> historico = auditoria.findByEntidadeIdOrderByOcorridoEmAsc(m.id());

        assertThat(historico).extracting(Auditoria::getAcao)
                .containsExactly(AcaoAuditoria.CRIOU, AcaoAuditoria.EXCLUIU);
        assertThat(historico.getFirst().getDescricao())
                .isEqualTo("Registrou a entrada de 120 sacas de Bourbon em Tulha");
    }

    @Test
    void dashboardMostraOEstoqueEOsAlertas() {
        entrada("190", HOJE);
        saida("5", HOJE);
        estoque.salvarItem(new ItemEstoqueForm(bourbon, "Bourbon", new BigDecimal("1000")));

        PainelDashboard painel = dashboard.painel(HOJE.getYear(), null);

        assertThat(painel.estoque().totalSacas()).isEqualByComparingTo("185");
        assertThat(painel.alertas()).extracting(Alerta::titulo)
                .containsExactly("Estoque crítico", "Armazém quase cheio");
    }
}
