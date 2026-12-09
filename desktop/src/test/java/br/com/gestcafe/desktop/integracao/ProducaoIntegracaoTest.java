package br.com.gestcafe.desktop.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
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
import br.com.gestcafe.core.auditoria.Auditoria;
import br.com.gestcafe.core.auditoria.AuditoriaRepository;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.ValidacaoException;
import br.com.gestcafe.core.producao.ColheitaForm;
import br.com.gestcafe.core.producao.ColheitaResumo;
import br.com.gestcafe.core.producao.EtapaProducao;
import br.com.gestcafe.core.producao.PontoMensal;
import br.com.gestcafe.core.producao.ProducaoAcumulada;
import br.com.gestcafe.core.producao.ProducaoService;
import br.com.gestcafe.core.producao.ProducaoService.GraficosSafras;
import br.com.gestcafe.core.producao.ProducaoService.PainelProducao;
import br.com.gestcafe.core.producao.RegistroForm;
import br.com.gestcafe.core.producao.RegistroResumo;
import br.com.gestcafe.core.producao.StatusColheita;
import br.com.gestcafe.core.safra.SafraForm;
import br.com.gestcafe.core.safra.SafraService;
import br.com.gestcafe.core.terreno.StatusTerreno;
import br.com.gestcafe.core.terreno.TerrenoForm;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.desktop.GestCafeDesktopApplication;

