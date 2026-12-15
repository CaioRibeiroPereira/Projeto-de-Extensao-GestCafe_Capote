package br.com.gestcafe.desktop.ui.componentes;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

import br.com.gestcafe.core.estoque.NivelEstoque;
import br.com.gestcafe.core.estoque.TipoMovimentacao;
import br.com.gestcafe.core.producao.EtapaProducao;
import br.com.gestcafe.core.producao.StatusColheita;
import br.com.gestcafe.core.safra.StatusSafra;
import br.com.gestcafe.core.terreno.StatusTerreno;

/**
 * Status exibíveis num {@link Badge}: cada um carrega o rótulo (texto para a usuária)
 * e a classe CSS (cor do selo). Assim nenhuma tela repete "statusLabel" ou cor.
 */
public enum Status {
    // Terrenos
    EM_PRODUCAO("Em Produção", "badge-em-producao"),
    PRE_COLHEITA("Pré-colheita", "badge-pre-colheita"),
    MANUTENCAO("Manutenção", "badge-manutencao"),
    // Safras e colheitas
    PLANEJADA("Planejada", "badge-planejada"),
    EM_ANDAMENTO("Em Andamento", "badge-em-andamento"),
    FINALIZANDO("Finalizando", "badge-finalizando"),
    CONCLUIDA("Concluída", "badge-concluida"),
    // Etapas da produção
    COLHIDO("Colhido", "badge-colhido"),
    SECAGEM("Secagem", "badge-secagem"),
    BENEFICIAMENTO("Beneficiamento", "badge-beneficiamento"),
    ARMAZENADO("Armazenado", "badge-armazenado"),
    // Funcionários
    ATIVO("Ativo", "badge-ativo"),
    FERIAS("Férias", "badge-ferias"),
    INATIVO("Inativo", "badge-inativo"),
    // Estoque e insumos
    NORMAL("Normal", "badge-normal"),
    BAIXO("Baixo", "badge-baixo"),
    CRITICO("Crítico", "badge-critico"),
    // Movimentações de estoque
    ENTRADA("Entrada", "badge-entrada"),
    SAIDA("Saída", "badge-saida"),
    TRANSFERENCIA("Transferência", "badge-transferencia"),
    // Relatórios
    PDF("PDF", "badge-pdf"),
    ANUAL("Anual", "badge-anual"),
    MENSAL("Mensal", "badge-mensal"),
    SEMANAL("Semanal", "badge-semanal"),
    POR_LOTE("Por Lote", "badge-por-lote"),
    // Outros
    CATEGORIA("Categoria", "badge-categoria"),
    VOCE("Você", "badge-voce", Feather.SHIELD);

    private final String rotulo;
    private final String classeCss;
    private final Ikon icone;

    Status(String rotulo, String classeCss) {
        this(rotulo, classeCss, null);
    }

    Status(String rotulo, String classeCss, Ikon icone) {
        this.rotulo = rotulo;
        this.classeCss = classeCss;
        this.icone = icone;
    }

    public String rotulo() {
        return rotulo;
    }

    public String classeCss() {
        return classeCss;
    }

    /** Ícone opcional (só o selo "Você" tem). */
    public Ikon icone() {
        return icone;
    }

    /** Converte o status do terreno (core) no selo correspondente. */
    public static Status de(StatusTerreno status) {
        return switch (status) {
            case EM_PRODUCAO -> EM_PRODUCAO;
            case PRE_COLHEITA -> PRE_COLHEITA;
            case MANUTENCAO -> MANUTENCAO;
        };
    }

    /** Converte o status da safra (calculado no core) no selo correspondente. */
    public static Status de(StatusSafra status) {
        return switch (status) {
            case PLANEJADA -> PLANEJADA;
            case EM_ANDAMENTO -> EM_ANDAMENTO;
            case CONCLUIDA -> CONCLUIDA;
        };
    }

    /** Converte o status da colheita no selo correspondente. */
    public static Status de(StatusColheita status) {
        return switch (status) {
            case EM_ANDAMENTO -> EM_ANDAMENTO;
            case FINALIZANDO -> FINALIZANDO;
            case CONCLUIDA -> CONCLUIDA;
        };
    }

    /** Converte a etapa de produção no selo correspondente. */
    public static Status de(EtapaProducao etapa) {
        return switch (etapa) {
            case COLHIDO -> COLHIDO;
            case SECAGEM -> SECAGEM;
            case BENEFICIAMENTO -> BENEFICIAMENTO;
            case ARMAZENADO -> ARMAZENADO;
        };
    }

    /** Converte o tipo de movimentação no selo correspondente. */
    public static Status de(TipoMovimentacao tipo) {
        return switch (tipo) {
            case ENTRADA -> ENTRADA;
            case SAIDA -> SAIDA;
            case TRANSFERENCIA -> TRANSFERENCIA;
        };
    }

    /** Converte o nível de estoque (regra do core) no selo correspondente. */
    public static Status de(NivelEstoque nivel) {
        return switch (nivel) {
            case NORMAL -> NORMAL;
            case BAIXO -> BAIXO;
            case CRITICO -> CRITICO;
        };
    }
}
