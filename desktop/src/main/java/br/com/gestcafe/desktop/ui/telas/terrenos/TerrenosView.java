package br.com.gestcafe.desktop.ui.telas.terrenos;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javafx.concurrent.Task;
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
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.producao.ProducaoAcumulada;
import br.com.gestcafe.core.producao.ProducaoService;
import br.com.gestcafe.core.terreno.FaixaProdutividade;
import br.com.gestcafe.core.terreno.IndicadoresTerrenos;
import br.com.gestcafe.core.terreno.StatusTerreno;
import br.com.gestcafe.core.terreno.TerrenoForm;
import br.com.gestcafe.core.terreno.TerrenoResumo;
import br.com.gestcafe.core.terreno.TerrenoService;
import br.com.gestcafe.core.terreno.TerrenoService.PainelTerrenos;
import br.com.gestcafe.core.terreno.VariedadeResumo;
import br.com.gestcafe.core.terreno.VariedadeService;
import br.com.gestcafe.desktop.ui.componentes.Badge;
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
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Responsivo;
import br.com.gestcafe.desktop.ui.componentes.Select;
import br.com.gestcafe.desktop.ui.componentes.Status;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Tela Terrenos: KPIs calculados, cards dos terrenos (2 colunas), modais de criar,
 * editar e detalhes, exclusão em dois cliques e o cadastro simples de variedades.
 *
 * <p>É a tela de referência: as próximas seguem o mesmo caminho
 * View → Service (core) → Repository, com o Form validado e o Toast no final.</p>
 */
@Component
public class TerrenosView implements FabricaTela {

    /** Responsivo dos cards: 1 coluna em janela estreita, 2 a partir de 720px. */
    private static final Responsivo CARDS_TERRENO = Responsivo.DUAS_COLUNAS;

    private final TerrenoService service;
    private final VariedadeService variedades;
    private final ProducaoService producao;

    public TerrenosView(TerrenoService service, VariedadeService variedades, ProducaoService producao) {
        this.service = service;
        this.variedades = variedades;
        this.producao = producao;
    }

    /** Os terrenos e o que já foi colhido em cada um (chave = id do terreno). */
    private record Dados(PainelTerrenos painel, Map<UUID, ProducaoAcumulada> producao) {
    }

