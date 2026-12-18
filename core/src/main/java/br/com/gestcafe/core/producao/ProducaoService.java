package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.NumeroBr;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.Validacao;
import br.com.gestcafe.core.safra.IndicadoresSafras;
import br.com.gestcafe.core.safra.Safra;
import br.com.gestcafe.core.safra.SafraRepository;
import br.com.gestcafe.core.safra.SafraResumo;
import br.com.gestcafe.core.terreno.Terreno;
import br.com.gestcafe.core.terreno.TerrenoRepository;

/**
 * Regras de colheitas e registros de produção.
 *
 * <ul>
 *   <li>Cada terreno tem no máximo uma colheita por safra.</li>
 *   <li>A previsão de término da colheita não pode ser antes do início.</li>
 *   <li>Um registro não pode ter data no futuro nem antes do início da colheita.</li>
 *   <li>Excluir é lógico; excluir uma colheita exclui também os registros dela.</li>
 *   <li>Toda alteração vai para a auditoria.</li>
 * </ul>
 */
@Service
@Transactional
public class ProducaoService {

    static final String ENTIDADE_COLHEITA = "Colheita";
    static final String ENTIDADE_REGISTRO = "RegistroProducao";
    /** Quantos meses os gráficos da tela Produção mostram. */
    public static final int MESES_GRAFICO = 6;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ColheitaRepository colheitas;
    private final RegistroProducaoRepository registros;
    private final SafraRepository safras;
    private final TerrenoRepository terrenos;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final Clock relogio;

