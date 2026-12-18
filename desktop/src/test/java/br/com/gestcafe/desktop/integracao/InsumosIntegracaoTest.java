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

import br.com.gestcafe.core.auditoria.Auditoria;
import br.com.gestcafe.core.auditoria.AuditoriaRepository;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.ValidacaoException;
import br.com.gestcafe.core.dashboard.Alerta;
import br.com.gestcafe.core.dashboard.DashboardService;
import br.com.gestcafe.core.estoque.EstoqueService;
import br.com.gestcafe.core.estoque.ItemEstoqueForm;
import br.com.gestcafe.core.financeiro.CategoriaTransacao;
import br.com.gestcafe.core.financeiro.TipoTransacao;
import br.com.gestcafe.core.financeiro.TransacaoRepository;
import br.com.gestcafe.core.insumo.CategoriaInsumo;
import br.com.gestcafe.core.insumo.CompraForm;
import br.com.gestcafe.core.insumo.CompraResumo;
import br.com.gestcafe.core.insumo.InsumoForm;
import br.com.gestcafe.core.insumo.InsumoResumo;
import br.com.gestcafe.core.insumo.InsumoService;
import br.com.gestcafe.core.insumo.UnidadeInsumo;
import br.com.gestcafe.core.insumo.UsoForm;
import br.com.gestcafe.core.insumo.UsoResumo;
import br.com.gestcafe.core.reposicao.AlvoReposicao;
import br.com.gestcafe.core.reposicao.ReposicaoService;
import br.com.gestcafe.core.reposicao.SolicitacaoForm;
import br.com.gestcafe.core.reposicao.SolicitacaoResumo;
import br.com.gestcafe.core.terreno.StatusTerreno;
import br.com.gestcafe.core.terreno.TerrenoForm;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.desktop.GestCafeDesktopApplication;

