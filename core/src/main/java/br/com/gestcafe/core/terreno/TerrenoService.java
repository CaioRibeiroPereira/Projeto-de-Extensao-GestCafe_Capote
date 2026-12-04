package br.com.gestcafe.core.terreno;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.Validacao;
import br.com.gestcafe.core.producao.ColheitaRepository;

/**
 * Regras do cadastro de terrenos.
 *
 * <ul>
 *   <li>Nome único (sem diferenciar maiúsculas) entre os terrenos ativos.</li>
 *   <li>Área maior que zero; produtividade entre 0 e 150 sacas/ha (opcional).</li>
 *   <li>A próxima colheita não pode ser uma data passada (só é conferida quando a data muda,
 *       para não travar a edição de um terreno antigo).</li>
 *   <li>Terreno com colheita registrada não pode ser excluído.</li>
 *   <li>Excluir é lógico, e toda alteração vai para a auditoria.</li>
 * </ul>
 */
@Service
@Transactional
public class TerrenoService {

    static final String ENTIDADE = "Terreno";

    private final TerrenoRepository repositorio;
    private final VariedadeRepository variedades;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final ColheitaRepository colheitas;
    private final Clock relogio;

    public TerrenoService(TerrenoRepository repositorio, VariedadeRepository variedades,
            ColheitaRepository colheitas, Validacao validacao, AuditoriaService auditoria,
            ObjectProvider<Clock> relogio) {
        this.repositorio = repositorio;
        this.variedades = variedades;
        this.colheitas = colheitas;
        this.validacao = validacao;
        this.auditoria = auditoria;
        // Nos testes dá para trocar o relógio; no app vale o relógio do computador.
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    @Transactional(readOnly = true)
    public List<TerrenoResumo> listar() {
        return repositorio.findByExcluidoFalseOrderByNomeAsc().stream().map(TerrenoResumo::de).toList();
    }

    /** Terrenos e os KPIs calculados a partir deles, numa consulta só. */
    @Transactional(readOnly = true)
    public PainelTerrenos painel() {
        List<TerrenoResumo> terrenos = listar();
        return new PainelTerrenos(terrenos, IndicadoresTerrenos.calcular(terrenos, LocalDate.now(relogio)));
    }

    /** Tudo o que a tela Terrenos mostra. */
    public record PainelTerrenos(List<TerrenoResumo> terrenos, IndicadoresTerrenos indicadores) {
    }

    /** Cria (id nulo) ou edita um terreno. */
    public TerrenoResumo salvar(TerrenoForm formDigitado) {
        TerrenoForm form = limpar(formDigitado);
        boolean novo = form.id() == null;
        Terreno terreno = novo ? null : buscar(form.id());

        Map<String, String> erros = validacao.verificar(form);
        if (!erros.containsKey(TerrenoForm.NOME) && nomeEmUso(form.nome(), form.id())) {
            erros.put(TerrenoForm.NOME, "Já existe um terreno com este nome.");
        }
        LocalDate data = form.proximaColheita();
        boolean dataMudou = novo || !Objects.equals(data, terreno.getProximaColheita());
        if (data != null && dataMudou && data.isBefore(LocalDate.now(relogio))) {
            erros.put(TerrenoForm.PROXIMA_COLHEITA, "A próxima colheita não pode ser uma data que já passou.");
        }
        Variedade variedade = null;
        if (form.variedadeId() != null) {
            variedade = variedades.findByIdAndExcluidoFalse(form.variedadeId()).orElse(null);
            if (variedade == null) {
                erros.put(TerrenoForm.VARIEDADE, "Esta variedade foi excluída. Escolha outra.");
            }
        }
        Validacao.exigirSemErros(erros);

        if (novo) {
            terreno = new Terreno(form.nome(), form.areaHa(), form.status());
        } else {
            terreno.setNome(form.nome());
            terreno.setAreaHa(form.areaHa());
            terreno.setStatus(form.status());
        }
        terreno.setVariedade(variedade);
        terreno.setProdutividade(form.produtividade());
        terreno.setProximaColheita(data);
        repositorio.save(terreno);

        auditoria.registrar(novo ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE, terreno.getId(),
                (novo ? "Cadastrou o terreno " : "Editou o terreno ") + terreno.getNome());
        return TerrenoResumo.de(terreno);
    }

    /** Exclusão lógica. */
    public void excluir(UUID id) {
        Terreno terreno = buscar(id);
        long emColheitas = colheitas.countByTerrenoIdAndExcluidoFalse(id);
        if (emColheitas > 0) {
            throw new RegraNegocioException("O terreno " + terreno.getNome() + " tem "
                    + (emColheitas == 1 ? "1 colheita registrada" : emColheitas + " colheitas registradas")
                    + ". Exclua as colheitas na tela Produção antes de excluir o terreno.");
        }
        terreno.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE, id, "Excluiu o terreno " + terreno.getNome());
    }

    // ------------------------------------------------------------------ Interno

    private boolean nomeEmUso(String nome, UUID id) {
        return id == null
                ? repositorio.existsByNomeIgnoreCaseAndExcluidoFalse(nome)
                : repositorio.existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(nome, id);
    }

    private Terreno buscar(UUID id) {
        return repositorio.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este terreno não existe mais. Atualize a lista."));
    }

    /** Tira espaços sobrando (comum ao copiar e colar) antes de validar. */
    static String limparNome(String nome) {
        return nome == null ? "" : nome.trim().replaceAll("\\s+", " ");
    }

    private static TerrenoForm limpar(TerrenoForm form) {
        return new TerrenoForm(form.id(), limparNome(form.nome()), form.areaHa(), form.status(),
                form.variedadeId(), form.produtividade(), form.proximaColheita());
    }
}
