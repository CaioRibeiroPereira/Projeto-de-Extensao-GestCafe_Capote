package br.com.gestcafe.desktop.ui.telas.dashboard;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.dashboard.Alerta;
import br.com.gestcafe.core.dashboard.AtividadeRecente;
import br.com.gestcafe.core.dashboard.DashboardService;
import br.com.gestcafe.core.dashboard.DashboardService.PainelDashboard;
import br.com.gestcafe.core.estoque.IndicadoresEstoque;
import br.com.gestcafe.core.producao.PontoMensal;
import br.com.gestcafe.desktop.sessao.PreferenciasLocais;
import br.com.gestcafe.desktop.ui.componentes.Avatar;
import br.com.gestcafe.desktop.ui.componentes.CabecalhoPagina;
import br.com.gestcafe.desktop.ui.componentes.CardGrafico;
import br.com.gestcafe.desktop.ui.componentes.ControleSegmentado;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.Fmt;
import br.com.gestcafe.desktop.ui.componentes.GradeResponsiva;
import br.com.gestcafe.desktop.ui.componentes.GraficoArea;
import br.com.gestcafe.desktop.ui.componentes.Graficos;
import br.com.gestcafe.desktop.ui.componentes.KpiCard;
import br.com.gestcafe.desktop.ui.componentes.Responsivo;
import br.com.gestcafe.desktop.ui.componentes.Select;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Dashboard: visão geral da fazenda com o que JÁ existe no sistema (produção, terrenos,
 * colheitas, estoque e auditoria). Resultado financeiro, receita × despesa e clima mostram
 * "—" com o motivo até essas telas serem construídas — nunca número inventado.
 * O filtro de ano/mês fica salvo nas preferências do computador.
 */
@Component
public class DashboardView implements FabricaTela {

    private final DashboardService service;
    private final PreferenciasLocais preferencias;

    public DashboardView(DashboardService service, PreferenciasLocais preferencias) {
        this.service = service;
        this.preferencias = preferencias;
    }

