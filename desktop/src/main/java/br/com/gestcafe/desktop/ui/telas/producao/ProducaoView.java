package br.com.gestcafe.desktop.ui.telas.producao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javafx.concurrent.Task;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.producao.ColheitaForm;
import br.com.gestcafe.core.producao.ColheitaResumo;
import br.com.gestcafe.core.producao.EtapaProducao;
import br.com.gestcafe.core.producao.IndicadoresProducao;
import br.com.gestcafe.core.producao.PontoMensal;
import br.com.gestcafe.core.producao.ProducaoService;
import br.com.gestcafe.core.producao.ProducaoService.PainelProducao;
import br.com.gestcafe.core.producao.RegistroForm;
import br.com.gestcafe.core.producao.RegistroResumo;
import br.com.gestcafe.core.producao.StatusColheita;
import br.com.gestcafe.core.safra.SafraResumo;
import br.com.gestcafe.core.safra.SafraService;
import br.com.gestcafe.core.terreno.TerrenoResumo;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.desktop.ui.componentes.Badge;
import br.com.gestcafe.desktop.ui.componentes.BarraProgresso;
import br.com.gestcafe.desktop.ui.componentes.BotaoExcluir;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.CabecalhoPagina;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.CardGrafico;
import br.com.gestcafe.desktop.ui.componentes.Data;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.EstadoVazio;
import br.com.gestcafe.desktop.ui.componentes.Fmt;
import br.com.gestcafe.desktop.ui.componentes.GradeResponsiva;
import br.com.gestcafe.desktop.ui.componentes.GraficoBarras;
import br.com.gestcafe.desktop.ui.componentes.GraficoLinha;
import br.com.gestcafe.desktop.ui.componentes.Graficos;
import br.com.gestcafe.desktop.ui.componentes.InfoGrid;
import br.com.gestcafe.desktop.ui.componentes.KpiCard;
import br.com.gestcafe.desktop.ui.componentes.LeituraNumero;
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Responsivo;
import br.com.gestcafe.desktop.ui.componentes.Select;
import br.com.gestcafe.desktop.ui.componentes.Status;
import br.com.gestcafe.desktop.ui.componentes.Tabela;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Tela Produção: KPIs calculados, cards das colheitas em andamento, sacas em cada etapa
 * de processamento, gráficos de produção e qualidade dos últimos meses e a tabela
 * "Produção Recente". Modais: colheita (criar/editar), "Atualizar produção" (registrar um lote)
 * e detalhes da colheita.
 */
@Component
public class ProducaoView implements FabricaTela {

    /** Quantas linhas a tabela "Produção Recente" mostra. */
    static final int LINHAS_RECENTES = 10;

    private final ProducaoService service;
    private final SafraService safras;
    private final TerrenoService terrenos;

    public ProducaoView(ProducaoService service, SafraService safras, TerrenoService terrenos) {
        this.service = service;
        this.safras = safras;
        this.terrenos = terrenos;
    }