    public ProducaoService(ColheitaRepository colheitas, RegistroProducaoRepository registros,
            SafraRepository safras, TerrenoRepository terrenos, Validacao validacao, AuditoriaService auditoria,
            ObjectProvider<Clock> relogio) {
        this.colheitas = colheitas;
        this.registros = registros;
        this.safras = safras;
        this.terrenos = terrenos;
        this.validacao = validacao;
        this.auditoria = auditoria;
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    // ------------------------------------------------------------------ Consultas

    /**
     * Tudo o que a tela Produção mostra: colheitas (ativas primeiro), todos os registros
     * (mais recente primeiro) e os KPIs.
     */
    @Transactional(readOnly = true)
    public PainelProducao painel() {
        List<RegistroResumo> lista = todosOsRegistros();
        Map<UUID, List<RegistroResumo>> porColheita = lista.stream()
                .collect(Collectors.groupingBy(RegistroResumo::colheitaId));
        List<ColheitaResumo> resumo = colheitas.findByExcluidoFalseOrderByInicioDesc().stream()
                .map(c -> ColheitaResumo.de(c, ProducaoAcumulada.de(porColheita.getOrDefault(c.getId(), List.of()))))
                .sorted(Comparator.comparing((ColheitaResumo c) -> !c.status().ativa()))
                .toList();
        LocalDate hoje = LocalDate.now(relogio);
        return new PainelProducao(resumo, lista, IndicadoresProducao.calcular(resumo, lista, hoje),
                GraficosProducao.ultimosMeses(lista, YearMonth.from(hoje), MESES_GRAFICO));
    }

    /**
     * Tudo o que a tela Produção mostra.
     *
     * @param ultimosMeses sacas e qualidade dos últimos {@link #MESES_GRAFICO} meses (para os gráficos)
     */
    public record PainelProducao(List<ColheitaResumo> colheitas, List<RegistroResumo> registros,
            IndicadoresProducao indicadores, List<PontoMensal> ultimosMeses) {
    }

    /** Séries dos gráficos da tela Safras. */
    @Transactional(readOnly = true)
    public GraficosSafras graficosSafras() {
        LocalDate hoje = LocalDate.now(relogio);
        List<SafraResumo> lista = safras.findByExcluidoFalseOrderByAnoDesc().stream()
                .map(s -> SafraResumo.de(s, hoje)).toList();
        List<RegistroResumo> todos = todosOsRegistros();
        Map<UUID, ProducaoAcumulada> porSafra = todos.stream().collect(Collectors.groupingBy(
                RegistroResumo::safraId, Collectors.collectingAndThen(Collectors.toList(), ProducaoAcumulada::de)));
        Optional<SafraResumo> atual = IndicadoresSafras.calcular(lista).atual();
        return new GraficosSafras(GraficosProducao.comparacao(lista, porSafra, hoje), atual,
                atual.map(s -> GraficosProducao.daSafra(todos, s, hoje)).orElse(List.of()));
    }

    /**
     * Séries da tela Safras.
     *
     * @param comparacao  meta, colhido e qualidade das safras mais recentes (da mais antiga para a mais nova)
     * @param atual       a safra do gráfico mensal (a mesma do KPI "Safra Atual")
     * @param mensal      sacas mês a mês da safra atual
     */
    public record GraficosSafras(List<PontoSafra> comparacao, Optional<SafraResumo> atual,
            List<PontoMensal> mensal) {
    }

    /** Produção somada de cada safra (chave = id da safra). Safras sem registro ficam de fora. */
    @Transactional(readOnly = true)
    public Map<UUID, ProducaoAcumulada> porSafra() {
        return agrupar(RegistroResumo::safraId);
    }

    /** Produção somada de cada terreno (chave = id do terreno), com a data da última colheita. */
    @Transactional(readOnly = true)
    public Map<UUID, ProducaoAcumulada> porTerreno() {
        return agrupar(RegistroResumo::terrenoId);
    }

    // ------------------------------------------------------------------ Colheitas

    /** Cria (id nulo) ou edita uma colheita. */
    public ColheitaResumo salvarColheita(ColheitaForm form) {
        boolean nova = form.id() == null;
        Colheita colheita = nova ? null : buscarColheita(form.id());

        Map<String, String> erros = validacao.verificar(form);
        Safra safra = null;
        if (form.safraId() != null) {
            safra = safras.findByIdAndExcluidoFalse(form.safraId()).orElse(null);
            if (safra == null) {
                erros.put(ColheitaForm.SAFRA, "Esta safra foi excluída. Escolha outra.");
            }
        }
        Terreno terreno = null;
        if (form.terrenoId() != null) {
            terreno = terrenos.findByIdAndExcluidoFalse(form.terrenoId()).orElse(null);
            if (terreno == null) {
                erros.put(ColheitaForm.TERRENO, "Este terreno foi excluído. Escolha outro.");
            }
        }
        if (safra != null && terreno != null && jaTemColheita(safra.getId(), terreno.getId(), form.id())) {
            erros.put(ColheitaForm.TERRENO,
                    "Já existe uma colheita de " + terreno.getNome() + " na safra " + safra.getAno() + ".");
        }
        if (form.inicio() != null && form.previsaoTermino() != null
                && form.previsaoTermino().isBefore(form.inicio())) {
            erros.put(ColheitaForm.PREVISAO, "A previsão de término não pode ser antes do início.");
        }
        Validacao.exigirSemErros(erros);

        if (nova) {
            colheita = new Colheita(safra, terreno, form.metaSacas(), form.inicio(), form.status());
        } else {
            colheita.setSafra(safra);
            colheita.setTerreno(terreno);
            colheita.setMetaSacas(form.metaSacas());
            colheita.setInicio(form.inicio());
            colheita.setStatus(form.status());
        }
        colheita.setEquipe(form.equipe());
        colheita.setPrevisaoTermino(form.previsaoTermino());
        colheitas.save(colheita);

        auditoria.registrar(nova ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE_COLHEITA, colheita.getId(),
                (nova ? "Cadastrou a colheita de " : "Editou a colheita de ") + nomeColheita(colheita));
        List<RegistroResumo> dela = registros.findByColheitaIdAndExcluidoFalse(colheita.getId()).stream()
                .map(RegistroResumo::de).toList();
        return ColheitaResumo.de(colheita, ProducaoAcumulada.de(dela));
    }

    /** Exclusão lógica da colheita e dos registros dela. */
    public void excluirColheita(UUID id) {
        Colheita colheita = buscarColheita(id);
        List<RegistroProducao> dela = registros.findByColheitaIdAndExcluidoFalse(id);
        dela.forEach(RegistroProducao::excluir);
        colheita.excluir();
        String extra = dela.isEmpty() ? "" : dela.size() == 1 ? " e 1 registro de produção"
                : " e " + dela.size() + " registros de produção";
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_COLHEITA, id,
                "Excluiu a colheita de " + nomeColheita(colheita) + extra);
    }

