package br.com.gestcafe.desktop.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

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
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.dashboard.AtividadeRecente;
import br.com.gestcafe.core.dashboard.DashboardService;
import br.com.gestcafe.core.dashboard.DashboardService.PainelDashboard;
import br.com.gestcafe.core.producao.ColheitaForm;
import br.com.gestcafe.core.producao.EtapaProducao;
import br.com.gestcafe.core.producao.ProducaoService;
import br.com.gestcafe.core.producao.RegistroForm;
import br.com.gestcafe.core.producao.StatusColheita;
import br.com.gestcafe.core.safra.SafraForm;
import br.com.gestcafe.core.safra.SafraService;
import br.com.gestcafe.core.terreno.StatusTerreno;
import br.com.gestcafe.core.terreno.TerrenoForm;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.desktop.GestCafeDesktopApplication;

/** Dashboard contra um PostgreSQL 16 de verdade (container descartável). */
@SpringBootTest(classes = GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class DashboardIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private DashboardService dashboard;
    @Autowired
    private ProducaoService producao;
    @Autowired
    private SafraService safras;
    @Autowired
    private TerrenoService terrenos;
    @Autowired
    private AuditoriaService auditoria;
    @Autowired
    private JdbcTemplate jdbc;

    private static final LocalDate HOJE = LocalDate.now();

    private UUID colheita;

    @BeforeEach
    void prepararBanco() {
        jdbc.execute("DELETE FROM auditoria");
        jdbc.execute("DELETE FROM registros_producao");
        jdbc.execute("DELETE FROM colheitas");
        jdbc.execute("DELETE FROM safras");
        jdbc.execute("DELETE FROM terrenos");
        jdbc.execute("DELETE FROM variedades");
        UUID safra = safras.salvar(new SafraForm(null, HOJE.getYear(), 1000, null, null,
                HOJE.withDayOfYear(1), null, null)).id();
        UUID terreno = terrenos.salvar(new TerrenoForm(null, "Talhão 1", new BigDecimal("10"),
                StatusTerreno.EM_PRODUCAO, null, null, HOJE.plusDays(5))).id();
        colheita = producao.salvarColheita(new ColheitaForm(null, safra, terreno, 500, null, HOJE.withDayOfYear(1),
                HOJE.minusDays(1), StatusColheita.EM_ANDAMENTO)).id();
    }

    @Test
    void somaAProducaoDoPeriodoEscolhido() {
        producao.salvarRegistro(new RegistroForm(null, colheita, HOJE, new BigDecimal("80"), null,
                EtapaProducao.COLHIDO));
        producao.salvarRegistro(new RegistroForm(null, colheita, HOJE.withDayOfYear(1), new BigDecimal("20"), null,
                EtapaProducao.ARMAZENADO));

        PainelDashboard ano = dashboard.painel(HOJE.getYear(), null);
        PainelDashboard mes = dashboard.painel(HOJE.getYear(), HOJE.getMonthValue());
        PainelDashboard anoPassado = dashboard.painel(HOJE.getYear() - 1, null);

        assertThat(ano.producaoTotal()).isEqualByComparingTo("100");
        assertThat(ano.producaoPorMes()).hasSize(12);
        assertThat(mes.producaoTotal()).isEqualByComparingTo(HOJE.getMonthValue() == 1 ? "100" : "80");
        assertThat(anoPassado.producaoTotal()).isEqualByComparingTo("0");
        assertThat(ano.variacaoPct()).as("sem produção no ano anterior não há comparação").isEmpty();
    }

    @Test
    void geraAlertasDosDadosEProximaColheita() {
        PainelDashboard painel = dashboard.painel(HOJE.getYear(), null);

        assertThat(painel.alertas()).extracting(a -> a.titulo())
                .containsExactly("Colheita atrasada", "Colheita próxima");
        assertThat(painel.proximaColheita()).hasValueSatisfying(p -> assertThat(p.terreno()).isEqualTo("Talhão 1"));
    }

    @Test
    void atividadesRecentesVemDaAuditoriaSemEntrarESair() {
        auditoria.registrar(null, AcaoAuditoria.ENTROU, "Usuario", UUID.randomUUID(), "Entrou no sistema");

        PainelDashboard painel = dashboard.painel(HOJE.getYear(), null);

        assertThat(painel.atividades()).extracting(AtividadeRecente::descricao)
                .first().isEqualTo("Cadastrou a colheita de Talhão 1 (safra " + HOJE.getYear() + ")");
        assertThat(painel.atividades()).extracting(AtividadeRecente::acao).doesNotContain(AcaoAuditoria.ENTROU);
    }

    @Test
    void mesInvalidoEhRecusado() {
        assertThatThrownBy(() -> dashboard.painel(HOJE.getYear(), 13)).isInstanceOf(IllegalArgumentException.class);
    }
}
