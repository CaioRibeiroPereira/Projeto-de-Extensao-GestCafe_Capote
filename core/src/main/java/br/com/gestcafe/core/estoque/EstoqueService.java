package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.NumeroBr;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.Validacao;

/**
 * Regras do estoque de café (tudo em sacas de 60 kg).
 *
 * <ul>
 *   <li>O saldo é sempre a soma das movimentações; ninguém digita o total.</li>
 *   <li>Não sai mais café do que existe no armazém, nem na data informada nem depois dela.</li>
 *   <li>Não entra mais café do que cabe no armazém.</li>
 *   <li>Excluir uma movimentação só é permitido se os saldos continuarem válidos.</li>
 *   <li>Armazém e item com movimentação não podem ser excluídos.</li>
 *   <li>Excluir é lógico e toda alteração vai para a auditoria.</li>
 * </ul>
 */
@Service
@Transactional
public class EstoqueService {

    static final String ENTIDADE_ARMAZEM = "Armazem";
    static final String ENTIDADE_ITEM = "ItemEstoque";
    static final String ENTIDADE_MOVIMENTACAO = "MovimentacaoEstoque";

    private final ArmazemRepository armazens;
    private final ItemEstoqueRepository itens;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final Clock relogio;

    public EstoqueService(ArmazemRepository armazens, ItemEstoqueRepository itens,
            MovimentacaoEstoqueRepository movimentacoes, Validacao validacao, AuditoriaService auditoria,
            ObjectProvider<Clock> relogio) {
        this.armazens = armazens;
        this.itens = itens;
        this.movimentacoes = movimentacoes;
        this.validacao = validacao;
        this.auditoria = auditoria;
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    // ------------------------------------------------------------------ Consultas

    /** Tudo o que a tela Estoque mostra. */
    @Transactional(readOnly = true)
    public PainelEstoque painel() {
        List<MovimentacaoResumo> historico = historico();
        SaldosEstoque saldos = new SaldosEstoque(historico);
        List<Armazem> listaArmazens = armazens.findByExcluidoFalseOrderByNomeAsc();
        List<ItemEstoque> listaItens = itens.findByExcluidoFalseOrderByNomeAsc();

        List<ArmazemResumo> resumoArmazens = listaArmazens.stream()
                .map(a -> new ArmazemResumo(a.getId(), a.getNome(), a.getCapacidade(), saldos.doArmazem(a.getId()),
                        guardados(a, listaItens, saldos)))
                .toList();
        List<ItemEstoqueResumo> resumoItens = listaItens.stream()
                .map(i -> resumir(i, listaArmazens, historico, saldos))
                .toList();
        return new PainelEstoque(resumoArmazens, resumoItens, historico, IndicadoresEstoque.calcular(resumoItens,
                resumoArmazens, historico, LocalDate.now(relogio)));
    }

    /**
     * O que a tela Estoque mostra.
     *
     * @param movimentacoes todas, da mais recente para a mais antiga
     */
    public record PainelEstoque(List<ArmazemResumo> armazens, List<ItemEstoqueResumo> itens,
            List<MovimentacaoResumo> movimentacoes, IndicadoresEstoque indicadores) {
    }

    // ------------------------------------------------------------------ Armazéns

    /** Cria (id nulo) ou edita um armazém. Devolve o id. */
    public UUID salvarArmazem(ArmazemForm form) {
        boolean novo = form.id() == null;
        Armazem armazem = novo ? null : buscarArmazem(form.id());
        String nome = limpar(form.nome());

        Map<String, String> erros = validacao.verificar(form);
        if (nome != null && (novo ? armazens.existsByNomeIgnoreCaseAndExcluidoFalse(nome)
                : armazens.existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(nome, form.id()))) {
            erros.putIfAbsent(ArmazemForm.NOME, "Já existe um armazém com este nome.");
        }
        if (!novo && form.capacidade() != null) {
            BigDecimal ocupado = new SaldosEstoque(historico()).doArmazem(form.id());
            if (form.capacidade().compareTo(ocupado) < 0) {
                erros.putIfAbsent(ArmazemForm.CAPACIDADE,
                        "O armazém já guarda " + sacas(ocupado) + ". A capacidade não pode ser menor que isso.");
            }
        }
        Validacao.exigirSemErros(erros);

        if (novo) {
            armazem = new Armazem(nome, form.capacidade());
        } else {
            armazem.setNome(nome);
            armazem.setCapacidade(form.capacidade());
        }
        armazens.save(armazem);
        auditoria.registrar(novo ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE_ARMAZEM, armazem.getId(),
                (novo ? "Cadastrou o armazém " : "Editou o armazém ") + nome);
        return armazem.getId();
    }

    /** Exclusão lógica; só para armazém sem movimentação. */
    public void excluirArmazem(UUID id) {
        Armazem armazem = buscarArmazem(id);
        exigirSemMovimentacao(armazem.getNome(), m -> id.equals(m.origemId()) || id.equals(m.destinoId()));
        armazem.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_ARMAZEM, id, "Excluiu o armazém " + armazem.getNome());
    }

