package br.com.gestcafe.desktop.ui.telas.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.concurrent.Task;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.estoque.ArmazemForm;
import br.com.gestcafe.core.estoque.ArmazemResumo;
import br.com.gestcafe.core.estoque.EstoqueService;
import br.com.gestcafe.core.estoque.EstoqueService.PainelEstoque;
import br.com.gestcafe.core.estoque.IndicadoresEstoque;
import br.com.gestcafe.core.estoque.ItemEstoqueForm;
import br.com.gestcafe.core.estoque.ItemEstoqueResumo;
import br.com.gestcafe.core.estoque.MovimentacaoForm;
import br.com.gestcafe.core.estoque.MovimentacaoResumo;
import br.com.gestcafe.core.estoque.TipoMovimentacao;
import br.com.gestcafe.core.reposicao.AlvoReposicao;
import br.com.gestcafe.core.reposicao.SolicitacaoResumo;
import br.com.gestcafe.desktop.ui.componentes.Badge;
import br.com.gestcafe.desktop.ui.componentes.BarraProgresso;
import br.com.gestcafe.desktop.ui.componentes.BotaoExcluir;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.CabecalhoPagina;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.Data;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.EstadoVazio;
import br.com.gestcafe.desktop.ui.componentes.Fmt;
import br.com.gestcafe.desktop.ui.componentes.GradeResponsiva;
import br.com.gestcafe.desktop.ui.componentes.KpiCard;
import br.com.gestcafe.desktop.ui.componentes.LeituraNumero;
import br.com.gestcafe.desktop.ui.componentes.LinhaCampos;
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Responsivo;
import br.com.gestcafe.desktop.ui.componentes.Select;
import br.com.gestcafe.desktop.ui.componentes.Status;
import br.com.gestcafe.desktop.ui.componentes.Tabela;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.Rota;
import br.com.gestcafe.desktop.ui.telas.reposicao.PedidosReposicao;

/**
 * Tela Estoque: KPIs calculados, cartão laranja de alertas, armazéns com a ocupação,
 * cafés com a barra de nível, pedidos de reposição e o histórico de movimentações.
 * Modais: movimentação (entrada, saída, transferência), café e armazém.
 */
@Component
public class EstoqueView implements FabricaTela {

    /** Quantas movimentações aparecem antes de "Ver todas". */
    static final int LINHAS_RECENTES = 10;

    private final EstoqueService service;
    private final PedidosReposicao pedidos;

    public EstoqueView(EstoqueService service, PedidosReposicao pedidos) {
        this.service = service;
        this.pedidos = pedidos;
    }

