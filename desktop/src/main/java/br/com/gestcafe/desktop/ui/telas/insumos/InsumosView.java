package br.com.gestcafe.desktop.ui.telas.insumos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javafx.concurrent.Task;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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

import br.com.gestcafe.core.insumo.CategoriaInsumo;
import br.com.gestcafe.core.insumo.CompraForm;
import br.com.gestcafe.core.insumo.CompraResumo;
import br.com.gestcafe.core.insumo.IndicadoresInsumos;
import br.com.gestcafe.core.insumo.InsumoForm;
import br.com.gestcafe.core.insumo.InsumoResumo;
import br.com.gestcafe.core.insumo.InsumoService;
import br.com.gestcafe.core.insumo.InsumoService.PainelInsumos;
import br.com.gestcafe.core.insumo.UnidadeInsumo;
import br.com.gestcafe.core.insumo.UsoForm;
import br.com.gestcafe.core.insumo.UsoResumo;
import br.com.gestcafe.core.reposicao.AlvoReposicao;
import br.com.gestcafe.core.reposicao.SolicitacaoResumo;
import br.com.gestcafe.core.terreno.TerrenoResumo;
import br.com.gestcafe.core.terreno.TerrenoService;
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
import br.com.gestcafe.desktop.ui.componentes.InfoGrid;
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
 * Tela Insumos: KPIs calculados, cartão vermelho do que precisa repor, cards dos insumos e,
 * à direita, os pedidos de reposição e o histórico de uso.
 * Modais: cadastro, compra, uso e detalhes (com o histórico do insumo).
 */
@Component
public class InsumosView implements FabricaTela {

    /** Quantos usos o histórico da direita mostra. */
    static final int USOS_RECENTES = 8;

    private final InsumoService service;
    private final TerrenoService terrenos;
    private final PedidosReposicao pedidos;

    public InsumosView(InsumoService service, TerrenoService terrenos, PedidosReposicao pedidos) {
        this.service = service;
        this.terrenos = terrenos;
        this.pedidos = pedidos;
    }

