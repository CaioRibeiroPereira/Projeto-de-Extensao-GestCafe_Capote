package br.com.gestcafe.core.safra;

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
import br.com.gestcafe.core.terreno.Variedade;
import br.com.gestcafe.core.terreno.VariedadeRepository;

/**
 * Regras do cadastro de safras.
 *
 * <ul>
 *   <li>Uma safra por ano (entre as não excluídas).</li>
 *   <li>Meta de pelo menos 1 saca; área (opcional) maior que zero.</li>
 *   <li>A previsão de término não pode ser antes do início.</li>
 *   <li>Safra com colheita registrada não pode ser excluída.</li>
 *   <li>Excluir é lógico, e toda alteração vai para a auditoria.</li>
 * </ul>
 */
@Service
@Transactional
public class SafraService {

    static final String ENTIDADE = "Safra";

    private final SafraRepository repositorio;
    private final VariedadeRepository variedades;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final ColheitaRepository colheitas;
    private final Clock relogio;

    public SafraService(SafraRepository repositorio, VariedadeRepository variedades, ColheitaRepository colheitas,
            Validacao validacao, AuditoriaService auditoria, ObjectProvider<Clock> relogio) {
        this.repositorio = repositorio;
        this.variedades = variedades;
        this.colheitas = colheitas;
        this.validacao = validacao;
        this.auditoria = auditoria;
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    /** Safras (mais recente primeiro) e os KPIs calculados a partir delas. */
    @Transactional(readOnly = true)
    public PainelSafras painel() {
        LocalDate hoje = LocalDate.now(relogio);
        List<SafraResumo> safras = repositorio.findByExcluidoFalseOrderByAnoDesc().stream()
                .map(s -> SafraResumo.de(s, hoje)).toList();
        return new PainelSafras(safras, IndicadoresSafras.calcular(safras));
    }

    /** Tudo o que a tela Safras mostra. */
    public record PainelSafras(List<SafraResumo> safras, IndicadoresSafras indicadores) {
    }

    /** Cria (id nulo) ou edita uma safra. */
    public SafraResumo salvar(SafraForm formDigitado) {
        SafraForm form = limpar(formDigitado);
        boolean nova = form.id() == null;
        Safra safra = nova ? null : buscar(form.id());

        Map<String, String> erros = validacao.verificar(form);
        if (!erros.containsKey(SafraForm.ANO) && anoEmUso(form.ano(), form.id())) {
            erros.put(SafraForm.ANO, "Já existe uma safra de " + form.ano() + ".");
        }
        if (form.inicio() != null && form.previsaoTermino() != null
                && form.previsaoTermino().isBefore(form.inicio())) {
            erros.put(SafraForm.PREVISAO, "A previsão de término não pode ser antes do início.");
        }
        Variedade variedade = null;
        if (form.variedadeId() != null) {
            variedade = variedades.findByIdAndExcluidoFalse(form.variedadeId()).orElse(null);
            if (variedade == null) {
                erros.put(SafraForm.VARIEDADE, "Esta variedade foi excluída. Escolha outra.");
            }
        }
        Validacao.exigirSemErros(erros);

        if (nova) {
            safra = new Safra(form.ano(), form.metaSacas(), form.inicio());
        } else {
            safra.setAno(form.ano());
            safra.setMetaSacas(form.metaSacas());
            safra.setInicio(form.inicio());
        }
        safra.setVariedade(variedade);
        safra.setAreaHa(form.areaHa());
        safra.setPrevisaoTermino(form.previsaoTermino());
        safra.setObservacoes(form.observacoes());
        repositorio.save(safra);

        auditoria.registrar(nova ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE, safra.getId(),
                (nova ? "Cadastrou a safra " : "Editou a safra ") + safra.getAno());
        return SafraResumo.de(safra, LocalDate.now(relogio));
    }

    /** Exclusão lógica. */
    public void excluir(UUID id) {
        Safra safra = buscar(id);
        long emColheitas = colheitas.countBySafraIdAndExcluidoFalse(id);
        if (emColheitas > 0) {
            throw new RegraNegocioException("A safra " + safra.getAno() + " tem "
                    + (emColheitas == 1 ? "1 colheita registrada" : emColheitas + " colheitas registradas")
                    + ". Exclua as colheitas na tela Produção antes de excluir a safra.");
        }
        safra.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE, id, "Excluiu a safra " + safra.getAno());
    }

    // ------------------------------------------------------------------ Interno

    private boolean anoEmUso(Integer ano, UUID id) {
        if (ano == null) {
            return false;
        }
        return id == null
                ? repositorio.existsByAnoAndExcluidoFalse(ano)
                : repositorio.existsByAnoAndExcluidoFalseAndIdNot(ano, id);
    }

    private Safra buscar(UUID id) {
        return repositorio.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Esta safra não existe mais. Atualize a lista."));
    }

    /** Observações: tira espaços das pontas; texto vazio vira nulo. */
    private static SafraForm limpar(SafraForm form) {
        String obs = form.observacoes() == null ? null : form.observacoes().strip();
        return new SafraForm(form.id(), form.ano(), form.metaSacas(), form.variedadeId(), form.areaHa(),
                form.inicio(), form.previsaoTermino(), obs == null || obs.isEmpty() ? null : obs);
    }
}