    @Override
    public Rota rota() {
        return Rota.TERRENOS;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Uma instância por abertura da tela (guarda os nós dela). */
    private final class Tela {

        private final KpiCard area = new KpiCard("Área Total", Feather.MAP, KpiCard.Cor.VINHO);
        private final KpiCard emProducao = new KpiCard("Em Produção", Feather.ACTIVITY, KpiCard.Cor.DOURADO);
        private final KpiCard qtdVariedades = new KpiCard("Variedades", Feather.LAYERS, KpiCard.Cor.AZUL);
        private final KpiCard proximaColheita = new KpiCard("Próxima Colheita", Feather.CALENDAR, KpiCard.Cor.MARROM);
        private final VBox conteudo = new VBox();
        private final VBox raiz;

        Tela() {
            Button novo = Botoes.primario("Adicionar Terreno", Feather.PLUS);
            novo.setOnAction(e -> abrirFormulario(null));
            Button botaoVariedades = Botoes.contorno("Variedades", Feather.LAYERS);
            botaoVariedades.setOnAction(e -> abrirVariedades());
            CabecalhoPagina cabecalho = new CabecalhoPagina(Rota.TERRENOS.rotulo(), Rota.TERRENOS.subtitulo(),
                    botaoVariedades, novo);

            GradeResponsiva kpis = new GradeResponsiva(Responsivo.KPIS, area, emProducao, qtdVariedades,
                    proximaColheita);
            raiz = new VBox(24, cabecalho, kpis, conteudo);
            carregar();
        }

        private void carregar() {
            Task<Dados> tarefa = Tarefas.de(() -> new Dados(service.painel(), producao.porTerreno()));
            tarefa.setOnSucceeded(e -> mostrar(tarefa.getValue()));
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar os terrenos."));
            Tarefas.executar(tarefa);
        }

        private Map<UUID, ProducaoAcumulada> colhido = Map.of();

        private void mostrar(Dados dados) {
            colhido = dados.producao();
            PainelTerrenos painel = dados.painel();
            mostrarIndicadores(painel.indicadores());
            List<TerrenoResumo> terrenos = painel.terrenos();
            if (terrenos.isEmpty()) {
                VBox card = new VBox(new EstadoVazio(Feather.MAP, "Nenhum terreno cadastrado ainda.",
                        "Adicionar o primeiro terreno", () -> abrirFormulario(null)));
                card.getStyleClass().add("card");
                conteudo.getChildren().setAll(card);
                return;
            }
            GradeResponsiva cards = new GradeResponsiva(CARDS_TERRENO);
            terrenos.forEach(t -> cards.getChildren().add(card(t)));
            conteudo.getChildren().setAll(cards);
        }

        private void mostrarIndicadores(IndicadoresTerrenos kpis) {
            area.setValor(Fmt.hectares(kpis.areaTotalHa()));
            area.setIndicador(kpis.totalTerrenos() == 1 ? "1 terreno" : kpis.totalTerrenos() + " terrenos",
                    KpiCard.Tendencia.NEUTRA);
            emProducao.setValor(String.valueOf(kpis.emProducao()));
            emProducao.setIndicador("de " + kpis.totalTerrenos() + " cadastrados", KpiCard.Tendencia.NEUTRA);
            qtdVariedades.setValor(String.valueOf(kpis.variedades()));
            qtdVariedades.setIndicador("plantadas nos terrenos", KpiCard.Tendencia.NEUTRA);
            kpis.proximaColheita().ifPresentOrElse(p -> {
                proximaColheita.setValor(Fmt.data(p.data()));
                String quando = p.diasFaltando() == 0 ? "hoje" : p.diasFaltando() == 1 ? "amanhã"
                        : "em " + p.diasFaltando() + " dias";
                proximaColheita.setIndicador(p.terreno() + " — " + quando, KpiCard.Tendencia.NEUTRA);
            }, () -> {
                proximaColheita.setValor(null);
                proximaColheita.setIndicador("Nenhuma data marcada", KpiCard.Tendencia.NEUTRA);
            });
        }

        // ------------------------------------------------------------------ Card

        private Node card(TerrenoResumo terreno) {
            Label nome = new Label(terreno.nome());
            nome.getStyleClass().add("terreno-nome");
            nome.setWrapText(true);
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            HBox topo = new HBox(8, nome, espaco, new Badge(Status.de(terreno.status())));
            topo.setAlignment(Pos.CENTER_LEFT);

            InfoGrid info = new InfoGrid();
            info.adicionar("Área", Fmt.hectares(terreno.areaHa()));
            info.adicionar("Variedade", terreno.variedadeNome());
            produtividade(info, terreno);
            info.adicionar("Próxima Colheita", Fmt.data(terreno.proximaColheita()));

            // Data do registro de produção mais recente do terreno (tela Produção).
            Label ultima = new Label("Última colheita: " + Fmt.data(producaoDe(terreno).ultimaData().orElse(null)));
            ultima.getStyleClass().add("text-xs");
            Region espacoRodape = new Region();
            HBox.setHgrow(espacoRodape, Priority.ALWAYS);
            Button detalhes = Botoes.criar(Botoes.Variante.FANTASMA, Botoes.Tamanho.PEQUENO, "Detalhes", Feather.EYE);
            detalhes.setOnAction(e -> abrirDetalhes(terreno));
            Button editar = Botoes.criar(Botoes.Variante.CONTORNO, Botoes.Tamanho.PEQUENO, "Editar", Feather.EDIT_2);
            editar.setOnAction(e -> abrirFormulario(terreno));
            BotaoExcluir excluir = new BotaoExcluir();
            excluir.setAoConfirmar(() -> excluir(terreno));
            HBox rodape = new HBox(8, ultima, espacoRodape, detalhes, editar, excluir);
            rodape.setAlignment(Pos.CENTER_LEFT);
            rodape.getStyleClass().add("terreno-rodape");

            VBox card = new VBox(16, topo, info, rodape);
            card.getStyleClass().add("card");
            return card;
        }

        /** Produtividade colorida conforme a faixa (regra no core). */
        private void produtividade(InfoGrid info, TerrenoResumo terreno) {
            String texto = terreno.produtividade() == null ? null
                    : Fmt.numero(terreno.produtividade()) + " sc/ha";
            Label valor = info.adicionar("Produtividade", texto);
            FaixaProdutividade faixa = terreno.faixaProdutividade();
            if (faixa != null) {
                valor.getStyleClass().add(switch (faixa) {
                    case ALTA -> "produtividade-alta";
                    case MEDIA -> "produtividade-media";
                    case BAIXA -> "produtividade-baixa";
                });
            }
        }

        private void excluir(TerrenoResumo terreno) {
            Task<Void> tarefa = Tarefas.de(() -> {
                service.excluir(terreno.id());
                return null;
            });
            tarefa.setOnSucceeded(e -> {
                Toast.sucesso("Terreno " + terreno.nome() + " excluído.");
                carregar();
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir o terreno."));
            Tarefas.executar(tarefa);
        }

        private ProducaoAcumulada producaoDe(TerrenoResumo terreno) {
            return colhido.getOrDefault(terreno.id(), ProducaoAcumulada.VAZIA);
        }

        // ------------------------------------------------------------------ Detalhes

        private void abrirDetalhes(TerrenoResumo terreno) {
            InfoGrid info = new InfoGrid();
            info.adicionar("Status", terreno.status().rotulo());
            info.adicionar("Área", Fmt.hectares(terreno.areaHa()));
            info.adicionar("Variedade", terreno.variedadeNome());
            produtividade(info, terreno);
            info.adicionar("Próxima Colheita", Fmt.data(terreno.proximaColheita()));
            ProducaoAcumulada colhida = producaoDe(terreno);
            info.adicionar("Última colheita", Fmt.data(colhida.ultimaData().orElse(null)));
            info.adicionar("Total colhido", colhida.sacas().signum() == 0 ? null : Fmt.sacas(colhida.sacas()));
            info.adicionar("Cadastrado em", terreno.criadoEm() == null ? null
                    : Fmt.data(java.time.LocalDate.ofInstant(terreno.criadoEm(), java.time.ZoneId.systemDefault())));

            Button fechar = Botoes.secundario("Fechar");
            Button editar = Botoes.primario("Editar", Feather.EDIT_2);
            Modal modal = Modal.abrirLargo(terreno.nome(), "Detalhes do terreno.", info, fechar, editar);
            fechar.setOnAction(e -> modal.fechar());
            editar.setOnAction(e -> {
                modal.fechar();
                abrirFormulario(terreno);
            });
        }

        // ------------------------------------------------------------------ Formulário

        /** Modal de criar ({@code existente} nulo) ou editar. */
        private void abrirFormulario(TerrenoResumo existente) {
            boolean novo = existente == null;
            TextField campoNome = new TextField(novo ? "" : existente.nome());
            campoNome.setPromptText("Ex.: Talhão da Serra");
            TextField campoArea = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.areaHa()));
            campoArea.setPromptText("Ex.: 12,5");
            Select<StatusTerreno> campoStatus = new Select<>("Selecione o status", StatusTerreno::rotulo);
            campoStatus.setItens(List.of(StatusTerreno.values()));
            campoStatus.setValue(novo ? StatusTerreno.EM_PRODUCAO : existente.status());
            Select<VariedadeResumo> campoVariedade = new Select<>("Selecione a variedade", VariedadeResumo::nome);
            TextField campoProdutividade = new TextField(novo ? "" : LeituraNumero.paraCampo(existente.produtividade()));
            campoProdutividade.setPromptText("Ex.: 32");
            Data campoColheita = new Data(novo ? null : existente.proximaColheita());

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(TerrenoForm.NOME, new CampoFormulario("Nome", campoNome));
            campos.put(TerrenoForm.AREA, new CampoFormulario("Área (ha)", campoArea));
            campos.put(TerrenoForm.STATUS, new CampoFormulario("Status", campoStatus));
            campos.put(TerrenoForm.VARIEDADE, new CampoFormulario("Variedade (opcional)", campoVariedade));
            campos.put(TerrenoForm.PRODUTIVIDADE,
                    new CampoFormulario("Produtividade (sacas/ha, opcional)", campoProdutividade));
            campos.put(TerrenoForm.PROXIMA_COLHEITA,
                    new CampoFormulario("Próxima Colheita (opcional)", campoColheita));
            campos.get(TerrenoForm.VARIEDADE).setAjuda("Não achou? Cadastre no botão Variedades, ao lado de Adicionar Terreno.");
            campos.get(TerrenoForm.PRODUTIVIDADE).setAjuda("Sacas de 60 kg por hectare.");

            GradeResponsiva formulario = new GradeResponsiva(Responsivo.DUAS_COLUNAS);
            formulario.getChildren().addAll(campos.values());

            // Variedades vêm do banco; a atual do terreno já fica selecionada.
            Task<List<VariedadeResumo>> busca = Tarefas.de(variedades::listar);
            busca.setOnSucceeded(e -> {
                campoVariedade.setItens(busca.getValue());
                if (!novo && existente.variedadeId() != null) {
                    busca.getValue().stream().filter(v -> v.id().equals(existente.variedadeId())).findFirst()
                            .ifPresent(campoVariedade::setValue);
                }
            });
            busca.setOnFailed(e -> Erros.tratar(busca.getException(), "Não foi possível carregar as variedades."));
            Tarefas.executar(busca);

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrirLargo(novo ? "Novo Terreno" : "Editar: " + existente.nome(),
                    novo ? "Preencha os dados da área de plantio." : null, formulario, cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                // Números digitados errado são avisados aqui mesmo, antes de ir para o Service.
                Map<String, String> errosDigitacao = new LinkedHashMap<>();
                BigDecimal area = lerNumero(campoArea.getText(), TerrenoForm.AREA, errosDigitacao);
                BigDecimal produtividade = lerNumero(campoProdutividade.getText(), TerrenoForm.PRODUTIVIDADE,
                        errosDigitacao);
                CampoFormulario.mostrarErros(campos, errosDigitacao);
                if (!errosDigitacao.isEmpty()) {
                    return;
                }
                VariedadeResumo variedade = campoVariedade.getValue();
                UUID id = novo ? null : existente.id();
                TerrenoForm form = new TerrenoForm(id, campoNome.getText(), area, campoStatus.getValue(),
                        variedade == null ? null : variedade.id(), produtividade, campoColheita.getValue());
                Task<TerrenoResumo> tarefa = Tarefas.de(() -> service.salvar(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(novo ? "Terreno " + tarefa.getValue().nome() + " cadastrado."
                            : "Alterações salvas.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar o terreno. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
        }

        private static BigDecimal lerNumero(String texto, String campo, Map<String, String> erros) {
            try {
                return LeituraNumero.decimal(texto);
            } catch (NumberFormatException e) {
                erros.put(campo, "Digite só números, como 12,5.");
                return null;
            }
        }

        // ------------------------------------------------------------------ Variedades

        /** Cadastro simples: lista com excluir e um campo para adicionar. */
        private void abrirVariedades() {
            VBox lista = new VBox(8);
            TextField campoNome = new TextField();
            campoNome.setPromptText("Ex.: Catuaí Vermelho");
            CampoFormulario campo = new CampoFormulario("Nova variedade", campoNome);
            HBox.setHgrow(campo, Priority.ALWAYS);
            Button adicionar = Botoes.primario("Adicionar", Feather.PLUS);
            HBox linhaAdicionar = new HBox(8, campo, adicionar);
            linhaAdicionar.setAlignment(Pos.BOTTOM_LEFT);
            Map<String, CampoFormulario> campos = Map.of(VariedadeService.CAMPO_NOME, campo);

            Runnable[] recarregar = new Runnable[1];
            recarregar[0] = () -> {
                Task<List<VariedadeResumo>> busca = Tarefas.de(variedades::listar);
                busca.setOnSucceeded(e -> {
                    List<VariedadeResumo> itens = busca.getValue();
                    if (itens.isEmpty()) {
                        lista.getChildren().setAll(new EstadoVazio(Feather.LAYERS, "Nenhuma variedade cadastrada."));
                        return;
                    }
                    lista.getChildren().setAll(itens.stream().map(v -> linhaVariedade(v, recarregar[0])).toList());
                });
                busca.setOnFailed(e -> Erros.tratar(busca.getException(), "Não foi possível carregar as variedades."));
                Tarefas.executar(busca);
            };
            recarregar[0].run();

            Runnable salvar = () -> {
                String nome = campoNome.getText();
                Task<VariedadeResumo> tarefa = Tarefas.de(() -> variedades.adicionar(nome));
                tarefa.setOnSucceeded(e -> {
                    campoNome.clear();
                    campo.setErro(null);
                    Toast.sucesso("Variedade " + tarefa.getValue().nome() + " cadastrada.");
                    recarregar[0].run();
                    campoNome.requestFocus();
                });
                tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível cadastrar a variedade."));
                Botoes.executar(adicionar, "Salvando…", tarefa);
            };
            adicionar.setOnAction(e -> salvar.run());
            campoNome.setOnAction(e -> salvar.run());

            Button fechar = Botoes.secundario("Fechar");
            Modal modal = Modal.abrir("Variedades", "Variedades de café plantadas na fazenda.",
                    new VBox(20, linhaAdicionar, lista), fechar);
            fechar.setOnAction(e -> modal.fechar());
            // Ao fechar, a tela recarrega: o KPI e os cards podem ter mudado.
            modal.setAoFechar(this::carregar);
        }

        private Node linhaVariedade(VariedadeResumo variedade, Runnable recarregar) {
            Label nome = new Label(variedade.nome());
            nome.getStyleClass().addAll("text-sm", "fonte-semibold");
            long uso = variedade.terrenos();
            Label emUso = new Label(uso == 0 ? "Não usada em terrenos"
                    : uso == 1 ? "Usada em 1 terreno" : "Usada em " + uso + " terrenos");
            emUso.getStyleClass().add("text-xs");
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            BotaoExcluir excluir = new BotaoExcluir();
            excluir.setAoConfirmar(() -> {
                Task<Void> tarefa = Tarefas.de(() -> {
                    variedades.excluir(variedade.id());
                    return null;
                });
                tarefa.setOnSucceeded(e -> {
                    Toast.sucesso("Variedade " + variedade.nome() + " excluída.");
                    recarregar.run();
                });
                tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir a variedade."));
                Tarefas.executar(tarefa);
            });
            HBox linha = new HBox(12, new VBox(2, nome, emUso), espaco, excluir);
            linha.setAlignment(Pos.CENTER_LEFT);
            linha.getStyleClass().add("lista-item");
            return linha;
        }
    }
}