    @Override
    public Rota rota() {
        return Rota.INSUMOS;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Tudo o que a tela busca de uma vez. */
    private record Dados(PainelInsumos painel, List<SolicitacaoResumo> pendentes) {
    }

    /** Opção da lista de terrenos; {@code id} nulo = uso geral. */
    private record OpcaoTerreno(UUID id, String nome) {
    }

    /** Uma instância por abertura da tela (guarda os nós dela). */
    private final class Tela {

        private final KpiCard tipos = new KpiCard("Tipos de Insumo", Feather.DROPLET, KpiCard.Cor.VINHO);
        private final KpiCard alertas = new KpiCard("Itens em Alerta", Feather.ALERT_TRIANGLE, KpiCard.Cor.DOURADO);
        private final KpiCard valor = new KpiCard("Valor em Estoque", Feather.DOLLAR_SIGN, KpiCard.Cor.AZUL);
        private final KpiCard uso = new KpiCard("Uso do Mês", Feather.TRENDING_DOWN, KpiCard.Cor.MARROM);
        private final VBox conteudo = new VBox(24);
        private final VBox raiz;
        private PainelInsumos painel;

        Tela() {
            Button novo = Botoes.contorno("Novo Insumo", Feather.PLUS);
            novo.setOnAction(e -> abrirCadastro(null));
            Button usar = Botoes.contorno("Registrar Uso", Feather.EDIT_3);
            usar.setOnAction(e -> abrirUso(null));
            Button comprar = Botoes.primario("Registrar Compra", Feather.SHOPPING_CART);
            comprar.setOnAction(e -> abrirCompra(null));
            raiz = new VBox(24,
                    new CabecalhoPagina(Rota.INSUMOS.rotulo(), Rota.INSUMOS.subtitulo(), novo, usar, comprar),
                    new GradeResponsiva(Responsivo.KPIS, tipos, alertas, valor, uso), conteudo);
            carregar();
        }

        private void carregar() {
            Task<Dados> tarefa = Tarefas.de(() -> new Dados(service.painel(), pedidos.pendentes(AlvoReposicao.INSUMO)));
            tarefa.setOnSucceeded(e -> mostrar(tarefa.getValue()));
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar os insumos."));
            Tarefas.executar(tarefa);
        }

        private void mostrar(Dados dados) {
            painel = dados.painel();
            mostrarIndicadores(painel.indicadores());
            if (painel.insumos().isEmpty()) {
                VBox vazio = new VBox(new EstadoVazio(Feather.DROPLET, "Nenhum insumo cadastrado ainda.",
                        "Cadastrar o primeiro insumo", () -> abrirCadastro(null)));
                vazio.getStyleClass().add("card");
                conteudo.getChildren().setAll(vazio);
                return;
            }
            VBox esquerda = new VBox(16);
            List<InsumoResumo> repor = painel.insumos().stream().filter(InsumoResumo::emAlerta).toList();
            if (!repor.isEmpty()) {
                esquerda.getChildren().add(cardReposicao(repor, dados.pendentes()));
            }
            GradeResponsiva grade = new GradeResponsiva(Responsivo.DUAS_COLUNAS);
            painel.insumos().forEach(i -> grade.getChildren().add(cardInsumo(i)));
            esquerda.getChildren().add(grade);

            VBox direita = new VBox(16);
            if (!dados.pendentes().isEmpty()) {
                direita.getChildren().add(pedidos.card(dados.pendentes(), this::carregar));
            }
            direita.getChildren().add(historicoDeUso(painel.usos()));

            GridPane colunas = new GridPane();
            colunas.setHgap(24);
            ColumnConstraints larga = new ColumnConstraints();
            larga.setPercentWidth(66);
            ColumnConstraints estreita = new ColumnConstraints();
            estreita.setPercentWidth(34);
            colunas.getColumnConstraints().addAll(larga, estreita);
            GridPane.setValignment(esquerda, VPos.TOP);
            GridPane.setValignment(direita, VPos.TOP);
            colunas.add(esquerda, 0, 0);
            colunas.add(direita, 1, 0);
            conteudo.getChildren().setAll(colunas);
        }

        private void mostrarIndicadores(IndicadoresInsumos kpis) {
            tipos.setValor(String.valueOf(kpis.tipos()));
            tipos.setIndicador(kpis.tipos() == 0 ? "Nenhum cadastrado" : kpis.categorias() == 1 ? "em 1 categoria"
                    : "em " + kpis.categorias() + " categorias", KpiCard.Tendencia.NEUTRA);

            alertas.setValor(String.valueOf(kpis.emAlerta()));
            alertas.setIndicador(kpis.emAlerta() == 0 ? "Nenhum insumo em falta"
                    : kpis.criticos() == 0 ? "Precisam de reposição"
                            : kpis.criticos() + (kpis.criticos() == 1 ? " em nível crítico" : " em níveis críticos"),
                    kpis.emAlerta() == 0 ? KpiCard.Tendencia.NEUTRA : KpiCard.Tendencia.NEGATIVA);

            valor.setValor(Fmt.moeda(kpis.valorEmEstoque()));
            valor.setIndicador(kpis.semPreco() == 0 ? "Saldo × preço da última compra"
                    : "Sem contar " + kpis.semPreco() + (kpis.semPreco() == 1 ? " insumo" : " insumos")
                            + " sem preço", KpiCard.Tendencia.NEUTRA);

            uso.setValor(Fmt.moeda(kpis.valorUsadoMes()));
            uso.setIndicador(kpis.usosMes() == 1 ? "1 uso registrado" : kpis.usosMes() + " usos registrados",
                    KpiCard.Tendencia.NEUTRA);
        }

        // ------------------------------------------------------------------ Reposição

        /** Cartão vermelho com o que está baixo ou crítico. */
        private Node cardReposicao(List<InsumoResumo> repor, List<SolicitacaoResumo> pendentes) {
            FontIcon icone = new FontIcon(Feather.ALERT_OCTAGON);
            icone.getStyleClass().add("reposicao-icone");
            Label titulo = new Label("Precisa de reposição");
            titulo.getStyleClass().add("reposicao-titulo");
            HBox topo = new HBox(8, icone, titulo);
            topo.setAlignment(Pos.CENTER_LEFT);
            VBox card = new VBox(10, topo);
            for (InsumoResumo i : repor) {
                // Baixo também vale acima do mínimo (até 40% do máximo): a frase diz qual dos dois é o motivo.
                String motivo = i.abaixoDoMinimo()
                        ? "mínimo " + Fmt.quantidade(i.minimo(), i.unidade())
                        : Fmt.percentual(i.percentual()) + " do máximo de " + Fmt.quantidade(i.maximo(), i.unidade());
                Label texto = new Label(i.nome() + ": " + Fmt.quantidade(i.saldo(), i.unidade()) + " (" + motivo + ")");
                texto.getStyleClass().add("reposicao-texto");
                texto.setWrapText(true);
                texto.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(texto, Priority.ALWAYS);
                HBox linha = new HBox(12, texto, pedidos.botaoPedir(pendentes, AlvoReposicao.INSUMO, i.id(), i.nome(),
                        i.unidade().plural(), i.sugestaoDeCompra(), this::carregar));
                linha.setAlignment(Pos.CENTER_LEFT);
                card.getChildren().add(linha);
            }
            card.getStyleClass().add("reposicao-card");
            return card;
        }

        // ------------------------------------------------------------------ Card do insumo

        private Node cardInsumo(InsumoResumo insumo) {
            Label nome = new Label(insumo.nome());
            nome.getStyleClass().add("terreno-nome");
            nome.setWrapText(true);
            Label origem = new Label(insumo.categoria().rotulo()
                    + (insumo.fornecedor() == null ? "" : " · " + insumo.fornecedor()));
            origem.getStyleClass().add("text-xs");
            origem.setWrapText(true);
            VBox nomes = new VBox(2, nome, origem);
            HBox.setHgrow(nomes, Priority.ALWAYS);
            Badge selo = insumo.movimentado() ? new Badge(Status.de(insumo.nivel())) : Badge.categoria("Sem entrada");
            selo.setMinWidth(Region.USE_PREF_SIZE);
            HBox topo = new HBox(8, nomes, selo);

            Label saldo = new Label(Fmt.quantidade(insumo.saldo(), insumo.unidade()));
            saldo.getStyleClass().add("insumo-saldo");
            Label minimo = new Label("Mín. " + Fmt.numero(insumo.minimo()));
            Label percentual = new Label(Fmt.percentual(insumo.percentual()));
            percentual.getStyleClass().add("colheita-percentual");
            Label maximo = new Label("Máx. " + Fmt.numero(insumo.maximo()));
            minimo.getStyleClass().add("text-xs");
            maximo.getStyleClass().add("text-xs");
            VBox nivel = new VBox(6, saldo, BarraProgresso.comNivel(insumo.percentual(), insumo.nivel()),
                    new HBox(minimo, espaco(), percentual, espaco(), maximo));

            InfoGrid info = new InfoGrid();
            info.adicionar("Preço", insumo.preco() == null ? null
                    : Fmt.moeda(insumo.preco()) + " / " + insumo.unidade().singular());
            info.adicionar("Última compra", insumo.ultimaCompra() == null ? null : Fmt.data(insumo.ultimaCompra()));

            Button usar = Botoes.criar(Botoes.Variante.PRIMARIO, Botoes.Tamanho.PEQUENO, "Registrar Uso", null);
            usar.setOnAction(e -> abrirUso(insumo.id()));
            Button comprar = Botoes.criar(Botoes.Variante.CONTORNO, Botoes.Tamanho.PEQUENO, "Comprar", null);
            comprar.setOnAction(e -> abrirCompra(insumo.id()));
            Button detalhes = Botoes.criar(Botoes.Variante.FANTASMA, Botoes.Tamanho.PEQUENO, "Detalhes", null);
            detalhes.setOnAction(e -> abrirDetalhes(insumo));
            HBox rodape = new HBox(8, usar, comprar, espaco(), detalhes);
            rodape.setAlignment(Pos.CENTER_LEFT);
            rodape.getStyleClass().add("terreno-rodape");

            Region folga = new Region();
            VBox.setVgrow(folga, Priority.ALWAYS);
            VBox card = new VBox(14, topo, nivel, info, folga, rodape);
            card.getStyleClass().add("card");
            return card;
        }

        // ------------------------------------------------------------------ Histórico de uso

        private Node historicoDeUso(List<UsoResumo> usos) {
            Label titulo = new Label("Histórico de Uso");
            titulo.getStyleClass().add("card-title");
            VBox card = new VBox(12, titulo);
            card.getStyleClass().add("card");
            if (usos.isEmpty()) {
                Label vazio = new Label("Nenhum uso registrado ainda.");
                vazio.getStyleClass().add("text-sm");
                card.getChildren().add(vazio);
            }
            for (UsoResumo u : usos.stream().limit(USOS_RECENTES).toList()) {
                Label nome = new Label(u.insumoNome());
                nome.getStyleClass().add("tabela-celula-destaque");
                nome.setWrapText(true);
                HBox.setHgrow(nome, Priority.ALWAYS);
                nome.setMaxWidth(Double.MAX_VALUE);
                Label quanto = new Label(Fmt.quantidade(u.quantidade(), u.unidade()));
                quanto.getStyleClass().add("tabela-celula");
                quanto.setMinWidth(Region.USE_PREF_SIZE);
                Label onde = new Label(Fmt.data(u.data()) + " · " + terreno(u));
                onde.getStyleClass().add("text-xs");
                onde.setWrapText(true);
                VBox linha = new VBox(2, new HBox(8, nome, quanto), onde);
                linha.getStyleClass().add("atividade");
                card.getChildren().add(linha);
            }
            if (usos.size() > USOS_RECENTES) {
                Label mais = new Label("Os mais antigos ficam em Detalhes, no card do insumo.");
                mais.getStyleClass().add("text-xs");
                mais.setWrapText(true);
                card.getChildren().add(mais);
            }
            return card;
        }

        // ------------------------------------------------------------------ Detalhes

        private void abrirDetalhes(InsumoResumo insumo) {
            InfoGrid info = new InfoGrid();
            info.adicionar("Saldo", Fmt.quantidade(insumo.saldo(), insumo.unidade()));
            info.adicionar("Valor em estoque", insumo.valorEmEstoque() == null ? null
                    : Fmt.moeda(insumo.valorEmEstoque()));
            info.adicionar("Categoria", insumo.categoria().rotulo());
            info.adicionar("Fornecedor", insumo.fornecedor());

            List<CompraResumo> compras = painel.compras().stream().filter(c -> c.insumoId().equals(insumo.id()))
                    .toList();
            List<UsoResumo> usos = painel.usos().stream().filter(u -> u.insumoId().equals(insumo.id())).toList();
            VBox corpo = new VBox(16, info);

            BotaoExcluir excluir = new BotaoExcluir();
            Button fechar = Botoes.secundario("Fechar");
            Button editar = Botoes.primario("Editar", Feather.EDIT_2);
            boolean podeExcluir = compras.isEmpty() && usos.isEmpty();
            Node[] rodape = podeExcluir ? new Node[] {excluir, espaco(), fechar, editar}
                    : new Node[] {fechar, editar};
            Modal modal = Modal.abrirLargo(insumo.nome(), podeExcluir ? null
                    : "Para corrigir uma compra ou um uso, exclua e registre de novo.", corpo, rodape);
            corpo.getChildren().addAll(secao("Compras e entradas", compras.isEmpty(), tabelaCompras(compras, modal)),
                    secao("Usos", usos.isEmpty(), tabelaUsos(usos, modal)));

            excluir.setAoConfirmar(() -> {
                modal.fechar();
                executarExclusao(() -> service.excluir(insumo.id()), insumo.nome() + " excluído.");
            });
            fechar.setOnAction(e -> modal.fechar());
            editar.setOnAction(e -> {
                modal.fechar();
                abrirCadastro(insumo);
            });
        }

        private static Node secao(String titulo, boolean vazia, Node tabela) {
            Label rotulo = new Label(titulo);
            rotulo.getStyleClass().add("campo-rotulo");
            Label nada = new Label("Nenhum registro ainda.");
            nada.getStyleClass().add("text-xs");
            return new VBox(8, rotulo, vazia ? nada : tabela);
        }

        private Tabela tabelaCompras(List<CompraResumo> compras, Modal modal) {
            Tabela tabela = new Tabela(List.of(
                    new Tabela.Coluna("Data", 19),
                    new Tabela.Coluna("Quantidade", 20, HPos.RIGHT),
                    new Tabela.Coluna("Preço", 17, HPos.RIGHT),
                    new Tabela.Coluna("Total", 24, HPos.RIGHT),
                    new Tabela.Coluna("", 20, HPos.RIGHT)));
            for (CompraResumo c : compras) {
                BotaoExcluir excluir = new BotaoExcluir();
                excluir.setAoConfirmar(() -> {
                    modal.fechar();
                    executarExclusao(() -> service.excluirCompra(c.id()), c.comDespesa()
                            ? "Compra e despesa excluídas." : "Entrada excluída.");
                });
                tabela.adicionarLinha(Tabela.destaque(Fmt.data(c.data())),
                        Tabela.texto("+" + Fmt.quantidade(c.quantidade(), c.unidade())),
                        Tabela.texto(c.preco() == null ? null : Fmt.moeda(c.preco())),
                        Tabela.texto(c.comDespesa() ? Fmt.moeda(c.total()) : "Sem despesa"), Tabela.grupo(excluir));
            }
            return tabela;
        }

        private Tabela tabelaUsos(List<UsoResumo> usos, Modal modal) {
            Tabela tabela = new Tabela(List.of(
                    new Tabela.Coluna("Data", 19),
                    new Tabela.Coluna("Quantidade", 20, HPos.RIGHT),
                    new Tabela.Coluna("Onde e observação", 41),
                    new Tabela.Coluna("", 20, HPos.RIGHT)));
            for (UsoResumo u : usos) {
                BotaoExcluir excluir = new BotaoExcluir();
                excluir.setAoConfirmar(() -> {
                    modal.fechar();
                    executarExclusao(() -> service.excluirUso(u.id()), "Uso excluído.");
                });
                Label onde = Tabela.texto(terreno(u) + (u.observacao() == null ? "" : " · " + u.observacao()));
                onde.setWrapText(true);
                tabela.adicionarLinha(Tabela.destaque(Fmt.data(u.data())),
                        Tabela.texto("−" + Fmt.quantidade(u.quantidade(), u.unidade())), onde,
                        Tabela.grupo(excluir));
            }
            return tabela;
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

        // ------------------------------------------------------------------ Compra

        private void abrirCompra(UUID inicial) {
            if (semInsumos()) {
                return;
            }
            Select<InsumoResumo> insumo = selectInsumo(inicial);
            Data data = new Data(LocalDate.now());
            TextField quantidade = new TextField();
            quantidade.setPromptText("Ex.: 500");
            TextField preco = new TextField();
            preco.setPromptText("Ex.: 4,50");
            TextField fornecedor = new TextField();
            fornecedor.setPromptText("Ex.: Cooperativa");
            CheckBox despesa = new CheckBox("Lançar como despesa no Financeiro");
            despesa.setSelected(true);
            Label ajudaDespesa = new Label("Desmarque se o produto já estava na fazenda e não foi comprado agora.");
            ajudaDespesa.getStyleClass().add("campo-ajuda");
            Label total = new Label();
            total.getStyleClass().add("insumo-total");

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(CompraForm.INSUMO, new CampoFormulario("Insumo", insumo));
            campos.put(CompraForm.DATA, new CampoFormulario("Data", data));
            campos.put(CompraForm.QUANTIDADE, new CampoFormulario("Quantidade", quantidade));
            campos.put(CompraForm.PRECO, new CampoFormulario("Preço por unidade (R$)", preco));
            campos.put(CompraForm.FORNECEDOR, new CampoFormulario("Fornecedor (opcional)", fornecedor));

            Runnable aoEscolher = () -> {
                InsumoResumo i = insumo.getValue();
                if (i == null) {
                    return;
                }
                preco.setText(LeituraNumero.paraCampo(i.preco()));
                fornecedor.setText(i.fornecedor() == null ? "" : i.fornecedor());
                campos.get(CompraForm.QUANTIDADE).setAjuda("Em " + i.unidade().plural() + ". Hoje há "
                        + Fmt.quantidade(i.saldo(), i.unidade()) + ".");
                campos.get(CompraForm.PRECO).setAjuda("Valor de 1 " + i.unidade().singular() + ".");
            };
            Runnable somar = () -> total.setText("Total: " + Fmt.moeda(CompraResumo.total(
                    lerSemErro(quantidade.getText()), lerSemErro(preco.getText()))));
            insumo.valueProperty().addListener((o, antes, depois) -> aoEscolher.run());
            quantidade.textProperty().addListener((o, antes, depois) -> somar.run());
            preco.textProperty().addListener((o, antes, depois) -> somar.run());
            aoEscolher.run();
            somar.run();

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Registrar");
            Modal modal = Modal.abrirLargo("Registrar Compra", "O saldo e o preço do insumo são atualizados sozinhos.",
                    new VBox(16,
                            new LinhaCampos(campos.get(CompraForm.INSUMO), campos.get(CompraForm.DATA)),
                            new LinhaCampos(campos.get(CompraForm.QUANTIDADE), campos.get(CompraForm.PRECO)),
                            campos.get(CompraForm.FORNECEDOR), new VBox(4, despesa, ajudaDespesa), total),
                    cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> erros = new LinkedHashMap<>();
                BigDecimal quanto = LeituraNumero.decimal(quantidade.getText(), CompraForm.QUANTIDADE, erros);
                BigDecimal porUnidade = LeituraNumero.decimal(preco.getText(), CompraForm.PRECO, erros);
                CampoFormulario.mostrarErros(campos, erros);
                if (!erros.isEmpty()) {
                    return;
                }
                CompraForm form = new CompraForm(id(insumo), data.getValue(), quanto, porUnidade,
                        fornecedor.getText(), despesa.isSelected());
                Task<CompraResumo> tarefa = Tarefas.de(() -> service.comprar(form));
                tarefa.setOnSucceeded(ev -> {
                    CompraResumo c = tarefa.getValue();
                    modal.fechar();
                    Toast.sucesso(c.comDespesa() ? "Compra registrada. Despesa de " + Fmt.moeda(c.total()) + " lançada."
                            : "Entrada registrada, sem despesa.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível registrar a compra. Tente novamente."));
                Botoes.executar(salvar, "Registrando…", tarefa);
            });
        }

        // ------------------------------------------------------------------ Uso

        private void abrirUso(UUID inicial) {
            if (semInsumos()) {
                return;
            }
            Select<InsumoResumo> insumo = selectInsumo(inicial);
            Data data = new Data(LocalDate.now());
            TextField quantidade = new TextField();
            quantidade.setPromptText("Ex.: 120");
            Select<OpcaoTerreno> terreno = new Select<>("Selecione o terreno", OpcaoTerreno::nome);
            OpcaoTerreno geral = new OpcaoTerreno(null, "Uso geral (sem terreno)");
            terreno.setItens(List.of(geral));
            terreno.setValue(geral);
            TextField observacao = new TextField();
            observacao.setPromptText("Ex.: adubação de cobertura");

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(UsoForm.INSUMO, new CampoFormulario("Insumo", insumo));
            campos.put(UsoForm.DATA, new CampoFormulario("Data", data));
            campos.put(UsoForm.QUANTIDADE, new CampoFormulario("Quantidade", quantidade));
            campos.put(UsoForm.TERRENO, new CampoFormulario("Onde foi usado", terreno));
            campos.put(UsoForm.OBSERVACAO, new CampoFormulario("Observação (opcional)", observacao));
            Runnable aoEscolher = () -> campos.get(UsoForm.QUANTIDADE).setAjuda(insumo.getValue() == null ? null
                    : "Disponível hoje: " + Fmt.quantidade(insumo.getValue().saldo(), insumo.getValue().unidade()));
            insumo.valueProperty().addListener((o, antes, depois) -> aoEscolher.run());
            aoEscolher.run();

            Task<List<TerrenoResumo>> busca = Tarefas.de(terrenos::listar);
            busca.setOnSucceeded(e -> {
                List<OpcaoTerreno> opcoes = new ArrayList<>(List.of(geral));
                busca.getValue().forEach(t -> opcoes.add(new OpcaoTerreno(t.id(), t.nome())));
                terreno.setItens(opcoes);
                terreno.setValue(geral);
            });
            busca.setOnFailed(e -> Erros.tratar(busca.getException(), "Não foi possível carregar os terrenos."));
            Tarefas.executar(busca);

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Registrar");
            Modal modal = Modal.abrirLargo("Registrar Uso", "A quantidade usada sai do saldo do insumo.",
                    new VBox(16,
                            new LinhaCampos(campos.get(UsoForm.INSUMO), campos.get(UsoForm.DATA)),
                            new LinhaCampos(campos.get(UsoForm.QUANTIDADE), campos.get(UsoForm.TERRENO)),
                            campos.get(UsoForm.OBSERVACAO)), cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> erros = new LinkedHashMap<>();
                BigDecimal quanto = LeituraNumero.decimal(quantidade.getText(), UsoForm.QUANTIDADE, erros);
                CampoFormulario.mostrarErros(campos, erros);
                if (!erros.isEmpty()) {
                    return;
                }
                UsoForm form = new UsoForm(id(insumo), terreno.getValue() == null ? null : terreno.getValue().id(),
                        data.getValue(), quanto, observacao.getText());
                Task<UsoResumo> tarefa = Tarefas.de(() -> service.usar(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso("Uso de " + Fmt.quantidade(tarefa.getValue().quantidade(),
                            tarefa.getValue().unidade()) + " registrado.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível registrar o uso. Tente novamente."));
                Botoes.executar(salvar, "Registrando…", tarefa);
            });
        }

        // ------------------------------------------------------------------ Cadastro

        private void abrirCadastro(InsumoResumo existente) {
            boolean novo = existente == null;
            TextField nome = new TextField(novo ? "" : existente.nome());
            nome.setPromptText("Ex.: NPK 20-05-20");
            Select<CategoriaInsumo> categoria = new Select<>("Selecione a categoria", CategoriaInsumo::rotulo);
            categoria.setItens(List.of(CategoriaInsumo.values()));
            categoria.setValue(novo ? null : existente.categoria());
            Select<UnidadeInsumo> unidade = new Select<>("Selecione a unidade", UnidadeInsumo::rotulo);
            unidade.setItens(List.of(UnidadeInsumo.values()));
            unidade.setValue(novo ? UnidadeInsumo.KG : existente.unidade());
            TextField fornecedor = new TextField(novo || existente.fornecedor() == null ? "" : existente.fornecedor());
            fornecedor.setPromptText("Ex.: Cooperativa");
            TextField minimo = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.minimo()));
            minimo.setPromptText("Ex.: 100");
            TextField maximo = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.maximo()));
            maximo.setPromptText("Ex.: 1000");
            TextField preco = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.preco()));
            preco.setPromptText("Ex.: 4,50");

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(InsumoForm.NOME, new CampoFormulario("Nome", nome));
            campos.put(InsumoForm.CATEGORIA, new CampoFormulario("Categoria", categoria));
            campos.put(InsumoForm.UNIDADE, new CampoFormulario("Unidade", unidade));
            campos.put(InsumoForm.FORNECEDOR, new CampoFormulario("Fornecedor (opcional)", fornecedor));
            campos.put(InsumoForm.MINIMO, new CampoFormulario("Estoque mínimo", minimo));
            campos.put(InsumoForm.MAXIMO, new CampoFormulario("Estoque máximo", maximo));
            campos.put(InsumoForm.PRECO, new CampoFormulario("Preço por unidade (R$, opcional)", preco));
            campos.get(InsumoForm.MINIMO).setAjuda("Abaixo disso o sistema avisa.");
            campos.get(InsumoForm.MAXIMO).setAjuda("É a barra cheia (100%).");
            campos.get(InsumoForm.PRECO).setAjuda("Muda sozinho a cada compra registrada.");

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrirLargo(novo ? "Novo Insumo" : "Editar insumo: " + existente.nome(),
                    novo ? "O saldo começa em zero; depois registre a compra ou a entrada." : null,
                    new VBox(16,
                            new LinhaCampos(campos.get(InsumoForm.NOME), campos.get(InsumoForm.CATEGORIA)),
                            new LinhaCampos(campos.get(InsumoForm.UNIDADE), campos.get(InsumoForm.FORNECEDOR)),
                            new LinhaCampos(campos.get(InsumoForm.MINIMO), campos.get(InsumoForm.MAXIMO)),
                            campos.get(InsumoForm.PRECO)), cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                Map<String, String> erros = new LinkedHashMap<>();
                BigDecimal min = LeituraNumero.decimal(minimo.getText(), InsumoForm.MINIMO, erros);
                BigDecimal max = LeituraNumero.decimal(maximo.getText(), InsumoForm.MAXIMO, erros);
                BigDecimal valorUnidade = LeituraNumero.decimal(preco.getText(), InsumoForm.PRECO, erros);
                CampoFormulario.mostrarErros(campos, erros);
                if (!erros.isEmpty()) {
                    return;
                }
                InsumoForm form = new InsumoForm(novo ? null : existente.id(), nome.getText(), categoria.getValue(),
                        fornecedor.getText(), unidade.getValue(), min, max, valorUnidade);
                Task<UUID> tarefa = Tarefas.de(() -> service.salvar(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(novo ? "Insumo cadastrado." : "Alterações salvas.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar o insumo. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
        }

        // ------------------------------------------------------------------ Apoio

        /** Avisa e devolve {@code true} se ainda não dá para comprar nem usar nada. */
        private boolean semInsumos() {
            if (painel != null && painel.insumos().isEmpty()) {
                Toast.erro("Cadastre um insumo primeiro.");
            }
            return painel == null || painel.insumos().isEmpty();
        }

        private Select<InsumoResumo> selectInsumo(UUID inicial) {
            Select<InsumoResumo> select = new Select<>("Selecione o insumo", InsumoResumo::nome);
            select.setItens(painel.insumos());
            painel.insumos().stream().filter(i -> i.id().equals(inicial)).findFirst().ifPresent(select::setValue);
            return select;
        }

        private static UUID id(Select<InsumoResumo> select) {
            return select.getValue() == null ? null : select.getValue().id();
        }

        private static String terreno(UsoResumo u) {
            return u.terrenoNome() == null ? "Uso geral" : u.terrenoNome();
        }

        private static Region espaco() {
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            return espaco;
        }

        /** Para o total ao vivo: enquanto o número não está completo, não há total. */
        private static BigDecimal lerSemErro(String texto) {
            try {
                return LeituraNumero.decimal(texto);
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }
}