    @Override
    public Rota rota() {
        return Rota.DASHBOARD;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Opção do filtro de mês; {@code mes} nulo = ano inteiro. */
    private record OpcaoMes(Integer mes, String rotulo) {
    }

    /** Uma instância por abertura da tela. */
    private final class Tela {

        private final KpiCard producao = new KpiCard("Produção Total", Feather.PACKAGE, KpiCard.Cor.VINHO);
        private final KpiCard financeiro = new KpiCard("Resultado Financeiro", Feather.DOLLAR_SIGN,
                KpiCard.Cor.DOURADO);
        private final KpiCard estoque = new KpiCard("Estoque Atual", Feather.ARCHIVE, KpiCard.Cor.AZUL);
        private final KpiCard proximaColheita = new KpiCard("Próxima Colheita", Feather.CALENDAR, KpiCard.Cor.MARROM);
        private final Select<Integer> filtroAno = new Select<>("Ano", String::valueOf);
        private final Select<OpcaoMes> filtroMes = new Select<>("Mês", OpcaoMes::rotulo);
        private final VBox conteudo = new VBox(24);
        private final VBox raiz;

        Tela() {
            ControleSegmentado modo = new ControleSegmentado();
            modo.adicionar("Normal", true);
            modo.adicionarDesabilitado("Comparar Anos", "Em breve");

            List<Integer> anos = service.anosDoFiltro();
            filtroAno.setItens(anos);
            filtroAno.setValue(preferencias.dashboardAno().filter(anos::contains).orElse(anos.getFirst()));
            filtroAno.setPrefWidth(110);
            List<OpcaoMes> meses = new ArrayList<>();
            meses.add(new OpcaoMes(null, "Ano inteiro"));
            for (Month m : Month.values()) {
                meses.add(new OpcaoMes(m.getValue(), Fmt.maiuscula(m.getDisplayName(TextStyle.FULL, Fmt.PT_BR))));
            }
            filtroMes.setItens(meses);
            Integer mesSalvo = preferencias.dashboardMes().orElse(null);
            filtroMes.setValue(meses.stream().filter(o -> Objects.equals(o.mes(), mesSalvo)).findFirst()
                    .orElse(meses.getFirst()));
            filtroMes.setPrefWidth(150);
            filtroAno.valueProperty().addListener((o, a, b) -> filtroMudou());
            filtroMes.valueProperty().addListener((o, a, b) -> filtroMudou());

            CabecalhoPagina cabecalho = new CabecalhoPagina(Rota.DASHBOARD.rotulo(),
                    Fmt.dataPorExtenso(LocalDate.now()), modo, filtroAno, filtroMes);

            financeiro.setIndicador("Disponível quando a tela Financeiro estiver pronta", KpiCard.Tendencia.NEUTRA);

            GradeResponsiva kpis = new GradeResponsiva(Responsivo.KPIS, producao, financeiro, estoque,
                    proximaColheita);
            raiz = new VBox(24, cabecalho, kpis, conteudo);
            carregar();
        }

        private void filtroMudou() {
            if (filtroAno.getValue() == null || filtroMes.getValue() == null) {
                return;
            }
            preferencias.lembrarFiltroDashboard(filtroAno.getValue(), filtroMes.getValue().mes());
            carregar();
        }

        private void carregar() {
            int ano = filtroAno.getValue();
            Integer mes = filtroMes.getValue().mes();
            Task<PainelDashboard> tarefa = Tarefas.de(() -> service.painel(ano, mes));
            tarefa.setOnSucceeded(e -> mostrar(tarefa.getValue(), ano, mes));
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar o Dashboard."));
            Tarefas.executar(tarefa);
        }

        private void mostrar(PainelDashboard painel, int ano, Integer mes) {
            mostrarIndicadores(painel, ano, mes);

            CardGrafico financeiroGrafico = new CardGrafico("Receita × Despesa", "Entradas e saídas por mês");
            financeiroGrafico.mostrarVazio("Disponível quando a tela Financeiro estiver pronta.");
            GradeResponsiva graficos = new GradeResponsiva(Responsivo.DUAS_COLUNAS,
                    producaoPorMes(painel.producaoPorMes(), ano), financeiroGrafico);

            // Parte de baixo: 2/3 alertas + 1/3 (clima e atividades).
            GridPane baixo = new GridPane();
            baixo.setHgap(24);
            ColumnConstraints larga = new ColumnConstraints();
            larga.setPercentWidth(64);
            ColumnConstraints estreita = new ColumnConstraints();
            estreita.setPercentWidth(36);
            baixo.getColumnConstraints().addAll(larga, estreita);
            Node alertas = alertas(painel.alertas());
            VBox direita = new VBox(24, clima(), atividades(painel.atividades()));
            GridPane.setValignment(alertas, VPos.TOP);
            baixo.add(alertas, 0, 0);
            baixo.add(direita, 1, 0);

            conteudo.getChildren().setAll(graficos, baixo);
        }

        private void mostrarIndicadores(PainelDashboard painel, int ano, Integer mes) {
            String periodo = mes == null ? String.valueOf(ano)
                    : Fmt.mesAno(YearMonth.of(ano, mes)).toLowerCase(Fmt.PT_BR);
            producao.setValor(Fmt.sacas(painel.producaoTotal()));
            painel.variacaoPct().ifPresentOrElse(v -> {
                int sinal = v.signum();
                producao.setIndicador((sinal > 0 ? "+" : "") + Fmt.percentual(v) + " vs. "
                        + (mes == null ? String.valueOf(ano - 1)
                                : Fmt.mesAno(YearMonth.of(ano - 1, mes)).toLowerCase(Fmt.PT_BR)),
                        sinal > 0 ? KpiCard.Tendencia.POSITIVA
                                : sinal < 0 ? KpiCard.Tendencia.NEGATIVA : KpiCard.Tendencia.NEUTRA);
            }, () -> producao.setIndicador("Colhido em " + periodo, KpiCard.Tendencia.NEUTRA));

            IndicadoresEstoque guardado = painel.estoque();
            guardado.ocupacaoPct().ifPresentOrElse(pct -> {
                estoque.setValor(Fmt.sacas(guardado.totalSacas()));
                estoque.setIndicador(Fmt.percentual(pct) + " da capacidade dos armazéns", KpiCard.Tendencia.NEUTRA);
            }, () -> {
                estoque.setValor(null);
                estoque.setIndicador("Nenhum armazém cadastrado", KpiCard.Tendencia.NEUTRA);
            });

            painel.proximaColheita().ifPresentOrElse(p -> {
                proximaColheita.setValor(Fmt.data(p.data()));
                String quando = p.diasFaltando() == 0 ? "hoje" : p.diasFaltando() == 1 ? "amanhã"
                        : "em " + p.diasFaltando() + " dias";
                proximaColheita.setIndicador(p.terreno() + " — " + quando, KpiCard.Tendencia.NEUTRA);
            }, () -> {
                proximaColheita.setValor(null);
                proximaColheita.setIndicador("Nenhuma data marcada nos terrenos", KpiCard.Tendencia.NEUTRA);
            });
        }

        // ------------------------------------------------------------------ Gráfico

        private Node producaoPorMes(List<PontoMensal> meses, int ano) {
            CardGrafico card = new CardGrafico("Produção por Mês", "Sacas colhidas em " + ano);
            if (meses.stream().allMatch(p -> p.sacas().signum() == 0)) {
                card.mostrarVazio("Nenhuma colheita registrada em " + ano + ".");
                return card;
            }
            GraficoArea grafico = new GraficoArea("grafico-producao", Fmt::sacas);
            grafico.mostrar(meses.stream().map(p -> Graficos.mes(p.mes(), false)).toList(), "Sacas",
                    meses.stream().map(PontoMensal::sacas).toList());
            card.mostrar(grafico);
            return card;
        }

        // ------------------------------------------------------------------ Alertas

        private Node alertas(List<Alerta> alertas) {
            VBox card = cardComTitulo("Alertas Importantes");
            if (alertas.isEmpty()) {
                card.getChildren().add(vazio(Feather.CHECK_CIRCLE, "Nenhum alerta no momento."));
            }
            for (Alerta alerta : alertas) {
                String classe = switch (alerta.nivel()) {
                    case PERIGO -> "alerta-perigo";
                    case ATENCAO -> "alerta-atencao";
                    case INFORMACAO -> "alerta-informacao";
                };
                Ikon icone = switch (alerta.nivel()) {
                    case PERIGO -> Feather.ALERT_OCTAGON;
                    case ATENCAO -> Feather.ALERT_TRIANGLE;
                    case INFORMACAO -> Feather.INFO;
                };
                FontIcon figura = new FontIcon(icone);
                figura.getStyleClass().add("alerta-icone");
                StackPane circulo = new StackPane(figura);
                circulo.getStyleClass().add("alerta-circulo");
                Label titulo = new Label(alerta.titulo());
                titulo.getStyleClass().add("alerta-titulo");
                Label descricao = new Label(alerta.descricao());
                descricao.getStyleClass().add("text-sm");
                descricao.setWrapText(true);
                VBox textos = new VBox(2, titulo, descricao);
                HBox.setHgrow(textos, Priority.ALWAYS);
                HBox linha = new HBox(12, circulo, textos);
                linha.setAlignment(Pos.CENTER_LEFT);
                linha.getStyleClass().addAll("alerta", classe);
                card.getChildren().add(linha);
            }
            Label nota = new Label("Os avisos de insumos abaixo do mínimo entram quando a tela Insumos estiver pronta.");
            nota.getStyleClass().add("text-xs");
            nota.setWrapText(true);
            card.getChildren().add(nota);
            return card;
        }

        // ------------------------------------------------------------------ Clima

        /** Card vinho "Clima Hoje": sem previsão inventada até a tela Clima existir. */
        private Node clima() {
            Label rotulo = new Label("CLIMA HOJE");
            rotulo.getStyleClass().add("clima-rotulo");
            FontIcon nuvem = new FontIcon(Feather.CLOUD);
            nuvem.getStyleClass().add("clima-icone");
            Label valor = new Label(Fmt.VAZIO);
            valor.getStyleClass().add("clima-valor");
            HBox linha = new HBox(16, nuvem, valor);
            linha.setAlignment(Pos.CENTER_LEFT);
            Label texto = new Label("A previsão do tempo chega com a tela Clima.");
            texto.getStyleClass().add("clima-texto");
            texto.setWrapText(true);
            VBox card = new VBox(12, rotulo, linha, texto);
            card.getStyleClass().add("card-clima");
            return card;
        }

        // ------------------------------------------------------------------ Atividades

        private Node atividades(List<AtividadeRecente> atividades) {
            VBox card = cardComTitulo("Atividades Recentes");
            if (atividades.isEmpty()) {
                card.getChildren().add(vazio(Feather.CLOCK, "Nenhuma atividade registrada ainda."));
            }
            for (AtividadeRecente a : atividades) {
                Label descricao = new Label(a.descricao());
                descricao.getStyleClass().add("atividade-texto");
                descricao.setWrapText(true);
                String quem = a.usuarioNome() == null ? "Sistema" : a.usuarioNome();
                Label detalhe = new Label(quem + " · " + Fmt.haQuanto(a.ocorridoEm()));
                detalhe.getStyleClass().add("text-xs");
                VBox textos = new VBox(2, descricao, detalhe);
                HBox.setHgrow(textos, Priority.ALWAYS);
                HBox linha = new HBox(12, new Avatar(quem, true), textos);
                linha.setAlignment(Pos.TOP_LEFT);
                linha.getStyleClass().add("atividade");
                card.getChildren().add(linha);
            }
            return card;
        }

        // ------------------------------------------------------------------ Apoio

        private static VBox cardComTitulo(String texto) {
            Label titulo = new Label(texto);
            titulo.getStyleClass().add("card-title");
            VBox card = new VBox(12, titulo);
            card.getStyleClass().add("card");
            return card;
        }

        private static Node vazio(Ikon icone, String texto) {
            FontIcon figura = new FontIcon(icone);
            figura.getStyleClass().add("grafico-vazio-icone");
            Label rotulo = new Label(texto);
            rotulo.getStyleClass().add("grafico-vazio");
            HBox caixa = new HBox(8, figura, rotulo);
            caixa.setAlignment(Pos.CENTER_LEFT);
            return caixa;
        }
    }
}