    // ------------------------------------------------------------------ Itens

    /** Cria (id nulo) ou edita um item. Devolve o id. */
    public UUID salvarItem(ItemEstoqueForm form) {
        boolean novo = form.id() == null;
        ItemEstoque item = novo ? null : buscarItem(form.id());
        String nome = limpar(form.nome());

        Map<String, String> erros = validacao.verificar(form);
        if (nome != null && (novo ? itens.existsByNomeIgnoreCaseAndExcluidoFalse(nome)
                : itens.existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(nome, form.id()))) {
            erros.putIfAbsent(ItemEstoqueForm.NOME, "Já existe um café com este nome no estoque.");
        }
        Validacao.exigirSemErros(erros);

        if (novo) {
            item = new ItemEstoque(nome, form.estoqueIdeal());
        } else {
            item.setNome(nome);
            item.setEstoqueIdeal(form.estoqueIdeal());
        }
        itens.save(item);
        auditoria.registrar(novo ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE_ITEM, item.getId(),
                (novo ? "Cadastrou no estoque o café " : "Editou no estoque o café ") + nome);
        return item.getId();
    }

    /** Exclusão lógica; só para item sem movimentação. */
    public void excluirItem(UUID id) {
        ItemEstoque item = buscarItem(id);
        exigirSemMovimentacao(item.getNome(), m -> id.equals(m.itemId()));
        item.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_ITEM, id,
                "Excluiu do estoque o café " + item.getNome());
    }

    // ------------------------------------------------------------------ Movimentações

    /** Registra uma entrada, saída ou transferência. */
    public MovimentacaoResumo movimentar(MovimentacaoForm form) {
        Map<String, String> erros = validacao.verificar(form);
        ItemEstoque item = null;
        if (form.itemId() != null) {
            item = itens.findByIdAndExcluidoFalse(form.itemId()).orElse(null);
            if (item == null) {
                erros.put(MovimentacaoForm.ITEM, "Este café foi excluído. Escolha outro.");
            }
        }
        boolean temOrigem = form.tipo() != null && form.tipo().temOrigem();
        boolean temDestino = form.tipo() != null && form.tipo().temDestino();
        Armazem origem = temOrigem ? armazemDoForm(form.origemId(), MovimentacaoForm.ORIGEM,
                "Escolha de qual armazém o café sai.", erros) : null;
        Armazem destino = temDestino ? armazemDoForm(form.destinoId(), MovimentacaoForm.DESTINO,
                "Escolha para qual armazém o café vai.", erros) : null;
        if (origem != null && origem.equals(destino)) {
            erros.put(MovimentacaoForm.DESTINO, "Escolha um armazém diferente do de saída.");
        }
        if (form.data() != null && form.data().isAfter(LocalDate.now(relogio))) {
            erros.put(MovimentacaoForm.DATA, "A data não pode estar no futuro.");
        }
        Validacao.exigirSemErros(erros);

        conferirSaldoEEspaco(form, item, origem, destino, erros);
        Validacao.exigirSemErros(erros);

        MovimentacaoEstoque nova = movimentacoes.save(new MovimentacaoEstoque(item, form.tipo(), origem, destino,
                form.sacas(), form.data(), limpar(form.observacao())));
        MovimentacaoResumo resumo = MovimentacaoResumo.de(nova);
        auditoria.registrar(AcaoAuditoria.CRIOU, ENTIDADE_MOVIMENTACAO, nova.getId(),
                "Registrou " + descrever(resumo));
        return resumo;
    }

    /** Exclusão lógica, desfazendo o efeito no saldo (se os saldos continuarem válidos). */
    public void excluirMovimentacao(UUID id) {
        MovimentacaoEstoque movimentacao = movimentacoes.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Esta movimentação não existe mais. Atualize a lista."));
        MovimentacaoResumo resumo = MovimentacaoResumo.de(movimentacao);
        SaldosEstoque semEla = new SaldosEstoque(historico().stream().filter(m -> !m.id().equals(id)).toList());

        if (resumo.destinoId() != null
                && semEla.menorDesde(resumo.itemId(), resumo.destinoId(), resumo.data()).signum() < 0) {
            throw new RegraNegocioException("Não dá para excluir: parte deste café já saiu de "
                    + resumo.destinoNome() + ". Exclua antes a saída feita depois.");
        }
        if (resumo.origemId() != null && semEla.maiorOcupacaoDesde(resumo.origemId(), resumo.data())
                .compareTo(movimentacao.getOrigem().getCapacidade()) > 0) {
            throw new RegraNegocioException("Não dá para excluir: o café voltaria para " + resumo.origemNome()
                    + ", que não tem mais espaço.");
        }
        movimentacao.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_MOVIMENTACAO, id, "Excluiu " + descrever(resumo));
    }

    // ------------------------------------------------------------------ Interno

    /** Não deixa sair mais do que existe nem entrar mais do que cabe. */
    private void conferirSaldoEEspaco(MovimentacaoForm form, ItemEstoque item, Armazem origem, Armazem destino,
            Map<String, String> erros) {
        SaldosEstoque saldos = new SaldosEstoque(historico());
        if (origem != null) {
            BigDecimal disponivel = saldos.menorDesde(item.getId(), origem.getId(), form.data())
                    .max(BigDecimal.ZERO);
            if (form.sacas().compareTo(disponivel) > 0) {
                boolean porCausaDaData = disponivel.compareTo(saldos.de(item.getId(), origem.getId())) < 0;
                String onde = item.getNome() + " em " + origem.getNome();
                String quando = porCausaDaData ? " nessa data." : ".";
                erros.put(MovimentacaoForm.SACAS, disponivel.signum() == 0 ? "Não há " + onde + quando
                        : "Só há " + sacas(disponivel) + " de " + onde + quando);
            }
        }
        if (destino != null) {
            BigDecimal livre = destino.getCapacidade()
                    .subtract(saldos.maiorOcupacaoDesde(destino.getId(), form.data())).max(BigDecimal.ZERO);
            if (form.sacas().compareTo(livre) > 0) {
                erros.putIfAbsent(MovimentacaoForm.SACAS, livre.signum() == 0 ? destino.getNome() + " está cheio."
                        : "O espaço livre em " + destino.getNome() + " é de " + sacas(livre) + ".");
            }
        }
    }

    private static List<ArmazemResumo.Guardado> guardados(Armazem armazem, List<ItemEstoque> itens,
            SaldosEstoque saldos) {
        return itens.stream()
                .map(i -> new ArmazemResumo.Guardado(i.getId(), i.getNome(), saldos.de(i.getId(), armazem.getId())))
                .filter(g -> g.sacas().signum() > 0)
                .sorted(Comparator.comparing(ArmazemResumo.Guardado::sacas).reversed())
                .toList();
    }

    private static ItemEstoqueResumo resumir(ItemEstoque item, List<Armazem> armazens,
            List<MovimentacaoResumo> historico, SaldosEstoque saldos) {
        List<ItemEstoqueResumo.Local> locais = armazens.stream()
                .map(a -> new ItemEstoqueResumo.Local(a.getId(), a.getNome(), saldos.de(item.getId(), a.getId())))
                .filter(l -> l.sacas().signum() > 0)
                .toList();
        BigDecimal saldo = locais.stream().map(ItemEstoqueResumo.Local::sacas)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean movimentado = historico.stream().anyMatch(m -> m.itemId().equals(item.getId()));
        return new ItemEstoqueResumo(item.getId(), item.getNome(), item.getEstoqueIdeal(), saldo, movimentado,
                locais);
    }

    private List<MovimentacaoResumo> historico() {
        return movimentacoes.findByExcluidoFalseOrderByDataDescCriadoEmDesc().stream()
                .map(MovimentacaoResumo::de).toList();
    }

    private Armazem armazemDoForm(UUID id, String campo, String seVazio, Map<String, String> erros) {
        if (id == null) {
            erros.put(campo, seVazio);
            return null;
        }
        Armazem armazem = armazens.findByIdAndExcluidoFalse(id).orElse(null);
        if (armazem == null) {
            erros.put(campo, "Este armazém foi excluído. Escolha outro.");
        }
        return armazem;
    }

    private void exigirSemMovimentacao(String nome, Predicate<MovimentacaoResumo> filtro) {
        long total = historico().stream().filter(filtro).count();
        if (total > 0) {
            throw new RegraNegocioException(nome + " tem " + total
                    + (total == 1 ? " movimentação registrada" : " movimentações registradas")
                    + " e não pode ser excluído.");
        }
    }

    private Armazem buscarArmazem(UUID id) {
        return armazens.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este armazém não existe mais. Atualize a lista."));
    }

    private ItemEstoque buscarItem(UUID id) {
        return itens.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este café não existe mais. Atualize a lista."));
    }

    /** "a entrada de 120 sacas de Bourbon em Tulha". */
    private static String descrever(MovimentacaoResumo m) {
        String quanto = " de " + sacas(m.sacas()) + " de " + m.itemNome();
        return switch (m.tipo()) {
            case ENTRADA -> "a entrada" + quanto + " em " + m.destinoNome();
            case SAIDA -> "a saída" + quanto + " de " + m.origemNome();
            case TRANSFERENCIA -> "a transferência" + quanto + " de " + m.origemNome() + " para "
                    + m.destinoNome();
        };
    }

    private static String limpar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private static String sacas(BigDecimal valor) {
        String numero = NumeroBr.texto(valor);
        return numero + (valor.compareTo(BigDecimal.ONE) == 0 ? " saca" : " sacas");
    }
}
