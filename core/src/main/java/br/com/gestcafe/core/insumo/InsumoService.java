package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.gestcafe.core.auditoria.AcaoAuditoria;
import br.com.gestcafe.core.auditoria.AuditoriaService;
import br.com.gestcafe.core.comum.NumeroBr;
import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.SaldoNoTempo;
import br.com.gestcafe.core.comum.Validacao;
import br.com.gestcafe.core.financeiro.CategoriaTransacao;
import br.com.gestcafe.core.financeiro.TipoTransacao;
import br.com.gestcafe.core.financeiro.Transacao;
import br.com.gestcafe.core.financeiro.TransacaoRepository;
import br.com.gestcafe.core.terreno.Terreno;
import br.com.gestcafe.core.terreno.TerrenoRepository;

/**
 * Regras dos insumos.
 *
 * <ul>
 *   <li>O saldo é sempre compras menos usos; ninguém digita o total.</li>
 *   <li>Não dá para usar mais do que existe, nem na data informada nem depois dela.</li>
 *   <li>A compra mais recente atualiza o preço do insumo e gera uma despesa no Financeiro.</li>
 *   <li>Excluir a compra exclui a despesa junto, se o saldo continuar válido.</li>
 *   <li>Insumo com compra ou uso não pode ser excluído nem trocar de unidade.</li>
 *   <li>Excluir é lógico e toda alteração vai para a auditoria.</li>
 * </ul>
 */
@Service
@Transactional
public class InsumoService {

    static final String ENTIDADE_INSUMO = "Insumo";
    static final String ENTIDADE_COMPRA = "CompraInsumo";
    static final String ENTIDADE_USO = "UsoInsumo";

    private final InsumoRepository insumos;
    private final CompraInsumoRepository compras;
    private final UsoInsumoRepository usos;
    private final TransacaoRepository transacoes;
    private final TerrenoRepository terrenos;
    private final Validacao validacao;
    private final AuditoriaService auditoria;
    private final Clock relogio;

    public InsumoService(InsumoRepository insumos, CompraInsumoRepository compras, UsoInsumoRepository usos,
            TransacaoRepository transacoes, TerrenoRepository terrenos, Validacao validacao,
            AuditoriaService auditoria, ObjectProvider<Clock> relogio) {
        this.insumos = insumos;
        this.compras = compras;
        this.usos = usos;
        this.transacoes = transacoes;
        this.terrenos = terrenos;
        this.validacao = validacao;
        this.auditoria = auditoria;
        this.relogio = relogio.getIfAvailable(Clock::systemDefaultZone);
    }

    // ------------------------------------------------------------------ Consultas

    /** Tudo o que a tela Insumos mostra. Os insumos em alerta vêm primeiro. */
    @Transactional(readOnly = true)
    public PainelInsumos painel() {
        List<CompraResumo> todasCompras = listarCompras();
        List<UsoResumo> todosUsos = listarUsos();
        List<InsumoResumo> lista = insumos.findByExcluidoFalseOrderByNomeAsc().stream()
                .map(i -> resumir(i, todasCompras, todosUsos))
                .sorted(Comparator.comparing((InsumoResumo i) -> !i.emAlerta()))
                .toList();
        return new PainelInsumos(lista, todasCompras, todosUsos,
                IndicadoresInsumos.calcular(lista, todosUsos, LocalDate.now(relogio)));
    }

    /** O que a tela Insumos mostra; compras e usos da data mais recente para a mais antiga. */
    public record PainelInsumos(List<InsumoResumo> insumos, List<CompraResumo> compras, List<UsoResumo> usos,
            IndicadoresInsumos indicadores) {
    }

    // ------------------------------------------------------------------ Cadastro

    /** Cria (id nulo) ou edita um insumo. Devolve o id. */
    public UUID salvar(InsumoForm form) {
        boolean novo = form.id() == null;
        Insumo insumo = novo ? null : buscar(form.id());
        String nome = limpar(form.nome());

        Map<String, String> erros = validacao.verificar(form);
        if (nome != null && (novo ? insumos.existsByNomeIgnoreCaseAndExcluidoFalse(nome)
                : insumos.existsByNomeIgnoreCaseAndExcluidoFalseAndIdNot(nome, form.id()))) {
            erros.putIfAbsent(InsumoForm.NOME, "Já existe um insumo com este nome.");
        }
        if (form.minimo() != null && form.maximo() != null && form.maximo().compareTo(form.minimo()) <= 0) {
            erros.putIfAbsent(InsumoForm.MAXIMO, "O máximo precisa ser maior que o mínimo.");
        }
        if (!novo && form.unidade() != null && form.unidade() != insumo.getUnidade()
                && contarMovimentos(form.id()) > 0) {
            erros.put(InsumoForm.UNIDADE, "Este insumo já tem compras ou usos em "
                    + insumo.getUnidade().plural() + ". A unidade não pode mudar.");
        }
        Validacao.exigirSemErros(erros);

        if (novo) {
            insumo = new Insumo(nome, form.categoria(), form.unidade(), form.minimo(), form.maximo());
        } else {
            insumo.setNome(nome);
            insumo.setCategoria(form.categoria());
            insumo.setUnidade(form.unidade());
            insumo.setMinimo(form.minimo());
            insumo.setMaximo(form.maximo());
        }
        insumo.setFornecedor(limpar(form.fornecedor()));
        insumo.setPreco(form.preco());
        insumos.save(insumo);
        auditoria.registrar(novo ? AcaoAuditoria.CRIOU : AcaoAuditoria.EDITOU, ENTIDADE_INSUMO, insumo.getId(),
                (novo ? "Cadastrou o insumo " : "Editou o insumo ") + nome);
        return insumo.getId();
    }

