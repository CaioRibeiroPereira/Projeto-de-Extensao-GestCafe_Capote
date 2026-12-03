package br.com.gestcafe.desktop.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import br.com.gestcafe.core.safra.IndicadoresSafras;
import br.com.gestcafe.core.safra.SafraForm;
import br.com.gestcafe.core.safra.SafraResumo;
import br.com.gestcafe.core.safra.SafraService;
import br.com.gestcafe.core.safra.StatusSafra;
import br.com.gestcafe.core.terreno.VariedadeResumo;
import br.com.gestcafe.core.terreno.VariedadeService;
import br.com.gestcafe.desktop.GestCafeDesktopApplication;

/** Safras contra um PostgreSQL 16 de verdade (container descartável). */
@SpringBootTest(classes = GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class SafrasIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private SafraService safras;
    @Autowired
    private VariedadeService variedades;
    @Autowired
    private AuditoriaRepository auditoria;
    @Autowired
    private JdbcTemplate jdbc;

    private static final LocalDate HOJE = LocalDate.now();
    private static final int ANO = HOJE.getYear();

    @BeforeEach
    void limparBanco() {
        jdbc.execute("DELETE FROM auditoria");
        jdbc.execute("DELETE FROM safras");
        jdbc.execute("DELETE FROM terrenos");
        jdbc.execute("DELETE FROM variedades");
    }

    private static SafraForm nova(int ano, int meta, LocalDate inicio, LocalDate termino) {
        return new SafraForm(null, ano, meta, null, null, inicio, termino, null);
    }

    @Test
    void cadastraEditaEListaDaMaisRecenteParaAMaisAntiga() {
        VariedadeResumo catuai = variedades.adicionar("Catuaí");
        SafraResumo atual = safras.salvar(new SafraForm(null, ANO, 1200, catuai.id(), new BigDecimal("45.5"),
                HOJE.minusDays(10), HOJE.plusDays(60), "  Ano de chuva boa  "));
        safras.salvar(nova(ANO - 1, 1000, HOJE.minusYears(1), HOJE.minusYears(1).plusMonths(5)));

        assertThat(atual.status()).isEqualTo(StatusSafra.EM_ANDAMENTO);
        assertThat(atual.observacoes()).as("espaços das pontas removidos").isEqualTo("Ano de chuva boa");
        assertThat(atual.variedadeNome()).isEqualTo("Catuaí");

        safras.salvar(new SafraForm(atual.id(), ANO, 1300, null, null, HOJE.minusDays(10), null, " "));

        List<SafraResumo> lista = safras.painel().safras();
        assertThat(lista).extracting(SafraResumo::ano).containsExactly(ANO, ANO - 1);
        assertThat(lista.getFirst().metaSacas()).isEqualTo(1300);
        assertThat(lista.getFirst().observacoes()).as("observação em branco vira nula").isNull();
        assertThat(lista.get(1).status()).isEqualTo(StatusSafra.CONCLUIDA);
    }

    @Test
    void validaCamposComMensagensEmPortugues() {
        assertThatThrownBy(() -> safras.salvar(new SafraForm(null, 1999, 0, null, new BigDecimal("0"), null,
                null, "x".repeat(501))))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(SafraForm.ANO, "Use um ano entre 2000 e 2100.")
                        .containsEntry(SafraForm.META, "A meta precisa ser de pelo menos 1 saca.")
                        .containsEntry(SafraForm.AREA, "A área precisa ser maior que zero.")
                        .containsEntry(SafraForm.INICIO, "Informe a data de início.")
                        .containsEntry(SafraForm.OBSERVACOES, "Use no máximo 500 caracteres."));
    }

    @Test
    void terminoNaoPodeSerAntesDoInicio() {
        assertThatThrownBy(() -> safras.salvar(nova(ANO, 1000, HOJE, HOJE.minusDays(1))))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(SafraForm.PREVISAO, "A previsão de término não pode ser antes do início."));
    }

    @Test
    void umaSafraPorAnoMasReusavelDepoisDeExcluir() {
        SafraResumo primeira = safras.salvar(nova(ANO, 1000, HOJE, null));

        assertThatThrownBy(() -> safras.salvar(nova(ANO, 900, HOJE, null)))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsEntry(SafraForm.ANO, "Já existe uma safra de " + ANO + "."));

        safras.excluir(primeira.id());
        assertThat(safras.salvar(nova(ANO, 900, HOJE, null))).isNotNull();
        assertThat(jdbc.queryForObject("SELECT excluido FROM safras WHERE id = ?", Boolean.class, primeira.id()))
                .as("exclusão lógica: o registro continua no banco").isTrue();
    }

    @Test
    void painelComparaAMetaComASafraAnterior() {
        safras.salvar(nova(ANO, 1350, HOJE.minusDays(5), HOJE.plusDays(90)));
        safras.salvar(nova(ANO - 1, 1200, HOJE.minusYears(1), HOJE.minusMonths(6)));

        IndicadoresSafras kpis = safras.painel().indicadores();

        assertThat(kpis.atual()).hasValueSatisfying(s -> assertThat(s.ano()).isEqualTo(ANO));
        assertThat(kpis.variacaoMetaPct()).hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo("12.5"));
    }

    @Test
    void variedadeLigadaASafraNaoPodeSerExcluida() {
        VariedadeResumo catuai = variedades.adicionar("Catuaí");
        safras.salvar(new SafraForm(null, ANO, 1000, catuai.id(), null, HOJE, null, null));

        assertThatThrownBy(() -> variedades.excluir(catuai.id()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("está ligada a 1 safra");
    }

    @Test
    void registraAsAcoesNaAuditoria() {
        SafraResumo safra = safras.salvar(nova(ANO, 1000, HOJE, null));
        safras.salvar(new SafraForm(safra.id(), ANO, 1100, null, null, HOJE, null, null));
        safras.excluir(safra.id());

        List<Auditoria> historico = auditoria.findByEntidadeIdOrderByOcorridoEmAsc(safra.id());

        assertThat(historico).extracting(Auditoria::getAcao)
                .containsExactly(AcaoAuditoria.CRIOU, AcaoAuditoria.EDITOU, AcaoAuditoria.EXCLUIU);
        assertThat(historico.getFirst().getDescricao()).isEqualTo("Cadastrou a safra " + ANO);
    }
}
