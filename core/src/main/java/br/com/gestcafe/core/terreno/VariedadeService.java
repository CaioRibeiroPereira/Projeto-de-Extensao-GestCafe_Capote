package br.com.gestcafe.core.terreno;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.Validacao;
import br.com.gestcafe.core.safra.SafraRepository;

/**
 * Cadastro simples de variedades de café: listar, adicionar e excluir.
 * Não deixa excluir uma variedade que ainda está plantada em algum terreno ou ligada a uma safra.
 */
@Service
@Transactional
public class VariedadeService {

    public static final String CAMPO_NOME = "nome";
    public static final int TAMANHO_MAXIMO_NOME = 80;
    static final String ENTIDADE = "Variedade";

    private final VariedadeRepository repositorio;
    private final TerrenoRepository terrenos;
    private final SafraRepository safras;
    private final AuditoriaService auditoria;

    public VariedadeService(VariedadeRepository repositorio, TerrenoRepository terrenos, SafraRepository safras,
            AuditoriaService auditoria) {
        this.repositorio = repositorio;
        this.terrenos = terrenos;
        this.safras = safras;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<VariedadeResumo> listar() {
        return repositorio.findByExcluidoFalseOrderByNomeAsc().stream()
                .map(v -> new VariedadeResumo(v.getId(), v.getNome(),
                        terrenos.countByVariedadeIdAndExcluidoFalse(v.getId())))
                .toList();
    }

    public VariedadeResumo adicionar(String nomeDigitado) {
        String nome = TerrenoService.limparNome(nomeDigitado);
        Map<String, String> erros = new LinkedHashMap<>();
        if (nome.isEmpty()) {
            erros.put(CAMPO_NOME, "Informe o nome da variedade.");
        } else if (nome.length() > TAMANHO_MAXIMO_NOME) {
            erros.put(CAMPO_NOME, "Use no máximo " + TAMANHO_MAXIMO_NOME + " caracteres.");
        } else if (repositorio.existsByNomeIgnoreCaseAndExcluidoFalse(nome)) {
            erros.put(CAMPO_NOME, "Esta variedade já está cadastrada.");
        }
        Validacao.exigirSemErros(erros);

        Variedade variedade = repositorio.save(new Variedade(nome));
        auditoria.registrar(AcaoAuditoria.CRIOU, ENTIDADE, variedade.getId(), "Cadastrou a variedade " + nome);
        return new VariedadeResumo(variedade.getId(), nome, 0);
    }

    public void excluir(UUID id) {
        Variedade variedade = buscar(id);
        long emUso = terrenos.countByVariedadeIdAndExcluidoFalse(id);
        if (emUso > 0) {
            throw new RegraNegocioException("A variedade " + variedade.getNome() + " está plantada em "
                    + (emUso == 1 ? "1 terreno" : emUso + " terrenos")
                    + ". Troque a variedade desses terrenos antes de excluir.");
        }
        long emSafras = safras.countByVariedadeIdAndExcluidoFalse(id);
        if (emSafras > 0) {
            throw new RegraNegocioException("A variedade " + variedade.getNome() + " está ligada a "
                    + (emSafras == 1 ? "1 safra" : emSafras + " safras")
                    + ". Troque a variedade dessas safras antes de excluir.");
        }
        variedade.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE, id, "Excluiu a variedade " + variedade.getNome());
    }

    Variedade buscar(UUID id) {
        return repositorio.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Esta variedade não existe mais. Atualize a lista."));
    }
}
