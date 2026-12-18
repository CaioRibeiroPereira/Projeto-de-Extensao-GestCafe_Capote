package br.com.gestcafe.core.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.gestcafe.core.comum.NumeroBr;
import br.com.gestcafe.core.estoque.ArmazemResumo;
import br.com.gestcafe.core.estoque.ItemEstoqueResumo;
import br.com.gestcafe.core.insumo.InsumoResumo;
import br.com.gestcafe.core.insumo.UnidadeInsumo;
import br.com.gestcafe.core.producao.ColheitaResumo;
import br.com.gestcafe.core.terreno.TerrenoResumo;

/**
 * Regras que geram os alertas do Dashboard a partir dos dados reais.
 *
 * <ul>
 *   <li><b>Colheita atrasada</b> (perigo): colheita ativa cuja previsão de término já passou.</li>
 *   <li><b>Estoque crítico</b> (perigo): café com até 20% do estoque ideal.</li>
 *   <li><b>Armazém quase cheio</b> (atenção): 90% da capacidade ou mais.</li>
 *   <li><b>Insumo abaixo do mínimo</b> (atenção): saldo menor que o mínimo definido no cadastro.</li>
 *   <li><b>Colheita perto do fim</b> (atenção): colheita ativa que termina em até
 *       {@value #DIAS_FIM_COLHEITA} dias e ainda não chegou a {@value #PERCENTUAL_META_ALERTA}% da meta.</li>
 *   <li><b>Colheita próxima</b> (informação): terreno com próxima colheita marcada para os próximos
 *       {@value #DIAS_COLHEITA_PROXIMA} dias.</li>
 * </ul>
 */
public final class AlertasDashboard {

    public static final int DIAS_COLHEITA_PROXIMA = 30;
    public static final int DIAS_FIM_COLHEITA = 15;
    public static final int PERCENTUAL_META_ALERTA = 80;

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private AlertasDashboard() {
    }

    public static List<Alerta> gerar(List<TerrenoResumo> terrenos, List<ColheitaResumo> colheitas,
            List<ItemEstoqueResumo> itens, List<ArmazemResumo> armazens, List<InsumoResumo> insumos,
            LocalDate hoje) {
        List<Alerta> alertas = new ArrayList<>();
        for (ColheitaResumo c : colheitas) {
            if (!c.status().ativa() || c.previsaoTermino() == null) {
                continue;
            }
            long dias = ChronoUnit.DAYS.between(hoje, c.previsaoTermino());
            if (dias < 0) {
                alertas.add(new Alerta(Alerta.Nivel.PERIGO, "Colheita atrasada",
                        c.terrenoNome() + " passou da previsão de término (" + DATA.format(c.previsaoTermino())
                                + ") com " + numero(c.percentualMeta())
                                + "% da meta colhida."));
            } else if (dias <= DIAS_FIM_COLHEITA
                    && c.percentualMeta().compareTo(BigDecimal.valueOf(PERCENTUAL_META_ALERTA)) < 0) {
                alertas.add(new Alerta(Alerta.Nivel.ATENCAO, "Colheita perto do fim abaixo da meta",
                        c.terrenoNome() + " termina " + quando(dias) + " e está com "
                                + numero(c.percentualMeta()) + "% da meta."));
            }
        }
        itens.stream().filter(ItemEstoqueResumo::critico).forEach(i -> alertas.add(new Alerta(Alerta.Nivel.PERIGO,
                "Estoque crítico", i.nome() + " está com " + numero(i.saldo()) + " de " + numero(i.estoqueIdeal())
                        + " sacas do estoque ideal.")));
        armazens.stream().filter(ArmazemResumo::quaseCheio).forEach(a -> alertas.add(new Alerta(
                Alerta.Nivel.ATENCAO, "Armazém quase cheio", a.nome() + " está com " + numero(a.percentual())
                        + "% da capacidade ocupada.")));
        insumos.stream().filter(InsumoResumo::abaixoDoMinimo).forEach(i -> alertas.add(new Alerta(
                Alerta.Nivel.ATENCAO, "Insumo abaixo do mínimo", i.nome() + " está com "
                        + quantidade(i.saldo(), i.unidade()) + "; o mínimo é " + quantidade(i.minimo(), i.unidade())
                        + ".")));
        terrenos.stream()
                .filter(t -> t.proximaColheita() != null && !t.proximaColheita().isBefore(hoje))
                .filter(t -> ChronoUnit.DAYS.between(hoje, t.proximaColheita()) <= DIAS_COLHEITA_PROXIMA)
                .sorted(Comparator.comparing(TerrenoResumo::proximaColheita))
                .forEach(t -> alertas.add(new Alerta(Alerta.Nivel.INFORMACAO, "Colheita próxima",
                        t.nome() + " tem colheita marcada para " + DATA.format(t.proximaColheita()) + " ("
                                + quando(ChronoUnit.DAYS.between(hoje, t.proximaColheita())) + ").")));
        alertas.sort(Comparator.comparing(Alerta::nivel));
        return List.copyOf(alertas);
    }

    private static String quantidade(BigDecimal valor, UnidadeInsumo unidade) {
        return numero(valor) + " " + unidade.para(valor);
    }

    private static String numero(BigDecimal valor) {
        return NumeroBr.texto(valor);
    }

    private static String quando(long dias) {
        return dias == 0 ? "hoje" : dias == 1 ? "amanhã" : "em " + dias + " dias";
    }
}