/** Insumos e pedidos de reposição contra um PostgreSQL 16 de verdade (container descartável). */
@SpringBootTest(classes = GestCafeDesktopApplication.class)
@ActiveProfiles("teste")
@Testcontainers
class InsumosIntegracaoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.15-alpine");

    @Autowired
    private InsumoService insumos;
    @Autowired
    private ReposicaoService reposicao;
    @Autowired
    private EstoqueService estoque;
    @Autowired
    private TerrenoService terrenos;
    @Autowired
    private TransacaoRepository transacoes;
    @Autowired
    private DashboardService dashboard;
    @Autowired
    private AuditoriaRepository auditoria;
    @Autowired
    private JdbcTemplate jdbc;

    private static final LocalDate HOJE = LocalDate.now();

    private UUID npk;

    @BeforeEach
    void prepararBanco() {
        for (String tabela : List.of("auditoria", "solicitacoes_reposicao", "usos_insumo", "compras_insumo",
                "transacoes", "insumos", "movimentacoes_estoque", "itens_estoque", "terrenos")) {
            jdbc.execute("DELETE FROM " + tabela);
        }
        npk = insumos.salvar(form(null, "NPK 20-05-20", "100", "1000"));
    }

    private static InsumoForm form(UUID id, String nome, String minimo, String maximo) {
        return new InsumoForm(id, nome, CategoriaInsumo.FERTILIZANTE, "Cooperativa", UnidadeInsumo.KG,
                new BigDecimal(minimo), new BigDecimal(maximo), null);
    }

    private CompraResumo comprar(String quantidade, String preco, LocalDate data) {
        return insumos.comprar(new CompraForm(npk, data, new BigDecimal(quantidade),
                preco == null ? null : new BigDecimal(preco), null, preco != null));
    }

    private UsoResumo usar(String quantidade, LocalDate data) {
        return insumos.usar(new UsoForm(npk, null, data, new BigDecimal(quantidade), null));
    }

    private InsumoResumo npk() {
        return insumos.painel().insumos().stream().filter(i -> i.id().equals(npk)).findFirst().orElseThrow();
    }

    private static void comErro(ThrowingCallable acao, String campo, String mensagem) {
        assertThatThrownBy(acao).isInstanceOfSatisfying(ValidacaoException.class,
                e -> assertThat(e.getErros()).containsEntry(campo, mensagem));
    }

    @Test
    void compraAumentaOSaldoAtualizaOPrecoELancaADespesa() {
        comprar("500", "4.50", HOJE.minusDays(5));

        assertThat(npk().saldo()).isEqualByComparingTo("500");
        assertThat(npk().preco()).isEqualByComparingTo("4.50");
        assertThat(npk().ultimaCompra()).isEqualTo(HOJE.minusDays(5));
        assertThat(npk().valorEmEstoque()).isEqualByComparingTo("2250.00");
        assertThat(transacoes.findByExcluidoFalseOrderByDataDescCriadoEmDesc()).singleElement().satisfies(t -> {
            assertThat(t.getTipo()).isEqualTo(TipoTransacao.DESPESA);
            assertThat(t.getCategoria()).isEqualTo(CategoriaTransacao.INSUMOS);
            assertThat(t.getValor()).isEqualByComparingTo("2250.00");
            assertThat(t.getData()).isEqualTo(HOJE.minusDays(5));
            assertThat(t.getDescricao()).isEqualTo("Compra de 500 kg de NPK 20-05-20");
        });
    }

    @Test
    void entradaDoQueJaEstavaNaFazendaNaoGeraDespesa() {
        CompraResumo entrada = comprar("80", null, HOJE);

        assertThat(entrada.comDespesa()).isFalse();
        assertThat(npk().saldo()).isEqualByComparingTo("80");
        assertThat(npk().preco()).isNull();
        assertThat(transacoes.findByExcluidoFalseOrderByDataDescCriadoEmDesc()).isEmpty();
        comErro(() -> insumos.comprar(new CompraForm(npk, HOJE, BigDecimal.TEN, null, null, true)),
                CompraForm.PRECO, "Informe o preço pago.");
        comErro(() -> insumos.comprar(new CompraForm(npk, HOJE, new BigDecimal("0.01"), new BigDecimal("0.01"), null,
                true)), CompraForm.PRECO, "O total da compra dá menos de 1 centavo.");
    }

    @Test
    void compraAntigaNaoMudaOPrecoEExcluirVoltaAoAnterior() {
        comprar("10", "5", HOJE.minusDays(10));
        CompraResumo nova = comprar("10", "6", HOJE);
        comprar("10", "4", HOJE.minusDays(20));
        assertThat(npk().preco()).isEqualByComparingTo("6");

        insumos.excluirCompra(nova.id());

        assertThat(npk().preco()).isEqualByComparingTo("5");
        assertThat(npk().saldo()).isEqualByComparingTo("20");
        assertThat(transacoes.findByExcluidoFalseOrderByDataDescCriadoEmDesc()).as("a despesa sai junto").hasSize(2);
    }

    @Test
    void naoUsaMaisDoQueExisteNemEmDataPassada() {
        comErro(() -> usar("1", HOJE), UsoForm.QUANTIDADE, "Não há NPK 20-05-20.");
        comprar("10", "5", HOJE.minusDays(10));
        comprar("100", "5", HOJE);

        comErro(() -> usar("110.01", HOJE), UsoForm.QUANTIDADE, "Só há 110 kg de NPK 20-05-20.");
        comErro(() -> usar("11", HOJE.minusDays(5)), UsoForm.QUANTIDADE,
                "Só há 10 kg de NPK 20-05-20 nessa data.");
        comErro(() -> usar("1", HOJE.plusDays(1)), UsoForm.DATA, "A data não pode estar no futuro.");
        usar("110", HOJE);
        assertThat(npk().saldo()).isEqualByComparingTo("0");
    }

    @Test
    void usoGuardaTerrenoECustoDaqueleMomento() {
        UUID talhao = terrenos.salvar(new TerrenoForm(null, "Talhão 1", new BigDecimal("10"),
                StatusTerreno.EM_PRODUCAO, null, null, null)).id();
        comprar("100", "5", HOJE);
        UsoResumo uso = insumos.usar(new UsoForm(npk, talhao, HOJE, new BigDecimal("30"), " adubação "));
        comprar("10", "8", HOJE);

        assertThat(insumos.painel().usos()).singleElement().satisfies(u -> {
            assertThat(u.terrenoNome()).isEqualTo("Talhão 1");
            assertThat(u.valor()).as("o preço novo não muda o custo já registrado").isEqualByComparingTo("150");
            assertThat(u.observacao()).isEqualTo("adubação");
        });
        assertThat(insumos.painel().indicadores().valorUsadoMes()).isEqualByComparingTo("150");
        assertThat(auditoria.findByEntidadeIdOrderByOcorridoEmAsc(uso.id())).extracting(Auditoria::getDescricao)
                .containsExactly("Registrou o uso de 30 kg de NPK 20-05-20 em Talhão 1");

        insumos.excluirUso(uso.id());
        assertThat(npk().saldo()).isEqualByComparingTo("110");
    }

    @Test
    void compraJaUsadaNaoPodeSerExcluida() {
        CompraResumo compra = comprar("50", "5", HOJE.minusDays(3));
        usar("20", HOJE);

        assertThatThrownBy(() -> insumos.excluirCompra(compra.id())).isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já foi usada");
        assertThat(transacoes.findByExcluidoFalseOrderByDataDescCriadoEmDesc()).hasSize(1);
    }

    @Test
    void validaOCadastro() {
        comErro(() -> insumos.salvar(form(null, " npk 20-05-20 ", "1", "2")), InsumoForm.NOME,
                "Já existe um insumo com este nome.");
        comErro(() -> insumos.salvar(form(null, "Ureia", "10", "10")), InsumoForm.MAXIMO,
                "O máximo precisa ser maior que o mínimo.");
        comprar("1", "5", HOJE);
        comErro(() -> insumos.salvar(new InsumoForm(npk, "NPK", CategoriaInsumo.FERTILIZANTE, null,
                UnidadeInsumo.SACO, BigDecimal.ONE, BigDecimal.TEN, null)), InsumoForm.UNIDADE,
                "Este insumo já tem compras ou usos em kg. A unidade não pode mudar.");
        assertThatThrownBy(() -> insumos.excluir(npk)).isInstanceOf(RegraNegocioException.class);
        UUID semUso = insumos.salvar(form(null, "Ureia", "1", "10"));
        insumos.excluir(semUso);
        assertThat(insumos.painel().insumos()).hasSize(1);
    }

    @Test
    void dashboardAvisaInsumoAbaixoDoMinimo() {
        assertThat(dashboard.painel(HOJE.getYear(), null).alertas()).as("nunca comprado não avisa").isEmpty();
        comprar("90", "5", HOJE);

        assertThat(dashboard.painel(HOJE.getYear(), null).alertas()).singleElement().satisfies(a -> {
            assertThat(a.nivel()).isEqualTo(Alerta.Nivel.ATENCAO);
            assertThat(a.descricao()).isEqualTo("NPK 20-05-20 está com 90 kg; o mínimo é 100 kg.");
        });
    }

    @Test
    void pedidoDeReposicaoFicaPendenteAteSerAtendido() {
        SolicitacaoResumo pedido = reposicao.solicitar(new SolicitacaoForm(AlvoReposicao.INSUMO, npk,
                new BigDecimal("900"), null));

        assertThat(reposicao.pendentes(AlvoReposicao.INSUMO)).singleElement().satisfies(s -> {
            assertThat(s.id()).isEqualTo(pedido.id());
            assertThat(s.nome()).isEqualTo("NPK 20-05-20");
            assertThat(s.quantidade()).isEqualByComparingTo("900");
            assertThat(s.pedidaEm()).isEqualTo(HOJE);
        });
        assertThat(reposicao.pendentes(AlvoReposicao.CAFE)).isEmpty();
        assertThatThrownBy(() -> reposicao.solicitar(new SolicitacaoForm(AlvoReposicao.INSUMO, npk, BigDecimal.ONE,
                null))).isInstanceOf(RegraNegocioException.class).hasMessageContaining("Já existe um pedido");

        reposicao.atender(pedido.id());

        assertThat(reposicao.pendentes(AlvoReposicao.INSUMO)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT status FROM solicitacoes_reposicao WHERE id = ?", String.class,
                pedido.id())).isEqualTo("ATENDIDA");
        assertThat(npk().saldo()).as("o pedido não mexe no saldo").isEqualByComparingTo("0");
        assertThatThrownBy(() -> reposicao.cancelar(pedido.id())).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void cafeTambemPodeTerPedidoESomeSeForExcluido() {
        UUID cafe = estoque.salvarItem(new ItemEstoqueForm(null, "Bourbon", new BigDecimal("300")));
        comErro(() -> reposicao.solicitar(new SolicitacaoForm(AlvoReposicao.CAFE, cafe, new BigDecimal("1.25"),
                null)), SolicitacaoForm.QUANTIDADE, "Use no máximo uma casa depois da vírgula.");
        SolicitacaoResumo primeiro = reposicao.solicitar(new SolicitacaoForm(AlvoReposicao.CAFE, cafe,
                BigDecimal.ONE, null));
        assertThat(primeiro.unidade()).isEqualTo("saca");
        reposicao.cancelar(primeiro.id());
        reposicao.solicitar(new SolicitacaoForm(AlvoReposicao.CAFE, cafe, BigDecimal.TEN, null));

        estoque.excluirItem(cafe);

        assertThat(reposicao.pendentes(AlvoReposicao.CAFE)).isEmpty();
    }
}