/** Colheitas e registros de produção contra um PostgreSQL 16 de verdade (container descartável). */
@SpringBootTest(classes = GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class ProducaoIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private ProducaoService producao;
    @Autowired
    private SafraService safras;
    @Autowired
    private TerrenoService terrenos;
    @Autowired
    private AuditoriaRepository auditoria;
    @Autowired
    private JdbcTemplate jdbc;

    private static final LocalDate HOJE = LocalDate.now();

    private UUID safra;
    private UUID talhao1;
    private UUID talhao2;

    @BeforeEach
    void prepararBanco() {
        jdbc.execute("DELETE FROM auditoria");
        jdbc.execute("DELETE FROM registros_producao");
        jdbc.execute("DELETE FROM colheitas");
        jdbc.execute("DELETE FROM safras");
        jdbc.execute("DELETE FROM terrenos");
        jdbc.execute("DELETE FROM variedades");
        safra = safras.salvar(new SafraForm(null, HOJE.getYear(), 2000, null, null, HOJE.minusMonths(3), null,
                null)).id();
        talhao1 = terrenos.salvar(new TerrenoForm(null, "Talhão 1", new BigDecimal("20"),
                StatusTerreno.EM_PRODUCAO, null, null, null)).id();
        talhao2 = terrenos.salvar(new TerrenoForm(null, "Talhão 2", new BigDecimal("15"),
                StatusTerreno.EM_PRODUCAO, null, null, null)).id();
    }

    private ColheitaResumo colheita(UUID terreno, int meta) {
        return producao.salvarColheita(new ColheitaForm(null, safra, terreno, meta, 8, HOJE.minusDays(30), null,
                StatusColheita.EM_ANDAMENTO));
    }

    private RegistroResumo registro(UUID colheita, LocalDate data, String sacas, String nota, EtapaProducao etapa) {
        return producao.salvarRegistro(new RegistroForm(null, colheita, data, new BigDecimal(sacas),
                nota == null ? null : new BigDecimal(nota), etapa));
    }

    @Test
    void registraProducaoESomaNaColheitaNaSafraENoTerreno() {
        ColheitaResumo c1 = colheita(talhao1, 1000);
        colheita(talhao2, 500);
        registro(c1.id(), HOJE.minusDays(5), "300", "90", EtapaProducao.ARMAZENADO);
        registro(c1.id(), HOJE.minusDays(1), "100", "82", EtapaProducao.SECAGEM);

        PainelProducao painel = producao.painel();
        ColheitaResumo atualizada = painel.colheitas().stream().filter(c -> c.id().equals(c1.id())).findFirst()
                .orElseThrow();

        assertThat(atualizada.producao().sacas()).isEqualByComparingTo("400");
        assertThat(atualizada.percentualMeta()).isEqualByComparingTo("40.0");
        assertThat(atualizada.producao().qualidadeMedia()).hasValueSatisfying(q -> assertThat(q)
                .isEqualByComparingTo("88.0"));
        assertThat(painel.registros()).extracting(RegistroResumo::data)
                .containsExactly(HOJE.minusDays(1), HOJE.minusDays(5));
        assertThat(painel.indicadores().colheitasAtivas()).isEqualTo(2);
        assertThat(painel.indicadores().emProcessamento()).isEqualByComparingTo("100");

        ProducaoAcumulada daSafra = producao.porSafra().get(safra);
        assertThat(daSafra.sacas()).isEqualByComparingTo("400");
        assertThat(producao.porTerreno().get(talhao1).ultimaData()).contains(HOJE.minusDays(1));
        assertThat(producao.porTerreno()).doesNotContainKey(talhao2);
    }

    @Test
    void seriesDosGraficosVemDosRegistros() {
        ColheitaResumo c1 = colheita(talhao1, 1000);
        registro(c1.id(), HOJE, "120", "86", EtapaProducao.COLHIDO);

        List<PontoMensal> meses = producao.painel().ultimosMeses();
        GraficosSafras graficos = producao.graficosSafras();

        assertThat(meses).hasSize(ProducaoService.MESES_GRAFICO);
        assertThat(meses.getLast().mes()).isEqualTo(YearMonth.from(HOJE));
        assertThat(meses.getLast().sacas()).isEqualByComparingTo("120");
        assertThat(graficos.atual()).hasValueSatisfying(s -> assertThat(s.id()).isEqualTo(safra));
        assertThat(graficos.comparacao()).singleElement().satisfies(p -> {
            assertThat(p.metaSacas()).isEqualTo(2000);
            assertThat(p.colhido()).isEqualByComparingTo("120");
        });
        assertThat(graficos.mensal().getLast().sacas()).isEqualByComparingTo("120");
    }

    @Test
    void umaColheitaPorTerrenoEmCadaSafra() {
        colheita(talhao1, 1000);

        assertThatThrownBy(() -> colheita(talhao1, 800))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(ColheitaForm.TERRENO,
                                "Já existe uma colheita de Talhão 1 na safra " + HOJE.getYear() + "."));
    }

    @Test
    void validaOsCamposDaColheita() {
        assertThatThrownBy(() -> producao.salvarColheita(new ColheitaForm(null, null, null, 0, -1, HOJE,
                HOJE.minusDays(1), null)))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(ColheitaForm.SAFRA, "Escolha a safra.")
                        .containsEntry(ColheitaForm.TERRENO, "Escolha o terreno.")
                        .containsEntry(ColheitaForm.META, "A meta precisa ser de pelo menos 1 saca.")
                        .containsEntry(ColheitaForm.EQUIPE, "A equipe não pode ser negativa.")
                        .containsEntry(ColheitaForm.STATUS, "Escolha o status.")
                        .containsEntry(ColheitaForm.PREVISAO, "A previsão de término não pode ser antes do início."));
    }

    @Test
    void registroNaoPodeSerNoFuturoNemAntesDoInicioDaColheita() {
        ColheitaResumo c1 = colheita(talhao1, 1000);

        assertThatThrownBy(() -> registro(c1.id(), HOJE.plusDays(1), "10", null, EtapaProducao.COLHIDO))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(RegistroForm.DATA, "A data não pode estar no futuro."));
        assertThatThrownBy(() -> registro(c1.id(), HOJE.minusDays(31), "10", null, EtapaProducao.COLHIDO))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsKey(RegistroForm.DATA));
        assertThatThrownBy(() -> registro(c1.id(), HOJE, "0", "101", EtapaProducao.COLHIDO))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(RegistroForm.SACAS, "As sacas precisam ser maiores que zero.")
                        .containsEntry(RegistroForm.QUALIDADE, "A nota SCA vai de 0 a 100."));
    }

    @Test
    void excluirAColheitaExcluiOsRegistrosDela() {
        ColheitaResumo c1 = colheita(talhao1, 1000);
        RegistroResumo r = registro(c1.id(), HOJE, "50", null, EtapaProducao.COLHIDO);

        producao.excluirColheita(c1.id());

        assertThat(producao.painel().colheitas()).isEmpty();
        assertThat(producao.painel().registros()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT excluido FROM registros_producao WHERE id = ?", Boolean.class,
                r.id())).as("exclusão lógica").isTrue();
        // Depois de excluir, o terreno pode ganhar uma nova colheita na mesma safra.
        assertThat(colheita(talhao1, 900)).isNotNull();
    }

    @Test
    void terrenoESafraComColheitaNaoPodemSerExcluidos() {
        colheita(talhao1, 1000);

        assertThatThrownBy(() -> terrenos.excluir(talhao1))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("tem 1 colheita registrada");
        assertThatThrownBy(() -> safras.excluir(safra))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("tem 1 colheita registrada");
        terrenos.excluir(talhao2);
    }

    @Test
    void registraAsAcoesNaAuditoria() {
        ColheitaResumo c1 = colheita(talhao1, 1000);
        RegistroResumo r = registro(c1.id(), HOJE, "120", null, EtapaProducao.COLHIDO);
        producao.salvarRegistro(new RegistroForm(r.id(), c1.id(), HOJE, new BigDecimal("120"),
                new BigDecimal("86.5"), EtapaProducao.SECAGEM));
        producao.excluirRegistro(r.id());

        List<Auditoria> historico = auditoria.findByEntidadeIdOrderByOcorridoEmAsc(r.id());

        assertThat(historico).extracting(Auditoria::getAcao)
                .containsExactly(AcaoAuditoria.CRIOU, AcaoAuditoria.EDITOU, AcaoAuditoria.EXCLUIU);
        assertThat(historico.getFirst().getDescricao())
                .isEqualTo("Registrou 120 sacas em Talhão 1 (safra " + HOJE.getYear() + ")");
    }
}
