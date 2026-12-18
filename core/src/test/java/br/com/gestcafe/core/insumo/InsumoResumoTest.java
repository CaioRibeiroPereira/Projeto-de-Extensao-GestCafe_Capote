package br.com.gestcafe.core.insumo;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.gestcafe.core.estoque.NivelEstoque;

class InsumoResumoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 15);

    private static InsumoResumo insumo(CategoriaInsumo categoria, String minimo, String saldo, String preco,
            boolean movimentado) {
        return new InsumoResumo(UUID.randomUUID(), "NPK", categoria, null, UnidadeInsumo.KG,
                new BigDecimal(minimo), new BigDecimal("100"), preco == null ? null : new BigDecimal(preco),
                new BigDecimal(saldo), movimentado, null);
    }

    private static UsoResumo uso(LocalDate data, String quantidade, String custo) {
        return new UsoResumo(UUID.randomUUID(), UUID.randomUUID(), "NPK", UnidadeInsumo.KG, null, data,
                new BigDecimal(quantidade), custo == null ? null : new BigDecimal(custo), null);
    }

    @Test
    void abaixoDoMinimoNuncaApareceComoNormal() {
        InsumoResumo i = insumo(CategoriaInsumo.FERTILIZANTE, "60", "50", null, true);

        assertThat(i.percentual()).isEqualTo(50.0);
        assertThat(i.nivel()).isEqualTo(NivelEstoque.BAIXO);
        assertThat(i.abaixoDoMinimo()).isTrue();
        assertThat(i.sugestaoDeCompra()).isEqualByComparingTo("50");
        assertThat(insumo(CategoriaInsumo.FERTILIZANTE, "50", "50", null, true).emAlerta())
                .as("igual ao mínimo ainda não é abaixo").isFalse();
        assertThat(insumo(CategoriaInsumo.FERTILIZANTE, "60", "15", null, true).nivel())
                .isEqualTo(NivelEstoque.CRITICO);
    }

    @Test
    void insumoRecemCadastradoNaoGeraAlerta() {
        InsumoResumo i = insumo(CategoriaInsumo.FERTILIZANTE, "10", "0", null, false);

        assertThat(i.emAlerta()).isFalse();
        assertThat(i.abaixoDoMinimo()).isFalse();
    }

    @Test
    void indicadoresSomamValorEUsoDoMes() {
        IndicadoresInsumos kpis = IndicadoresInsumos.calcular(
                List.of(insumo(CategoriaInsumo.FERTILIZANTE, "10", "80.5", "4.50", true),
                        insumo(CategoriaInsumo.DEFENSIVO, "10", "20", "100", true),
                        insumo(CategoriaInsumo.DEFENSIVO, "10", "70", null, true)),
                List.of(uso(HOJE, "3", "4.55"), uso(HOJE.withDayOfMonth(1), "2", null),
                        uso(HOJE.minusMonths(1), "50", "10")),
                HOJE);

        assertThat(kpis.tipos()).isEqualTo(3);
        assertThat(kpis.categorias()).isEqualTo(2);
        assertThat(kpis.valorEmEstoque()).isEqualByComparingTo("2362.25");
        assertThat(kpis.semPreco()).isEqualTo(1);
        assertThat(kpis.criticos()).isEqualTo(1);
        assertThat(kpis.usosMes()).isEqualTo(2);
        assertThat(kpis.valorUsadoMes()).isEqualByComparingTo("13.65");
    }

    @Test
    void unidadeConcordaComAQuantidade() {
        assertThat(UnidadeInsumo.SACO.para(new BigDecimal("1.00"))).isEqualTo("saco");
        assertThat(UnidadeInsumo.SACO.para(new BigDecimal("2"))).isEqualTo("sacos");
        assertThat(UnidadeInsumo.KG.para(new BigDecimal("2"))).isEqualTo("kg");
    }
}
