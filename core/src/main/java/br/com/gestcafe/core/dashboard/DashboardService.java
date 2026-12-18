package br.com.gestcafe.core.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.Auditoria;
import br.com.gestcafe.core.auditoria.AuditoriaRepository;
import br.com.gestcafe.core.estoque.EstoqueService;
import br.com.gestcafe.core.estoque.EstoqueService.PainelEstoque;
import br.com.gestcafe.core.estoque.IndicadoresEstoque;
import br.com.gestcafe.core.insumo.InsumoService;
import br.com.gestcafe.core.producao.GraficosProducao;
import br.com.gestcafe.core.producao.PontoMensal;
import br.com.gestcafe.core.producao.ProducaoService;
import br.com.gestcafe.core.producao.ProducaoService.PainelProducao;
import br.com.gestcafe.core.producao.RegistroResumo;
import br.com.gestcafe.core.terreno.IndicadoresTerrenos.ProximaColheita;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.core.terreno.TerrenoService.PainelTerrenos;
import br.com.gestcafe.core.usuario.Usuario;
import br.com.gestcafe.core.usuario.UsuarioRepository;

/**
 * Junta o que o Dashboard mostra a partir do que JÁ existe: produção, terrenos, colheitas,
 * estoque, insumos e auditoria. Resultado financeiro, receita × despesa e clima entram quando
 * essas telas forem construídas (até lá a tela mostra "—", nunca número inventado).
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    /** Quantos anos o filtro de Ano oferece (o atual e os anteriores). */
    public static final int ANOS_NO_FILTRO = 20;
    /** Ações que não contam como "atividade" (entrar e sair do sistema). */
    private static final EnumSet<AcaoAuditoria> FORA_DAS_ATIVIDADES = EnumSet.of(AcaoAuditoria.ENTROU,
            AcaoAuditoria.SAIU);

    private final ProducaoService producao;
    private final TerrenoService terrenos;
    private final EstoqueService estoque;
    private final InsumoService insumos;
    private final AuditoriaRepository auditoria;
    private final UsuarioRepository usuarios;
    private final Clock relogio;

    public DashboardService(ProducaoService producao, TerrenoService terrenos, EstoqueService estoque,
            InsumoService insumos, AuditoriaRepository auditoria, UsuarioRepository usuarios,
            ObjectProvider<Clock> relogio) {
        this.producao = producao;
        this.terrenos = terrenos;
        this.estoque = estoque;
        this.insumos = insumos;
        this.auditoria = auditoria;
        this.usuarios = usuarios;
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    /**
     * Tudo o que o Dashboard mostra para o filtro escolhido.
     *
     * @param ano ano do filtro
     * @param mes mês do filtro (1 a 12) ou {@code null} para o ano inteiro
     */
    public PainelDashboard painel(int ano, Integer mes) {
        if (mes != null && (mes < 1 || mes > 12)) {
            throw new IllegalArgumentException("Mês inválido: " + mes);
        }
        LocalDate hoje = LocalDate.now(relogio);
        PainelProducao painelProducao = producao.painel();
        PainelTerrenos painelTerrenos = terrenos.painel();
        PainelEstoque painelEstoque = estoque.painel();
        List<RegistroResumo> registros = painelProducao.registros();

        BigDecimal total = somar(registros, ano, mes);
        BigDecimal anterior = somar(registros, ano - 1, mes);
        Optional<BigDecimal> variacao = anterior.signum() == 0 ? Optional.empty()
                : Optional.of(total.subtract(anterior).multiply(BigDecimal.valueOf(100))
                        .divide(anterior, 1, RoundingMode.HALF_UP));
        List<PontoMensal> porMes = GraficosProducao.ultimosMeses(registros, YearMonth.of(ano, 12), 12);

        return new PainelDashboard(total, variacao, porMes,
                painelTerrenos.indicadores().proximaColheita(),
                AlertasDashboard.gerar(painelTerrenos.terrenos(), painelProducao.colheitas(),
                        painelEstoque.itens(), painelEstoque.armazens(), insumos.painel().insumos(), hoje),
                atividades(), painelEstoque.indicadores());
    }

    /** Anos do filtro: do atual para trás, {@link #ANOS_NO_FILTRO} no total. */
    public List<Integer> anosDoFiltro() {
        int atual = LocalDate.now(relogio).getYear();
        return IntStream.range(0, ANOS_NO_FILTRO).map(i -> atual - i).boxed().toList();
    }

    /**
     * O que o Dashboard mostra.
     *
     * @param producaoTotal     sacas registradas no período do filtro
     * @param variacaoPct       comparação com o mesmo período do ano anterior, em % (vazio sem base)
     * @param producaoPorMes    os 12 meses do ano do filtro
     * @param proximaColheita   terreno com a próxima colheita marcada (não depende do filtro)
     * @param alertas           gerados a partir dos dados, do mais grave para o mais leve
     * @param atividades        últimas ações registradas na auditoria
     * @param estoque           o estoque de agora (não depende do filtro)
     */
    public record PainelDashboard(BigDecimal producaoTotal, Optional<BigDecimal> variacaoPct,
            List<PontoMensal> producaoPorMes, Optional<ProximaColheita> proximaColheita, List<Alerta> alertas,
            List<AtividadeRecente> atividades, IndicadoresEstoque estoque) {
    }

    // ------------------------------------------------------------------ Interno

    private static BigDecimal somar(List<RegistroResumo> registros, int ano, Integer mes) {
        return registros.stream()
                .filter(r -> r.data().getYear() == ano && (mes == null || r.data().getMonthValue() == mes))
                .map(RegistroResumo::sacas)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<AtividadeRecente> atividades() {
        List<Auditoria> ultimas = auditoria.findTop8ByExcluidoFalseAndAcaoNotInOrderByOcorridoEmDesc(
                FORA_DAS_ATIVIDADES);
        List<UUID> ids = ultimas.stream().map(Auditoria::getUsuarioId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, String> nomes = usuarios.findAllById(ids).stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNome));
        Function<UUID, String> nome = id -> id == null ? null : nomes.get(id);
        return ultimas.stream()
                .map(a -> new AtividadeRecente(a.getAcao(), a.getDescricao(), nome.apply(a.getUsuarioId()),
                        a.getOcorridoEm()))
                .toList();
    }
}
