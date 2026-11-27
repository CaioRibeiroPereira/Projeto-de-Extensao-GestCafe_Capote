package br.com.gestcafe.desktop.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import br.com.gestcafe.core.terreno.IndicadoresTerrenos;
import br.com.gestcafe.core.terreno.StatusTerreno;
import br.com.gestcafe.core.terreno.TerrenoForm;
import br.com.gestcafe.core.terreno.TerrenoResumo;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.core.terreno.VariedadeResumo;
import br.com.gestcafe.core.terreno.VariedadeService;

/** Terrenos e variedades contra um PostgreSQL 16 de verdade (container descartável). */
@SpringBootTest(classes = br.com.gestcafe.desktop.GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class TerrenosIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private TerrenoService terrenos;
    @Autowired
    private VariedadeService variedades;
    @Autowired
    private AuditoriaRepository auditoria;
    @Autowired
    private JdbcTemplate jdbc;

    private static final LocalDate HOJE = LocalDate.now();

    @BeforeEach
    void limparBanco() {
        jdbc.execute("DELETE FROM auditoria");
        jdbc.execute("DELETE FROM terrenos");
        jdbc.execute("DELETE FROM variedades");
    }

    private static TerrenoForm novo(String nome, String area, StatusTerreno status, UUID variedade) {
        return new TerrenoForm(null, nome, new BigDecimal(area), status, variedade, null, null);
    }

    @Test
    void cadastraEditaELista() {
        VariedadeResumo catuai = variedades.adicionar("Catuaí Vermelho");
        TerrenoResumo serra = terrenos.salvar(new TerrenoForm(null, "  Talhão   da Serra ", new BigDecimal("12.5"),
                StatusTerreno.EM_PRODUCAO, catuai.id(), new BigDecimal("32.4"), HOJE.plusDays(30)));

        assertThat(serra.nome()).as("espaços sobrando são removidos").isEqualTo("Talhão da Serra");
        assertThat(serra.variedadeNome()).isEqualTo("Catuaí Vermelho");

        terrenos.salvar(new TerrenoForm(serra.id(), "Talhão da Serra", new BigDecimal("13"),
                StatusTerreno.PRE_COLHEITA, null, null, null));

        List<TerrenoResumo> lista = terrenos.listar();
        assertThat(lista).hasSize(1);
        assertThat(lista.getFirst().areaHa()).isEqualByComparingTo("13");
        assertThat(lista.getFirst().status()).isEqualTo(StatusTerreno.PRE_COLHEITA);
        assertThat(lista.getFirst().variedadeId()).isNull();
    }

    @Test
    void validaCamposComMensagensEmPortugues() {
        assertThatThrownBy(() -> terrenos.salvar(new TerrenoForm(null, " ", new BigDecimal("0"), null, null,
                new BigDecimal("200"), HOJE.minusDays(1))))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(TerrenoForm.NOME, "Informe o nome do terreno.")
                        .containsEntry(TerrenoForm.AREA, "A área precisa ser maior que zero.")
                        .containsEntry(TerrenoForm.STATUS, "Escolha o status.")
                        .containsEntry(TerrenoForm.PRODUTIVIDADE,
                                "Confira o valor: mais de 150 sacas/ha não é realista.")
                        .containsEntry(TerrenoForm.PROXIMA_COLHEITA,
                                "A próxima colheita não pode ser uma data que já passou."));
    }

    @Test
    void nomeUnicoSemDiferenciarMaiusculasMasReusavelDepoisDeExcluir() {
        TerrenoResumo serra = terrenos.salvar(novo("Serra", "5", StatusTerreno.EM_PRODUCAO, null));

        assertThatThrownBy(() -> terrenos.salvar(novo("SERRA", "3", StatusTerreno.EM_PRODUCAO, null)))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(TerrenoForm.NOME, "Já existe um terreno com este nome."));

        terrenos.excluir(serra.id());
        assertThat(terrenos.salvar(novo("Serra", "3", StatusTerreno.EM_PRODUCAO, null))).isNotNull();
        assertThat(jdbc.queryForObject("SELECT excluido FROM terrenos WHERE id = ?", Boolean.class, serra.id()))
                .as("exclusão lógica: o registro continua no banco").isTrue();
    }

    @Test
    void edicaoNaoTravaPorDataAntigaQueNaoMudou() {
        TerrenoResumo serra = terrenos.salvar(novo("Serra", "5", StatusTerreno.EM_PRODUCAO, null));
        jdbc.update("UPDATE terrenos SET proxima_colheita = ? WHERE id = ?", HOJE.minusDays(10), serra.id());

        TerrenoResumo editado = terrenos.salvar(new TerrenoForm(serra.id(), "Serra Alta", new BigDecimal("5"),
                StatusTerreno.EM_PRODUCAO, null, null, HOJE.minusDays(10)));

        assertThat(editado.nome()).isEqualTo("Serra Alta");
    }

    @Test
    void variedadeUnicaENaoPodeSerExcluidaSeEstiverPlantada() {
        VariedadeResumo catuai = variedades.adicionar("Catuaí");
        assertThatThrownBy(() -> variedades.adicionar(" catuaí "))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(VariedadeService.CAMPO_NOME, "Esta variedade já está cadastrada."));

        TerrenoResumo serra = terrenos.salvar(novo("Serra", "5", StatusTerreno.EM_PRODUCAO, catuai.id()));
        assertThat(variedades.listar()).extracting(VariedadeResumo::terrenos).containsExactly(1L);
        assertThatThrownBy(() -> variedades.excluir(catuai.id()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("está plantada em 1 terreno");

        terrenos.excluir(serra.id());
        variedades.excluir(catuai.id());
        assertThat(variedades.listar()).isEmpty();
    }

    @Test
    void painelCalculaOsKpisComOsDadosDoBanco() {
        VariedadeResumo catuai = variedades.adicionar("Catuaí");
        terrenos.salvar(novo("Serra", "12.5", StatusTerreno.EM_PRODUCAO, catuai.id()));
        terrenos.salvar(new TerrenoForm(null, "Baixada", new BigDecimal("7.5"), StatusTerreno.PRE_COLHEITA,
                catuai.id(), null, HOJE.plusDays(5)));

        IndicadoresTerrenos kpis = terrenos.painel().indicadores();

        assertThat(kpis.areaTotalHa()).isEqualByComparingTo("20");
        assertThat(kpis.emProducao()).isEqualTo(1);
        assertThat(kpis.variedades()).isEqualTo(1);
        assertThat(kpis.proximaColheita()).hasValueSatisfying(p -> {
            assertThat(p.terreno()).isEqualTo("Baixada");
            assertThat(p.diasFaltando()).isEqualTo(5);
        });
    }

    @Test
    void registraAsAcoesNaAuditoria() {
        TerrenoResumo serra = terrenos.salvar(novo("Serra", "5", StatusTerreno.EM_PRODUCAO, null));
        terrenos.salvar(new TerrenoForm(serra.id(), "Serra", new BigDecimal("6"), StatusTerreno.EM_PRODUCAO,
                null, null, null));
        terrenos.excluir(serra.id());

        List<Auditoria> historico = auditoria.findByEntidadeIdOrderByOcorridoEmAsc(serra.id());

        assertThat(historico).extracting(Auditoria::getAcao)
                .containsExactly(AcaoAuditoria.CRIOU, AcaoAuditoria.EDITOU, AcaoAuditoria.EXCLUIU);
        assertThat(historico.getFirst().getDescricao()).isEqualTo("Cadastrou o terreno Serra");
    }
}