    @Override
    public Rota rota() {
        return Rota.PRODUCAO;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Uma instância por abertura da tela (guarda os nós dela). */
    private final class Tela {

        private final KpiCard producaoMes = new KpiCard("Produção do Mês", Feather.PACKAGE, KpiCard.Cor.VINHO);
        private final KpiCard ativas = new KpiCard("Colheitas Ativas", Feather.ACTIVITY, KpiCard.Cor.DOURADO);
        private final KpiCard qualidade = new KpiCard("Qualidade Média", Feather.AWARD, KpiCard.Cor.AZUL);
        private final KpiCard processamento = new KpiCard("Em Processamento", Feather.CLOCK, KpiCard.Cor.MARROM);
        private final VBox conteudo = new VBox(24);
        private final VBox raiz;
        /** Mostrar também as colheitas concluídas (começa escondido). */
        private boolean mostrarConcluidas;
        private PainelProducao ultimoPainel;

        Tela() {
            Button nova = Botoes.contorno("Nova Colheita", Feather.PLUS);
            nova.setOnAction(e -> abrirColheita(null));
            Button registrar = Botoes.primario("Atualizar Produção", Feather.EDIT_3);
            registrar.setOnAction(e -> abrirRegistro(null, null));
            CabecalhoPagina cabecalho = new CabecalhoPagina(Rota.PRODUCAO.rotulo(), Rota.PRODUCAO.subtitulo(),
                    nova, registrar);

            GradeResponsiva kpis = new GradeResponsiva(Responsivo.KPIS, producaoMes, ativas, qualidade,
                    processamento);
            raiz = new VBox(24, cabecalho, kpis, conteudo);
            carregar();
        }

        private void carregar() {
            Task<PainelProducao> tarefa = Tarefas.de(service::painel);
            tarefa.setOnSucceeded(e -> mostrar(tarefa.getValue()));
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar a produção."));
            Tarefas.executar(tarefa);
        }

        private void mostrar(PainelProducao painel) {
            ultimoPainel = painel;
            mostrarIndicadores(painel.indicadores());
            conteudo.getChildren().setAll(cardColheitas(painel.colheitas()), cardEtapas(painel.indicadores()),
                    graficos(painel.ultimosMeses()), cardRecentes(painel.registros()));
        }

        private void mostrarIndicadores(IndicadoresProducao kpis) {
            producaoMes.setValor(Fmt.sacas(kpis.producaoMes()));
            kpis.variacaoMesPct().ifPresentOrElse(v -> {
                int sinal = v.signum();
                producaoMes.setIndicador((sinal > 0 ? "+" : "") + Fmt.percentual(v) + " vs. mês anterior",
                        sinal > 0 ? KpiCard.Tendencia.POSITIVA
                                : sinal < 0 ? KpiCard.Tendencia.NEGATIVA : KpiCard.Tendencia.NEUTRA);
            }, () -> producaoMes.setIndicador(Fmt.mesAno(YearMonth.now()), KpiCard.Tendencia.NEUTRA));

            ativas.setValor(String.valueOf(kpis.colheitasAtivas()));
            ativas.setIndicador(kpis.totalColheitas() == 1 ? "de 1 colheita cadastrada"
                    : "de " + kpis.totalColheitas() + " colheitas cadastradas", KpiCard.Tendencia.NEUTRA);

            kpis.qualidadeMedia().ifPresentOrElse(q -> {
                qualidade.setValor(Fmt.numero(q, 1) + " pts");
                qualidade.setIndicador("Média SCA de " + LocalDate.now().getYear() + ", ponderada pelas sacas",
                        KpiCard.Tendencia.NEUTRA);
            }, () -> {
                qualidade.setValor(null);
                qualidade.setIndicador("Nenhuma nota SCA registrada este ano", KpiCard.Tendencia.NEUTRA);
            });

            processamento.setValor(Fmt.sacas(kpis.emProcessamento()));
            processamento.setIndicador("Colhido, secando ou em beneficiamento", KpiCard.Tendencia.NEUTRA);
        }

        // ------------------------------------------------------------------ Colheitas

        private Node cardColheitas(List<ColheitaResumo> todas) {
            List<ColheitaResumo> ativasLista = todas.stream().filter(c -> c.status().ativa()).toList();
            List<ColheitaResumo> concluidas = todas.stream().filter(c -> !c.status().ativa()).toList();

            Label titulo = new Label("Colheitas em Andamento");
            titulo.getStyleClass().add("card-title");
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            HBox topo = new HBox(8, titulo, espaco);
            topo.setAlignment(Pos.CENTER_LEFT);
            if (!concluidas.isEmpty()) {
                Button alternar = Botoes.link(mostrarConcluidas ? "Esconder concluídas"
                        : "Ver concluídas (" + concluidas.size() + ")");
                alternar.setOnAction(e -> {
                    mostrarConcluidas = !mostrarConcluidas;
                    mostrar(ultimoPainel);
                });
                topo.getChildren().add(alternar);
            }

            VBox card = new VBox(16, topo);
            card.getStyleClass().add("card");
            List<ColheitaResumo> visiveis = mostrarConcluidas ? todas : ativasLista;
            if (visiveis.isEmpty()) {
                card.getChildren().add(todas.isEmpty()
                        ? new EstadoVazio(Feather.TRENDING_UP, "Nenhuma colheita cadastrada ainda.",
                                "Cadastrar a primeira colheita", () -> abrirColheita(null))
                        : new EstadoVazio(Feather.CHECK_CIRCLE, "Todas as colheitas estão concluídas.",
                                "Cadastrar nova colheita", () -> abrirColheita(null)));
            } else {
                GradeResponsiva grade = new GradeResponsiva(Responsivo.CARDS);
                visiveis.forEach(c -> grade.getChildren().add(cardColheita(c)));
                card.getChildren().add(grade);
            }
            return card;
        }

        private Node cardColheita(ColheitaResumo colheita) {
            Label nome = new Label(colheita.terrenoNome());
            nome.getStyleClass().add("terreno-nome");
            nome.setWrapText(true);
            Label safra = new Label("Safra " + colheita.safraAno());
            safra.getStyleClass().add("text-xs");
            VBox nomes = new VBox(2, nome, safra);
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            HBox topo = new HBox(8, nomes, espaco, new Badge(Status.de(colheita.status())));
            topo.setAlignment(Pos.TOP_LEFT);

            BigDecimal pct = colheita.percentualMeta();
            BarraProgresso barra = new BarraProgresso(pct.doubleValue());
            Label sacas = new Label(Fmt.numero(colheita.producao().sacas()) + " / "
                    + Fmt.sacas(colheita.metaSacas()));
            sacas.getStyleClass().add("colheita-progresso");
            Label percentual = new Label(Fmt.percentual(pct));
            percentual.getStyleClass().add("colheita-percentual");
            Region espacoBarra = new Region();
            HBox.setHgrow(espacoBarra, Priority.ALWAYS);
            VBox progresso = new VBox(6, barra, new HBox(8, sacas, espacoBarra, percentual));

            InfoGrid info = new InfoGrid();
            info.adicionar("Equipe", equipe(colheita.equipe()));
            info.adicionar("Qualidade", colheita.producao().qualidadeMedia().map(q -> Fmt.numero(q, 1) + " pts")
                    .orElse(null));
            info.adicionar("Início", Fmt.data(colheita.inicio()));
            info.adicionar("Previsão", Fmt.data(colheita.previsaoTermino()));

            Button atualizar = Botoes.criar(Botoes.Variante.PRIMARIO, Botoes.Tamanho.PEQUENO, "Atualizar",
                    Feather.EDIT_3);
            atualizar.setOnAction(e -> abrirRegistro(null, colheita));
            Region espacoRodape = new Region();
            HBox.setHgrow(espacoRodape, Priority.ALWAYS);
            Button detalhes = Botoes.criar(Botoes.Variante.FANTASMA, Botoes.Tamanho.PEQUENO, "Detalhes", Feather.EYE);
            detalhes.setOnAction(e -> abrirDetalhes(colheita));
            HBox rodape = new HBox(8, atualizar, espacoRodape, detalhes);
            rodape.setAlignment(Pos.CENTER_LEFT);
            rodape.getStyleClass().add("terreno-rodape");

            VBox card = new VBox(16, topo, progresso, info, rodape);
            card.getStyleClass().add("card");
            return card;
        }

        private void excluirColheita(ColheitaResumo colheita) {
            Task<Void> tarefa = Tarefas.de(() -> {
                service.excluirColheita(colheita.id());
                return null;
            });
            tarefa.setOnSucceeded(e -> {
                Toast.sucesso("Colheita de " + colheita.terrenoNome() + " excluída.");
                carregar();
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir a colheita."));
            Tarefas.executar(tarefa);
        }

        // ------------------------------------------------------------------ Etapas

        private Node cardEtapas(IndicadoresProducao kpis) {
            Label titulo = new Label("Etapas de Processamento");
            titulo.getStyleClass().add("card-title");
            HBox etapas = new HBox(8);
            etapas.setAlignment(Pos.CENTER_LEFT);
            EtapaProducao[] todas = EtapaProducao.values();
            for (int i = 0; i < todas.length; i++) {
                if (i > 0) {
                    FontIcon seta = new FontIcon(Feather.CHEVRON_RIGHT);
                    seta.getStyleClass().add("etapa-seta");
                    etapas.getChildren().add(seta);
                }
                Label numero = new Label(String.valueOf(i + 1));
                numero.getStyleClass().add("etapa-numero");
                Label nome = new Label(todas[i].rotulo());
                nome.getStyleClass().add("etapa-nome");
                Label valor = new Label(Fmt.sacas(kpis.sacasPorEtapa().get(todas[i])));
                valor.getStyleClass().add("etapa-valor");
                HBox caixa = new HBox(12, numero, new VBox(2, nome, valor));
                caixa.setAlignment(Pos.CENTER_LEFT);
                caixa.getStyleClass().add("etapa-caixa");
                // Largura preferida 0 + crescer: as 4 caixas dividem o espaço por igual.
                caixa.setPrefWidth(0);
                caixa.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(caixa, Priority.ALWAYS);
                etapas.getChildren().add(caixa);
            }
            Label ajuda = new Label("Sacas paradas em cada etapa, somando todos os registros de produção.");
            ajuda.getStyleClass().add("text-xs");
            VBox card = new VBox(16, titulo, etapas, ajuda);
            card.getStyleClass().add("card");
            return card;
        }

        // ------------------------------------------------------------------ Gráficos

        /**
         * Produção (barras vinho) e qualidade (linha marrom) dos últimos meses, lado a lado.
         * Eixo da qualidade 84–96: a faixa 85–96 da especificação, arredondada para o passo de 2.
         */
        private Node graficos(List<PontoMensal> meses) {
            boolean comAno = Graficos.variosAnos(meses.stream().map(PontoMensal::mes).toList());
            List<String> rotulos = meses.stream().map(p -> Graficos.mes(p.mes(), comAno)).toList();
            String periodo = "Últimos " + meses.size() + " meses";

            CardGrafico producao = new CardGrafico("Produção", periodo + ", em sacas");
            if (meses.stream().allMatch(p -> p.sacas().signum() == 0)) {
                producao.mostrarVazio("Nenhuma colheita registrada nesse período.");
            } else {
                GraficoBarras barras = new GraficoBarras("grafico-producao", Fmt::sacas);
                barras.mostrar(rotulos, List.of(new GraficoBarras.Serie("Sacas",
                        meses.stream().map(PontoMensal::sacas).toList())));
                producao.mostrar(barras);
            }

            CardGrafico qualidade = new CardGrafico("Qualidade", periodo + ", nota SCA média ponderada pelas sacas");
            List<BigDecimal> notas = new ArrayList<>();
            meses.forEach(p -> notas.add(p.qualidade().orElse(null)));
            if (notas.stream().allMatch(n -> n == null)) {
                qualidade.mostrarVazio("Nenhuma nota SCA registrada nesse período.");
            } else {
                GraficoLinha linha = new GraficoLinha("grafico-qualidade", v -> Fmt.numero(v, 1) + " pts", 84, 96, 2);
                linha.mostrar(rotulos, "Qualidade SCA", notas);
                qualidade.mostrar(linha);
            }
            return new GradeResponsiva(Responsivo.DUAS_COLUNAS, producao, qualidade);
        }

        // ------------------------------------------------------------------ Produção recente

        private Node cardRecentes(List<RegistroResumo> registros) {
            Label titulo = new Label("Produção Recente");
            titulo.getStyleClass().add("card-title");
            VBox card = new VBox(16, titulo);
            card.getStyleClass().add("card");
            if (registros.isEmpty()) {
                card.getChildren().add(new EstadoVazio(Feather.EDIT_3, "Nenhuma produção registrada ainda.",
                        "Registrar produção", () -> abrirRegistro(null, null)));
            } else {
                card.getChildren().add(tabelaRegistros(registros.stream().limit(LINHAS_RECENTES).toList(), true));
            }
            return card;
        }

        /** Tabela de registros; {@code comTerreno} = mostra as colunas de terreno e safra. */
        private Tabela tabelaRegistros(List<RegistroResumo> registros, boolean comTerreno) {
            Tabela tabela = comTerreno
                    ? new Tabela(List.of(
                            new Tabela.Coluna("Data", 12),
                            new Tabela.Coluna("Terreno", 20),
                            new Tabela.Coluna("Safra", 9),
                            new Tabela.Coluna("Sacas", 13, HPos.RIGHT),
                            new Tabela.Coluna("Qualidade SCA", 14, HPos.RIGHT),
                            new Tabela.Coluna("Etapa", 17),
                            new Tabela.Coluna("", 15, HPos.RIGHT)))
                    : new Tabela(List.of(
                            new Tabela.Coluna("Data", 20),
                            new Tabela.Coluna("Sacas", 20, HPos.RIGHT),
                            new Tabela.Coluna("Qualidade SCA", 22, HPos.RIGHT),
                            new Tabela.Coluna("Etapa", 38)));
            for (RegistroResumo registro : registros) {
                Node data = Tabela.destaque(Fmt.data(registro.data()));
                Node sacas = Tabela.texto(Fmt.sacas(registro.sacas()));
                Node nota = Tabela.texto(registro.qualidadeSca() == null ? null
                        : Fmt.numero(registro.qualidadeSca(), 1) + " pts");
                Node etapa = new Badge(Status.de(registro.etapa()));
                if (!comTerreno) {
                    tabela.adicionarLinha(data, sacas, nota, etapa);
                    continue;
                }
                Button editar = Botoes.icone(Feather.EDIT_2, Botoes.Variante.FANTASMA, "Editar");
                editar.getStyleClass().add("btn-sm");
                editar.setOnAction(e -> abrirRegistro(registro, null));
                BotaoExcluir excluir = new BotaoExcluir();
                excluir.setAoConfirmar(() -> excluirRegistro(registro));
                tabela.adicionarLinha(data, Tabela.texto(registro.terrenoNome()),
                        Tabela.texto(String.valueOf(registro.safraAno())), sacas, nota, etapa,
                        Tabela.grupo(editar, excluir));
            }
            return tabela;
        }

        private void excluirRegistro(RegistroResumo registro) {
            Task<Void> tarefa = Tarefas.de(() -> {
                service.excluirRegistro(registro.id());
                return null;
            });
            tarefa.setOnSucceeded(e -> {
                Toast.sucesso("Registro excluído.");
                carregar();
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir o registro."));
            Tarefas.executar(tarefa);
        }

        // ------------------------------------------------------------------ Detalhes

        private void abrirDetalhes(ColheitaResumo colheita) {
            InfoGrid info = new InfoGrid();
            info.adicionar("Status", colheita.status().rotulo());
            info.adicionar("Safra", String.valueOf(colheita.safraAno()));
            info.adicionar("Colhido", Fmt.sacas(colheita.producao().sacas()) + " ("
                    + Fmt.percentual(colheita.percentualMeta()) + " da meta)");
            info.adicionar("Meta", Fmt.sacas(colheita.metaSacas()));
            info.adicionar("Qualidade média", colheita.producao().qualidadeMedia()
                    .map(q -> Fmt.numero(q, 1) + " pts").orElse(null));
            info.adicionar("Equipe", equipe(colheita.equipe()));
            info.adicionar("Início", Fmt.data(colheita.inicio()));
            info.adicionar("Previsão de término", Fmt.data(colheita.previsaoTermino()));

            Label tituloRegistros = new Label("Registros de produção");
            tituloRegistros.getStyleClass().add("info-rotulo");
            List<RegistroResumo> dela = ultimoPainel.registros().stream()
                    .filter(r -> r.colheitaId().equals(colheita.id())).toList();
            Node registros = dela.isEmpty() ? new Label("Nenhum registro ainda.")
                    : tabelaRegistros(dela, false);
            VBox corpo = new VBox(16, info, new VBox(8, tituloRegistros, registros));

            BotaoExcluir excluir = new BotaoExcluir();
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            Button fechar = Botoes.secundario("Fechar");
            Button editar = Botoes.primario("Editar", Feather.EDIT_2);
            Modal modal = Modal.abrirLargo("Colheita: " + colheita.terrenoNome(), "Safra " + colheita.safraAno()
                    + (dela.isEmpty() ? "" : " · excluir a colheita também exclui os registros dela."),
                    corpo, excluir, espaco, fechar, editar);
            excluir.setAoConfirmar(() -> {
                modal.fechar();
                excluirColheita(colheita);
            });
            fechar.setOnAction(e -> modal.fechar());
            editar.setOnAction(e -> {
                modal.fechar();
                abrirColheita(colheita);
            });
        }

        // ------------------------------------------------------------------ Formulário de colheita

        /** Modal de criar ({@code existente} nulo) ou editar uma colheita. */
        private void abrirColheita(ColheitaResumo existente) {
            boolean nova = existente == null;
            Select<SafraResumo> campoSafra = new Select<>("Selecione a safra", s -> "Safra " + s.ano());
            Select<TerrenoResumo> campoTerreno = new Select<>("Selecione o terreno", TerrenoResumo::nome);
            TextField campoMeta = new TextField(nova ? "" : Fmt.numero(existente.metaSacas()));
            campoMeta.setPromptText("Ex.: 450");
            TextField campoEquipe = new TextField(nova || existente.equipe() == null ? ""
                    : String.valueOf(existente.equipe()));
            campoEquipe.setPromptText("Ex.: 12");
            Data campoInicio = new Data(nova ? LocalDate.now() : existente.inicio());
            Data campoTermino = new Data(nova ? null : existente.previsaoTermino());
            Select<StatusColheita> campoStatus = new Select<>("Selecione o status", StatusColheita::rotulo);
            campoStatus.setItens(List.of(StatusColheita.values()));
            campoStatus.setValue(nova ? StatusColheita.EM_ANDAMENTO : existente.status());

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(ColheitaForm.SAFRA, new CampoFormulario("Safra", campoSafra));
            campos.put(ColheitaForm.TERRENO, new CampoFormulario("Terreno", campoTerreno));
            campos.put(ColheitaForm.META, new CampoFormulario("Meta (sacas)", campoMeta));
            campos.put(ColheitaForm.EQUIPE, new CampoFormulario("Equipe (pessoas, opcional)", campoEquipe));
            campos.put(ColheitaForm.INICIO, new CampoFormulario("Início", campoInicio));
            campos.put(ColheitaForm.PREVISAO, new CampoFormulario("Previsão de término (opcional)", campoTermino));
            campos.put(ColheitaForm.STATUS, new CampoFormulario("Status", campoStatus));

            Task<Opcoes> busca = Tarefas.de(() -> new Opcoes(safras.painel().safras(), terrenos.listar()));
            busca.setOnSucceeded(e -> {
                Opcoes opcoes = busca.getValue();
                campoSafra.setItens(opcoes.safras());
                campoTerreno.setItens(opcoes.terrenos());
                if (nova) {
                    // Sugere a safra em andamento (a primeira da lista é a mais recente).
                    opcoes.safras().stream().filter(s -> !LocalDate.now().isBefore(s.inicio())).findFirst()
                            .ifPresent(campoSafra::setValue);
                } else {
                    opcoes.safras().stream().filter(s -> s.id().equals(existente.safraId())).findFirst()
                            .ifPresent(campoSafra::setValue);
                    opcoes.terrenos().stream().filter(t -> t.id().equals(existente.terrenoId())).findFirst()
                            .ifPresent(campoTerreno::setValue);
                }
            });
            busca.setOnFailed(e -> Erros.tratar(busca.getException(), "Não foi possível carregar safras e terrenos."));
            Tarefas.executar(busca);

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrirLargo(nova ? "Nova Colheita" : "Editar colheita: " + existente.terrenoNome(),
                    nova ? "Qual terreno será colhido, em que safra e com que meta." : null,
                    duasColunas(List.copyOf(campos.values())), cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> errosDigitacao = new LinkedHashMap<>();
                Integer meta = lerInteiro(campoMeta.getText(), ColheitaForm.META, errosDigitacao);
                Integer equipe = lerInteiro(campoEquipe.getText(), ColheitaForm.EQUIPE, errosDigitacao);
                CampoFormulario.mostrarErros(campos, errosDigitacao);
                if (!errosDigitacao.isEmpty()) {
                    return;
                }
                SafraResumo safra = campoSafra.getValue();
                TerrenoResumo terreno = campoTerreno.getValue();
                ColheitaForm form = new ColheitaForm(nova ? null : existente.id(),
                        safra == null ? null : safra.id(), terreno == null ? null : terreno.id(), meta, equipe,
                        campoInicio.getValue(), campoTermino.getValue(), campoStatus.getValue());
                Task<ColheitaResumo> tarefa = Tarefas.de(() -> service.salvarColheita(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(nova ? "Colheita de " + tarefa.getValue().terrenoNome() + " cadastrada."
                            : "Alterações salvas.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar a colheita. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
        }

        /** Safras e terrenos para as listas do formulário de colheita. */
        private record Opcoes(List<SafraResumo> safras, List<TerrenoResumo> terrenos) {
        }

        // ------------------------------------------------------------------ Formulário de registro

        /**
         * Modal "Atualizar produção": registrar um lote ({@code existente} nulo) ou editar um registro.
         * {@code colheitaInicial} já deixa a colheita escolhida (botão "Atualizar" do card).
         */
        private void abrirRegistro(RegistroResumo existente, ColheitaResumo colheitaInicial) {
            boolean novo = existente == null;
            List<ColheitaResumo> opcoes = ultimoPainel == null ? List.of() : ultimoPainel.colheitas().stream()
                    .filter(c -> c.status().ativa() || !novo && c.id().equals(existente.colheitaId())).toList();
            if (novo && opcoes.isEmpty()) {
                Toast.erro("Cadastre uma colheita em andamento antes de registrar a produção.");
                return;
            }
            Select<ColheitaResumo> campoColheita = new Select<>("Selecione a colheita", ColheitaResumo::descricao);
            campoColheita.setItens(opcoes);
            UUID escolhida = colheitaInicial != null ? colheitaInicial.id() : novo ? null : existente.colheitaId();
            opcoes.stream().filter(c -> c.id().equals(escolhida)).findFirst().ifPresent(campoColheita::setValue);
            if (escolhida == null && opcoes.size() == 1) {
                campoColheita.setValue(opcoes.getFirst());
            }
            Data campoData = new Data(novo ? LocalDate.now() : existente.data());
            TextField campoSacas = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.sacas()));
            campoSacas.setPromptText("Ex.: 120");
            TextField campoNota = new TextField(novo || existente.qualidadeSca() == null ? ""
                    : LeituraNumero.paraCampo(existente.qualidadeSca()));
            campoNota.setPromptText("Ex.: 86,5");
            Select<EtapaProducao> campoEtapa = new Select<>("Selecione a etapa", EtapaProducao::rotulo);
            campoEtapa.setItens(List.of(EtapaProducao.values()));
            campoEtapa.setValue(novo ? EtapaProducao.COLHIDO : existente.etapa());

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(RegistroForm.COLHEITA, new CampoFormulario("Colheita", campoColheita));
            campos.put(RegistroForm.DATA, new CampoFormulario("Data", campoData));
            campos.put(RegistroForm.SACAS, new CampoFormulario("Sacas", campoSacas));
            campos.put(RegistroForm.QUALIDADE, new CampoFormulario("Qualidade SCA (opcional)", campoNota));
            campos.put(RegistroForm.ETAPA, new CampoFormulario("Etapa", campoEtapa));
            campos.get(RegistroForm.SACAS).setAjuda("Sacas de 60 kg colhidas neste lote.");
            campos.get(RegistroForm.QUALIDADE).setAjuda("Nota da prova de xícara, de 0 a 100.");

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrir(novo ? "Atualizar Produção" : "Editar registro",
                    novo ? "Registre um lote colhido e em que etapa ele está." : null,
                    new VBox(16, campos.values().toArray(Node[]::new)), cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> errosDigitacao = new LinkedHashMap<>();
                BigDecimal sacas = lerDecimal(campoSacas.getText(), RegistroForm.SACAS, errosDigitacao);
                BigDecimal nota = lerDecimal(campoNota.getText(), RegistroForm.QUALIDADE, errosDigitacao);
                CampoFormulario.mostrarErros(campos, errosDigitacao);
                if (!errosDigitacao.isEmpty()) {
                    return;
                }
                ColheitaResumo colheita = campoColheita.getValue();
                RegistroForm form = new RegistroForm(novo ? null : existente.id(),
                        colheita == null ? null : colheita.id(), campoData.getValue(), sacas, nota,
                        campoEtapa.getValue());
                Task<RegistroResumo> tarefa = Tarefas.de(() -> service.salvarRegistro(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(novo ? Fmt.sacas(tarefa.getValue().sacas()) + " registradas em "
                            + tarefa.getValue().terrenoNome() + "." : "Alterações salvas.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar o registro. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
        }

        // ------------------------------------------------------------------ Apoio

        private static String equipe(Integer pessoas) {
            if (pessoas == null) {
                return null;
            }
            return pessoas == 1 ? "1 pessoa" : pessoas + " pessoas";
        }

        /** Campos em 2 colunas, para o formulário caber sem rolagem. */
        private static GridPane duasColunas(List<CampoFormulario> campos) {
            GridPane grade = new GridPane();
            grade.setHgap(16);
            grade.setVgap(16);
            for (int i = 0; i < 2; i++) {
                ColumnConstraints coluna = new ColumnConstraints();
                coluna.setPercentWidth(50);
                grade.getColumnConstraints().add(coluna);
            }
            for (int i = 0; i < campos.size(); i++) {
                grade.add(campos.get(i), i % 2, i / 2);
            }
            return grade;
        }

        private static Integer lerInteiro(String texto, String campo, Map<String, String> erros) {
            try {
                return LeituraNumero.inteiro(texto);
            } catch (NumberFormatException e) {
                erros.put(campo, "Digite um número inteiro, como 1.200.");
                return null;
            }
        }

        private static BigDecimal lerDecimal(String texto, String campo, Map<String, String> erros) {
            try {
                return LeituraNumero.decimal(texto);
            } catch (NumberFormatException e) {
                erros.put(campo, "Digite só números, como 120 ou 86,5.");
                return null;
            }
        }
    }
}