    @Override
    public Rota rota() {
        return Rota.ESTOQUE;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Tudo o que a tela busca de uma vez. */
    private record Dados(PainelEstoque painel, List<SolicitacaoResumo> pendentes) {
    }

    /** Uma instância por abertura da tela (guarda os nós dela). */
    private final class Tela {

        private final KpiCard estocado = new KpiCard("Café Estocado", Feather.PACKAGE, KpiCard.Cor.VINHO);
        private final KpiCard alertas = new KpiCard("Itens em Alerta", Feather.ALERT_TRIANGLE, KpiCard.Cor.DOURADO);
        private final KpiCard ocupacao = new KpiCard("Ocupação", Feather.ARCHIVE, KpiCard.Cor.AZUL);
        private final KpiCard movimentos = new KpiCard("Movimentações do Mês", Feather.REPEAT, KpiCard.Cor.MARROM);
        private final VBox conteudo = new VBox(24);
        private final VBox raiz;
        private boolean mostrarTodas;
        private PainelEstoque ultimoPainel;
        private List<SolicitacaoResumo> pendentes = List.of();

        Tela() {
            Button novoArmazem = Botoes.contorno("Novo Armazém", Feather.PLUS);
            novoArmazem.setOnAction(e -> abrirArmazem(null));
            Button novoItem = Botoes.contorno("Novo Café", Feather.PLUS);
            novoItem.setOnAction(e -> abrirItem(null));
            Button movimentar = Botoes.primario("Movimentar", Feather.REPEAT);
            movimentar.setOnAction(e -> abrirMovimentacao(null));
            CabecalhoPagina cabecalho = new CabecalhoPagina(Rota.ESTOQUE.rotulo(), Rota.ESTOQUE.subtitulo(),
                    novoArmazem, novoItem, movimentar);

            raiz = new VBox(24, cabecalho,
                    new GradeResponsiva(Responsivo.KPIS, estocado, alertas, ocupacao, movimentos), conteudo);
            carregar();
        }

        private void carregar() {
            Task<Dados> tarefa = Tarefas.de(() -> new Dados(service.painel(), pedidos.pendentes(AlvoReposicao.CAFE)));
            tarefa.setOnSucceeded(e -> {
                pendentes = tarefa.getValue().pendentes();
                mostrar(tarefa.getValue().painel());
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar o estoque."));
            Tarefas.executar(tarefa);
        }

        private void mostrar(PainelEstoque painel) {
            ultimoPainel = painel;
            mostrarIndicadores(painel.indicadores());
            conteudo.getChildren().clear();
            cardAlertas(painel);
            if (!pendentes.isEmpty()) {
                conteudo.getChildren().add(pedidos.card(pendentes, this::carregar));
            }
            conteudo.getChildren().addAll(cardArmazens(painel.armazens()), cardItens(painel.itens()),
                    cardMovimentacoes(painel.movimentacoes()));
        }

        private void mostrarIndicadores(IndicadoresEstoque kpis) {
            estocado.setValor(Fmt.sacas(kpis.totalSacas()));
            estocado.setIndicador("Somando todos os armazéns", KpiCard.Tendencia.NEUTRA);

            alertas.setValor(String.valueOf(kpis.itensEmAlerta()));
            alertas.setIndicador(kpis.itensEmAlerta() == 0 ? "Nenhum café abaixo do nível"
                    : kpis.itensCriticos() == 0 ? "Nível baixo (até 40% do ideal)"
                            : kpis.itensCriticos() + (kpis.itensCriticos() == 1 ? " em nível crítico"
                                    : " em níveis críticos"),
                    kpis.itensEmAlerta() == 0 ? KpiCard.Tendencia.NEUTRA : KpiCard.Tendencia.NEGATIVA);

            kpis.ocupacaoPct().ifPresentOrElse(pct -> {
                ocupacao.setValor(Fmt.percentual(pct));
                ocupacao.setIndicador("da capacidade de " + Fmt.sacas(kpis.capacidade()), KpiCard.Tendencia.NEUTRA);
            }, () -> {
                ocupacao.setValor(null);
                ocupacao.setIndicador("Nenhum armazém cadastrado", KpiCard.Tendencia.NEUTRA);
            });

            movimentos.setValor(String.valueOf(kpis.movimentacoesMes()));
            movimentos.setIndicador(contar(kpis.entradasMes(), "entrada") + " · " + contar(kpis.saidasMes(), "saída")
                    + " · " + contar(kpis.transferenciasMes(), "transferência"), KpiCard.Tendencia.NEUTRA);
        }

        // ------------------------------------------------------------------ Alertas

        /** Cartão laranja; só aparece quando há algo para avisar. */
        private void cardAlertas(PainelEstoque painel) {
            VBox linhas = new VBox(6);
            painel.itens().stream().filter(ItemEstoqueResumo::emAlerta).forEach(i -> {
                Label texto = linhaAlerta(i.nome() + " está em nível "
                        + Status.de(i.nivel()).rotulo().toLowerCase(Fmt.PT_BR) + ": " + Fmt.sacas(i.saldo()) + " de "
                        + Fmt.numero(i.estoqueIdeal()) + " ideais.");
                texto.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(texto, Priority.ALWAYS);
                HBox linha = new HBox(12, texto, pedidos.botaoPedir(pendentes, AlvoReposicao.CAFE, i.id(), i.nome(),
                        "sacas", i.estoqueIdeal().subtract(i.saldo()), this::carregar));
                linha.setAlignment(Pos.CENTER_LEFT);
                linhas.getChildren().add(linha);
            });
            painel.armazens().stream().filter(ArmazemResumo::quaseCheio).forEach(a -> linhas.getChildren()
                    .add(linhaAlerta(a.nome() + " está com " + Fmt.percentual(a.percentual())
                            + " da capacidade: " + (a.livre().signum() == 0 ? "não cabe mais café."
                                    : "espaço livre de " + Fmt.sacas(a.livre()) + "."))));
            if (linhas.getChildren().isEmpty()) {
                return;
            }
            FontIcon icone = new FontIcon(Feather.ALERT_TRIANGLE);
            icone.getStyleClass().add("estoque-alerta-icone");
            Label titulo = new Label("Atenção no estoque");
            titulo.getStyleClass().add("estoque-alerta-titulo");
            VBox textos = new VBox(6, titulo, linhas);
            HBox.setHgrow(textos, Priority.ALWAYS);
            HBox card = new HBox(12, icone, textos);
            card.getStyleClass().add("estoque-alerta");
            conteudo.getChildren().add(card);
        }

        private static Label linhaAlerta(String texto) {
            Label linha = new Label(texto);
            linha.getStyleClass().add("estoque-alerta-texto");
            linha.setWrapText(true);
            return linha;
        }

        // ------------------------------------------------------------------ Armazéns

        private Node cardArmazens(List<ArmazemResumo> armazens) {
            VBox card = cardComTitulo("Armazéns");
            if (armazens.isEmpty()) {
                card.getChildren().add(new EstadoVazio(Feather.ARCHIVE, "Nenhum armazém cadastrado ainda.",
                        "Cadastrar o primeiro armazém", () -> abrirArmazem(null)));
                return card;
            }
            GradeResponsiva grade = new GradeResponsiva(Responsivo.CARDS);
            armazens.forEach(a -> grade.getChildren().add(cardArmazem(a)));
            card.getChildren().add(grade);
            return card;
        }

        private Node cardArmazem(ArmazemResumo armazem) {
            Label nome = new Label(armazem.nome());
            nome.getStyleClass().add("terreno-nome");
            nome.setWrapText(true);
            Label livre = new Label("Espaço livre: " + Fmt.sacas(armazem.livre()));
            livre.getStyleClass().add("text-xs");

            Label sacas = new Label(Fmt.numero(armazem.ocupado()) + " / " + Fmt.sacas(armazem.capacidade()));
            sacas.getStyleClass().add("colheita-progresso");
            Label percentual = new Label(Fmt.percentual(armazem.percentual()));
            percentual.getStyleClass().add("colheita-percentual");
            VBox ocupado = new VBox(6,
                    BarraProgresso.ocupacao(armazem.percentual().doubleValue(), armazem.quaseCheio()),
                    new HBox(8, sacas, espaco(), percentual));

            VBox guardado = new VBox(6);
            if (armazem.itens().isEmpty()) {
                Label vazio = new Label("Vazio no momento.");
                vazio.getStyleClass().add("text-xs");
                guardado.getChildren().add(vazio);
            }
            for (ArmazemResumo.Guardado g : armazem.itens()) {
                Label cafe = new Label(g.itemNome());
                cafe.getStyleClass().add("text-sm");
                Label quanto = new Label(Fmt.sacas(g.sacas()));
                quanto.getStyleClass().add("tabela-celula-destaque");
                quanto.setMinWidth(Region.USE_PREF_SIZE);
                guardado.getChildren().add(new HBox(8, cafe, espaco(), quanto));
            }
            VBox.setVgrow(guardado, Priority.ALWAYS);

            Button editar = Botoes.criar(Botoes.Variante.FANTASMA, Botoes.Tamanho.PEQUENO, "Editar", Feather.EDIT_2);
            editar.setOnAction(e -> abrirArmazem(armazem));
            BotaoExcluir excluir = new BotaoExcluir();
            excluir.setAoConfirmar(() -> executarExclusao(() -> service.excluirArmazem(armazem.id()),
                    armazem.nome() + " excluído."));
            HBox rodape = new HBox(8, editar, espaco(), excluir);
            rodape.setAlignment(Pos.CENTER_LEFT);
            rodape.getStyleClass().add("terreno-rodape");

            VBox card = new VBox(16, new VBox(2, nome, livre), ocupado, guardado, rodape);
            card.getStyleClass().add("card");
            return card;
        }

        // ------------------------------------------------------------------ Cafés (itens)

        private Node cardItens(List<ItemEstoqueResumo> itens) {
            VBox card = cardComTitulo("Cafés em Estoque");
            if (itens.isEmpty()) {
                card.getChildren().add(new EstadoVazio(Feather.PACKAGE, "Nenhum café cadastrado no estoque ainda.",
                        "Cadastrar o primeiro café", () -> abrirItem(null)));
                return card;
            }
            Tabela tabela = new Tabela(List.of(
                    new Tabela.Coluna("Café", 22),
                    new Tabela.Coluna("Saldo", 13, HPos.RIGHT),
                    new Tabela.Coluna("Nível", 20),
                    new Tabela.Coluna("Situação", 12),
                    new Tabela.Coluna("Onde está", 16),
                    new Tabela.Coluna("", 17, HPos.RIGHT)));
            for (ItemEstoqueResumo item : itens) {
                Label nome = Tabela.destaque(item.nome());
                nome.setWrapText(true);
                BarraProgresso barra = BarraProgresso.porNivel(item.percentual());
                barra.setPrefWidth(150);
                Label ideal = new Label(Fmt.percentual(item.percentual()) + " de " + Fmt.sacas(item.estoqueIdeal()));
                ideal.getStyleClass().add("text-xs");
                Badge situacao = item.movimentado() ? new Badge(Status.de(item.nivel()))
                        : Badge.categoria("Sem entrada");
                Label onde = Tabela.texto(item.locais().stream().map(ItemEstoqueResumo.Local::armazemNome)
                        .collect(Collectors.joining(", ")));
                onde.setWrapText(true);

                Button movimentar = Botoes.icone(Feather.REPEAT, Botoes.Variante.FANTASMA, "Movimentar");
                movimentar.getStyleClass().add("btn-sm");
                movimentar.setOnAction(e -> abrirMovimentacao(item.id()));
                Button editar = Botoes.icone(Feather.EDIT_2, Botoes.Variante.FANTASMA, "Editar");
                editar.getStyleClass().add("btn-sm");
                editar.setOnAction(e -> abrirItem(item));
                BotaoExcluir excluir = new BotaoExcluir();
                excluir.setAoConfirmar(() -> executarExclusao(() -> service.excluirItem(item.id()),
                        item.nome() + " excluído do estoque."));
                tabela.adicionarLinha(nome, Tabela.texto(Fmt.sacas(item.saldo())), new VBox(4, barra, ideal),
                        situacao, onde, Tabela.grupo(movimentar, editar, excluir));
            }
            card.getChildren().add(tabela);
            return card;
        }

        // ------------------------------------------------------------------ Movimentações

        private Node cardMovimentacoes(List<MovimentacaoResumo> todas) {
            VBox card = cardComTitulo("Movimentações");
            if (todas.isEmpty()) {
                card.getChildren().add(new EstadoVazio(Feather.REPEAT, "Nenhuma movimentação registrada ainda.",
                        "Registrar movimentação", () -> abrirMovimentacao(null)));
                return card;
            }
            if (todas.size() > LINHAS_RECENTES) {
                Button alternar = Botoes.link(mostrarTodas ? "Ver só as recentes"
                        : "Ver todas (" + todas.size() + ")");
                alternar.setOnAction(e -> {
                    mostrarTodas = !mostrarTodas;
                    mostrar(ultimoPainel);
                });
                Node titulo = card.getChildren().removeFirst();
                HBox topo = new HBox(8, titulo, espaco(), alternar);
                topo.setAlignment(Pos.CENTER_LEFT);
                card.getChildren().add(topo);
            }
            Tabela tabela = new Tabela(List.of(
                    new Tabela.Coluna("Data", 11),
                    new Tabela.Coluna("Tipo", 13),
                    new Tabela.Coluna("Café", 19),
                    new Tabela.Coluna("Sacas", 12, HPos.RIGHT),
                    new Tabela.Coluna("Armazém", 17),
                    new Tabela.Coluna("Observação", 16),
                    new Tabela.Coluna("", 12, HPos.RIGHT)));
            todas.stream().limit(mostrarTodas ? Long.MAX_VALUE : LINHAS_RECENTES).forEach(m -> {
                String sinal = switch (m.tipo()) {
                    case ENTRADA -> "+";
                    case SAIDA -> "−";
                    case TRANSFERENCIA -> "";
                };
                BotaoExcluir excluir = new BotaoExcluir();
                excluir.setAoConfirmar(() -> executarExclusao(() -> service.excluirMovimentacao(m.id()),
                        "Movimentação excluída."));
                Label cafe = Tabela.texto(m.itemNome());
                cafe.setWrapText(true);
                Label caminho = Tabela.texto(m.caminho());
                caminho.setWrapText(true);
                Label observacao = Tabela.texto(m.observacao());
                observacao.setWrapText(true);
                tabela.adicionarLinha(Tabela.destaque(Fmt.data(m.data())), new Badge(Status.de(m.tipo())), cafe,
                        Tabela.texto(sinal + Fmt.sacas(m.sacas())), caminho, observacao, Tabela.grupo(excluir));
            });
            card.getChildren().add(tabela);
            return card;
        }

        private void executarExclusao(Runnable acao, String mensagem) {
            Task<Void> tarefa = Tarefas.de(() -> {
                acao.run();
                return null;
            });
            tarefa.setOnSucceeded(e -> {
                Toast.sucesso(mensagem);
                carregar();
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir."));
            Tarefas.executar(tarefa);
        }

        // ------------------------------------------------------------------ Formulário de movimentação

        /** Modal Movimentação. Os campos de armazém aparecem conforme o tipo escolhido. */
        private void abrirMovimentacao(UUID itemInicial) {
            if (ultimoPainel == null) {
                return;
            }
            List<ArmazemResumo> armazens = ultimoPainel.armazens();
            List<ItemEstoqueResumo> itens = ultimoPainel.itens();
            if (armazens.isEmpty() || itens.isEmpty()) {
                Toast.erro(armazens.isEmpty() ? "Cadastre um armazém antes de movimentar o estoque."
                        : "Cadastre um café no estoque antes de movimentar.");
                return;
            }
            Select<TipoMovimentacao> campoTipo = new Select<>("Selecione o tipo", TipoMovimentacao::rotulo);
            campoTipo.setItens(List.of(TipoMovimentacao.values()));
            campoTipo.setValue(TipoMovimentacao.ENTRADA);
            Select<ItemEstoqueResumo> campoItem = new Select<>("Selecione o café", ItemEstoqueResumo::nome);
            campoItem.setItens(itens);
            itens.stream().filter(i -> itens.size() == 1 || i.id().equals(itemInicial)).findFirst()
                    .ifPresent(campoItem::setValue);
            Select<ArmazemResumo> campoOrigem = new Select<>("De onde sai", ArmazemResumo::nome);
            campoOrigem.setItens(armazens);
            Select<ArmazemResumo> campoDestino = new Select<>("Para onde vai", ArmazemResumo::nome);
            campoDestino.setItens(armazens);
            if (armazens.size() == 1) {
                campoOrigem.setValue(armazens.getFirst());
                campoDestino.setValue(armazens.getFirst());
            }
            TextField campoSacas = new TextField();
            campoSacas.setPromptText("Ex.: 120");
            Data campoData = new Data(LocalDate.now());
            TextField campoObservacao = new TextField();
            campoObservacao.setPromptText("Ex.: venda para a cooperativa");

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(MovimentacaoForm.TIPO, new CampoFormulario("Tipo", campoTipo));
            campos.put(MovimentacaoForm.ITEM, new CampoFormulario("Café", campoItem));
            campos.put(MovimentacaoForm.ORIGEM, new CampoFormulario("Armazém de saída", campoOrigem));
            campos.put(MovimentacaoForm.DESTINO, new CampoFormulario("Armazém de entrada", campoDestino));
            campos.put(MovimentacaoForm.SACAS, new CampoFormulario("Sacas", campoSacas));
            campos.put(MovimentacaoForm.DATA, new CampoFormulario("Data", campoData));
            campos.put(MovimentacaoForm.OBSERVACAO, new CampoFormulario("Observação (opcional)", campoObservacao));

            Runnable atualizar = () -> {
                TipoMovimentacao tipo = campoTipo.getValue();
                CampoFormulario origem = campos.get(MovimentacaoForm.ORIGEM);
                CampoFormulario destino = campos.get(MovimentacaoForm.DESTINO);
                exibir(origem, tipo.temOrigem());
                exibir(destino, tipo.temDestino());
                origem.setAjuda(campoItem.getValue() == null || campoOrigem.getValue() == null ? null
                        : "Disponível hoje: " + Fmt.sacas(saldoEm(campoItem.getValue(), campoOrigem.getValue())));
                destino.setAjuda(campoDestino.getValue() == null ? null
                        : "Espaço livre hoje: " + Fmt.sacas(campoDestino.getValue().livre()));
            };
            campoTipo.valueProperty().addListener((o, antes, depois) -> atualizar.run());
            campoItem.valueProperty().addListener((o, antes, depois) -> atualizar.run());
            campoOrigem.valueProperty().addListener((o, antes, depois) -> atualizar.run());
            campoDestino.valueProperty().addListener((o, antes, depois) -> atualizar.run());
            atualizar.run();

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Registrar");
            Modal modal = Modal.abrirLargo("Movimentar Estoque", "O saldo é atualizado sozinho, em sacas de 60 kg.",
                    new VBox(16,
                            new LinhaCampos(campos.get(MovimentacaoForm.TIPO), campos.get(MovimentacaoForm.ITEM)),
                            new LinhaCampos(campos.get(MovimentacaoForm.ORIGEM), campos.get(MovimentacaoForm.DESTINO)),
                            new LinhaCampos(campos.get(MovimentacaoForm.SACAS), campos.get(MovimentacaoForm.DATA)),
                            campos.get(MovimentacaoForm.OBSERVACAO)), cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> errosDigitacao = new LinkedHashMap<>();
                BigDecimal sacas = LeituraNumero.decimal(campoSacas.getText(), MovimentacaoForm.SACAS, errosDigitacao);
                CampoFormulario.mostrarErros(campos, errosDigitacao);
                if (!errosDigitacao.isEmpty()) {
                    return;
                }
                ItemEstoqueResumo item = campoItem.getValue();
                ArmazemResumo origem = campoOrigem.getValue();
                ArmazemResumo destino = campoDestino.getValue();
                MovimentacaoForm form = new MovimentacaoForm(campoTipo.getValue(), item == null ? null : item.id(),
                        origem == null ? null : origem.id(), destino == null ? null : destino.id(), sacas,
                        campoData.getValue(), campoObservacao.getText());
                Task<MovimentacaoResumo> tarefa = Tarefas.de(() -> service.movimentar(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(tarefa.getValue().tipo().rotulo() + " de "
                            + Fmt.sacas(tarefa.getValue().sacas()) + " registrada.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível registrar a movimentação. Tente novamente."));
                Botoes.executar(salvar, "Registrando…", tarefa);
            });
        }

        private static BigDecimal saldoEm(ItemEstoqueResumo item, ArmazemResumo armazem) {
            return item.locais().stream().filter(l -> l.armazemId().equals(armazem.id()))
                    .map(ItemEstoqueResumo.Local::sacas).findFirst().orElse(BigDecimal.ZERO);
        }

        // ------------------------------------------------------------------ Formulários de café e armazém

        private void abrirItem(ItemEstoqueResumo existente) {
            boolean novo = existente == null;
            TextField nome = new TextField(novo ? "" : existente.nome());
            nome.setPromptText("Ex.: Bourbon beneficiado");
            TextField ideal = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.estoqueIdeal()));
            ideal.setPromptText("Ex.: 300");
            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(ItemEstoqueForm.NOME, new CampoFormulario("Nome do café", nome));
            campos.put(ItemEstoqueForm.IDEAL, new CampoFormulario("Estoque ideal (sacas)", ideal));
            campos.get(ItemEstoqueForm.IDEAL).setAjuda("Avisa com até 40% disso (baixo) e até 20% (crítico).");
            abrirCadastro(novo ? "Novo Café no Estoque" : "Editar café: " + existente.nome(),
                    novo ? "O saldo começa em zero; depois registre a entrada." : null, campos, ideal,
                    ItemEstoqueForm.IDEAL, valor -> service.salvarItem(new ItemEstoqueForm(
                            novo ? null : existente.id(), nome.getText(), valor)),
                    novo ? "Café cadastrado no estoque." : "Alterações salvas.");
        }

        private void abrirArmazem(ArmazemResumo existente) {
            boolean novo = existente == null;
            TextField nome = new TextField(novo ? "" : existente.nome());
            nome.setPromptText("Ex.: Tulha principal");
            TextField capacidade = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.capacidade()));
            capacidade.setPromptText("Ex.: 500");
            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(ArmazemForm.NOME, new CampoFormulario("Nome do armazém", nome));
            campos.put(ArmazemForm.CAPACIDADE, new CampoFormulario("Capacidade (sacas)", capacidade));
            campos.get(ArmazemForm.CAPACIDADE).setAjuda("Quantas sacas de 60 kg cabem nele.");
            abrirCadastro(novo ? "Novo Armazém" : "Editar armazém: " + existente.nome(), null, campos, capacidade,
                    ArmazemForm.CAPACIDADE, valor -> service.salvarArmazem(new ArmazemForm(
                            novo ? null : existente.id(), nome.getText(), valor)),
                    novo ? "Armazém cadastrado." : "Alterações salvas.");
        }

        /** Os dois cadastros têm a mesma forma: um nome e um número em sacas. */
        private void abrirCadastro(String titulo, String descricao, Map<String, CampoFormulario> campos,
                TextField campoNumero, String chaveNumero, Function<BigDecimal, UUID> gravar,
                String mensagem) {
            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrir(titulo, descricao, new VBox(16, campos.values().toArray(Node[]::new)),
                    cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> errosDigitacao = new LinkedHashMap<>();
                BigDecimal valor = LeituraNumero.decimal(campoNumero.getText(), chaveNumero, errosDigitacao);
                CampoFormulario.mostrarErros(campos, errosDigitacao);
                if (!errosDigitacao.isEmpty()) {
                    return;
                }
                Task<UUID> tarefa = Tarefas.de(() -> gravar.apply(valor));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(mensagem);
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
        }

        // ------------------------------------------------------------------ Apoio

        private static VBox cardComTitulo(String texto) {
            Label titulo = new Label(texto);
            titulo.getStyleClass().add("card-title");
            VBox card = new VBox(16, titulo);
            card.getStyleClass().add("card");
            return card;
        }

        private static Region espaco() {
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            return espaco;
        }

        private static void exibir(Node no, boolean visivel) {
            no.setVisible(visivel);
            no.setManaged(visivel);
        }

        private static String contar(int quantidade, String palavra) {
            return quantidade + " " + palavra + (quantidade == 1 ? "" : "s");
        }
    }
}