    /** Exclusão lógica; só para insumo sem compra nem uso. */
    public void excluir(UUID id) {
        Insumo insumo = buscar(id);
        if (contarMovimentos(id) > 0) {
            throw new RegraNegocioException(insumo.getNome()
                    + " tem compras ou usos registrados e não pode ser excluído.");
        }
        insumo.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_INSUMO, id, "Excluiu o insumo " + insumo.getNome());
    }

    // ------------------------------------------------------------------ Compras

    /** Registra uma compra: aumenta o saldo, atualiza o preço e (se pedido) lança a despesa. */
    public CompraResumo comprar(CompraForm form) {
        Map<String, String> erros = validacao.verificar(form);
        Insumo insumo = insumoDoForm(form.insumoId(), erros);
        validarData(form.data(), CompraForm.DATA, erros);
        BigDecimal total = CompraResumo.total(form.quantidade(), form.preco());
        if (form.lancarDespesa()) {
            if (form.preco() == null) {
                erros.put(CompraForm.PRECO, "Informe o preço pago.");
            } else if (total != null && total.signum() == 0) {
                erros.putIfAbsent(CompraForm.PRECO, "O total da compra dá menos de 1 centavo.");
            }
        }
        Validacao.exigirSemErros(erros);

        String quanto = quantidade(form.quantidade(), insumo.getUnidade()) + " de " + insumo.getNome();
        Transacao despesa = form.lancarDespesa() ? transacoes.save(new Transacao(form.data(), TipoTransacao.DESPESA,
                CategoriaTransacao.INSUMOS, "Compra de " + quanto, total)) : null;
        boolean maisRecente = form.preco() != null && ultimaComPreco(insumo.getId())
                .map(c -> !form.data().isBefore(c.data())).orElse(true);
        CompraInsumo compra = compras.save(new CompraInsumo(insumo, form.data(), form.quantidade(), form.preco(),
                limpar(form.fornecedor()), despesa));
        if (maisRecente) {
            insumo.setPreco(form.preco());
        }
        auditoria.registrar(AcaoAuditoria.CRIOU, ENTIDADE_COMPRA, compra.getId(),
                (form.lancarDespesa() ? "Registrou a compra de " : "Registrou a entrada sem despesa de ") + quanto);
        return CompraResumo.de(compra);
    }

    /** Exclui a compra e a despesa dela; o preço volta a ser o da compra anterior. */
    public void excluirCompra(UUID id) {
        CompraInsumo compra = compras.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Esta compra não existe mais. Atualize a lista."));
        Insumo insumo = compra.getInsumo();
        SaldoNoTempo semEla = saldo(insumo.getId(), listarCompras().stream().filter(c -> !c.id().equals(id)).toList(),
                listarUsos());
        if (semEla.menorDesde(compra.getData()).signum() < 0) {
            throw new RegraNegocioException("Não dá para excluir: parte desta compra já foi usada. "
                    + "Exclua antes o uso registrado depois dela.");
        }
        boolean eraAUltima = ultimaComPreco(insumo.getId()).map(c -> c.id().equals(id)).orElse(false);
        boolean precoVeioDela = compra.getPreco() != null && insumo.getPreco() != null
                && compra.getPreco().compareTo(insumo.getPreco()) == 0;
        compra.excluir();
        if (compra.getTransacao() != null) {
            compra.getTransacao().excluir();
        }
        compras.flush();
        if (eraAUltima && precoVeioDela) {
            ultimaComPreco(insumo.getId()).ifPresent(c -> insumo.setPreco(c.preco()));
        }
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_COMPRA, id, "Excluiu a compra de "
                + quantidade(compra.getQuantidade(), insumo.getUnidade()) + " de " + insumo.getNome());
    }

    // ------------------------------------------------------------------ Usos

    /** Registra um uso: diminui o saldo e guarda o custo pelo preço de agora. */
    public UsoResumo usar(UsoForm form) {
        Map<String, String> erros = validacao.verificar(form);
        Insumo insumo = insumoDoForm(form.insumoId(), erros);
        validarData(form.data(), UsoForm.DATA, erros);
        Terreno terreno = null;
        if (form.terrenoId() != null) {
            terreno = terrenos.findByIdAndExcluidoFalse(form.terrenoId()).orElse(null);
            if (terreno == null) {
                erros.put(UsoForm.TERRENO, "Este terreno foi excluído. Escolha outro.");
            }
        }
        Validacao.exigirSemErros(erros);

        SaldoNoTempo saldo = saldo(insumo.getId(), listarCompras(), listarUsos());
        BigDecimal disponivel = saldo.menorDesde(form.data()).max(BigDecimal.ZERO);
        if (form.quantidade().compareTo(disponivel) > 0) {
            String quando = disponivel.compareTo(saldo.atual()) < 0 ? " nessa data." : ".";
            erros.put(UsoForm.QUANTIDADE, disponivel.signum() == 0 ? "Não há " + insumo.getNome() + quando
                    : "Só há " + quantidade(disponivel, insumo.getUnidade()) + " de " + insumo.getNome() + quando);
        }
        Validacao.exigirSemErros(erros);

        UsoInsumo uso = usos.save(new UsoInsumo(insumo, terreno, form.data(), form.quantidade(), insumo.getPreco(),
                limpar(form.observacao())));
        auditoria.registrar(AcaoAuditoria.CRIOU, ENTIDADE_USO, uso.getId(), "Registrou o uso de "
                + quantidade(uso.getQuantidade(), insumo.getUnidade()) + " de " + insumo.getNome()
                + (terreno == null ? "" : " em " + terreno.getNome()));
        return UsoResumo.de(uso);
    }

    /** Exclusão lógica do uso: a quantidade volta para o saldo. */
    public void excluirUso(UUID id) {
        UsoInsumo uso = usos.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este uso não existe mais. Atualize a lista."));
        uso.excluir();
        auditoria.registrar(AcaoAuditoria.EXCLUIU, ENTIDADE_USO, id, "Excluiu o uso de "
                + quantidade(uso.getQuantidade(), uso.getInsumo().getUnidade()) + " de "
                + uso.getInsumo().getNome());
    }

    // ------------------------------------------------------------------ Interno

    private List<CompraResumo> listarCompras() {
        return compras.findByExcluidoFalseOrderByDataDescCriadoEmDesc().stream().map(CompraResumo::de).toList();
    }

    private List<UsoResumo> listarUsos() {
        return usos.findByExcluidoFalseOrderByDataDescCriadoEmDesc().stream().map(UsoResumo::de).toList();
    }

    private static InsumoResumo resumir(Insumo i, List<CompraResumo> compras, List<UsoResumo> usos) {
        LocalDate ultima = compras.stream().filter(c -> c.insumoId().equals(i.getId())).map(CompraResumo::data)
                .findFirst().orElse(null);
        boolean movimentado = ultima != null || usos.stream().anyMatch(u -> u.insumoId().equals(i.getId()));
        return new InsumoResumo(i.getId(), i.getNome(), i.getCategoria(), i.getFornecedor(), i.getUnidade(),
                i.getMinimo(), i.getMaximo(), i.getPreco(), saldo(i.getId(), compras, usos).atual(), movimentado,
                ultima);
    }

    private static SaldoNoTempo saldo(UUID insumo, List<CompraResumo> compras, List<UsoResumo> usos) {
        List<SaldoNoTempo.Lancamento> lancamentos = new ArrayList<>();
        compras.stream().filter(c -> c.insumoId().equals(insumo))
                .forEach(c -> lancamentos.add(new SaldoNoTempo.Lancamento(c.data(), c.quantidade())));
        usos.stream().filter(u -> u.insumoId().equals(insumo))
                .forEach(u -> lancamentos.add(new SaldoNoTempo.Lancamento(u.data(), u.quantidade().negate())));
        return new SaldoNoTempo(lancamentos);
    }

    /** A compra com preço mais recente do insumo. */
    private Optional<CompraResumo> ultimaComPreco(UUID insumo) {
        return listarCompras().stream().filter(c -> c.insumoId().equals(insumo) && c.preco() != null).findFirst();
    }

    private long contarMovimentos(UUID insumo) {
        return listarCompras().stream().filter(c -> c.insumoId().equals(insumo)).count()
                + listarUsos().stream().filter(u -> u.insumoId().equals(insumo)).count();
    }

    private Insumo insumoDoForm(UUID id, Map<String, String> erros) {
        if (id == null) {
            return null;
        }
        Insumo insumo = insumos.findByIdAndExcluidoFalse(id).orElse(null);
        if (insumo == null) {
            erros.put(CompraForm.INSUMO, "Este insumo foi excluído. Escolha outro.");
        }
        return insumo;
    }

    private void validarData(LocalDate data, String campo, Map<String, String> erros) {
        if (data != null && data.isAfter(LocalDate.now(relogio))) {
            erros.put(campo, "A data não pode estar no futuro.");
        }
    }

    private Insumo buscar(UUID id) {
        return insumos.findByIdAndExcluidoFalse(Objects.requireNonNull(id))
                .orElseThrow(() -> new RegraNegocioException("Este insumo não existe mais. Atualize a lista."));
    }

    private static String limpar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private static String quantidade(BigDecimal valor, UnidadeInsumo unidade) {
        return NumeroBr.texto(valor) + " " + unidade.para(valor);
    }
}