    // ------------------------------------------------------------------ Registros

    /** Cria (id nulo) ou edita um registro de produção. */
    public RegistroResumo salvarRegistro(RegistroForm form) {
        boolean novo = form.id() == null;
        RegistroProducao registro = novo ? null : buscarRegistro(form.id());

        Map<String, String> erros = validacao.verificar(form);
        Colheita colheita = null;
        if (form.colheitaId() != null) {
            colheita = colheitas.findByIdAndExcluidoFalse(form.colheitaId()).orElse(null);
            if (colheita == null) {
                erros.put(RegistroForm.COLHEITA, "Esta colheita foi excluída. Escolha outra.");
            }
        }
        if (form.data() != null) {
            if (form.data().isAfter(LocalDate.now(relogio))) {
                erros.put(RegistroForm.DATA, "A data não pode estar no futuro.");
            } else if (colheita != null && form.data().isBefore(colheita.getInicio())) {
                erros.put(RegistroForm.DATA,
                        "A colheita deste terreno começou em " + DATA.format(colheita.getInicio()) + ".");
            }
        }
        Validacao.exigirSemErros(erros);

        if (novo) {
            registro = new RegistroProducao(colheita, form.data(), form.sacas(), form.etapa());
        } else {
            registro.setColheita(colheita);
            registro.setData(form.data());
            registro.setSacas(form.sacas());
            registro.setEtapa(form.etapa());
        }
        registro.setQualidadeSca(form.qualidadeSca());
        registros.save(registro);

        auditoria.registrar(novo ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE_REGISTRO, registro.getId(),
                (novo ? "Registrou " : "Editou o registro de ") + sacas(registro.getSacas()) + " em "
                        + nomeColheita(colheita));
        return RegistroResumo.de(registro);
    }

    /** Exclusão lógica de um registro. */
    public void excluirRegistro(UUID id) {
        RegistroProducao registro = buscarRegistro(id);
        registro.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_REGISTRO, id, "Excluiu o registro de "
                + sacas(registro.getSacas()) + " em " + nomeColheita(registro.getColheita()));
    }

    // ------------------------------------------------------------------ Interno

    private List<RegistroResumo> todosOsRegistros() {
        return registros.findByExcluidoFalseOrderByDataDescCriadoEmDesc().stream().map(RegistroResumo::de).toList();
    }

    private Map<UUID, ProducaoAcumulada> agrupar(Function<RegistroResumo, UUID> chave) {
        return todosOsRegistros().stream().collect(Collectors.groupingBy(chave,
                Collectors.collectingAndThen(Collectors.toList(), ProducaoAcumulada::de)));
    }

    private boolean jaTemColheita(UUID safraId, UUID terrenoId, UUID id) {
        return id == null
                ? colheitas.existsBySafraIdAndTerrenoIdAndExcluidoFalse(safraId, terrenoId)
                : colheitas.existsBySafraIdAndTerrenoIdAndExcluidoFalseAndIdNot(safraId, terrenoId, id);
    }

    private Colheita buscarColheita(UUID id) {
        return colheitas.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Esta colheita não existe mais. Atualize a lista."));
    }

    private RegistroProducao buscarRegistro(UUID id) {
        return registros.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este registro não existe mais. Atualize a lista."));
    }

    private static String nomeColheita(Colheita colheita) {
        return colheita.getTerreno().getNome() + " (safra " + colheita.getSafra().getAno() + ")";
    }

    private static String sacas(BigDecimal valor) {
        String numero = NumeroBr.texto(valor);
        return numero + (valor.compareTo(BigDecimal.ONE) == 0 ? " saca" : " sacas");
    }
}
