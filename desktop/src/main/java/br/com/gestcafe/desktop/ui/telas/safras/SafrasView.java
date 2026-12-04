package br.com.gestcafe.desktop.ui.telas.safras;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javafx.concurrent.Task;
import javafx.geometry.HPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.springframework.stereotype.Component;

import br.com.gestcafe.core.producao.ProducaoAcumulada;
import br.com.gestcafe.core.producao.ProducaoService;
import br.com.gestcafe.core.safra.IndicadoresSafras;
import br.com.gestcafe.core.safra.SafraForm;
import br.com.gestcafe.core.safra.SafraResumo;
import br.com.gestcafe.core.safra.SafraService;
import br.com.gestcafe.core.safra.SafraService.PainelSafras;
import br.com.gestcafe.core.terreno.VariedadeResumo;
import br.com.gestcafe.core.terreno.VariedadeService;
import br.com.gestcafe.desktop.ui.componentes.AreaTexto;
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
import br.com.gestcafe.desktop.ui.componentes.Tabela;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Tela Safras: KPIs calculados, histórico em tabela e modais de criar, editar e detalhes.
 * Segue o mesmo padrão da tela Terrenos. Qualidade SCA e % colhido vêm dos registros
 * de produção (tela Produção). Os gráficos chegam numa etapa própria.
 */
@Component
public class SafrasView implements FabricaTela {

    private final SafraService service;
    private final VariedadeService variedades;
    private final ProducaoService producao;

    public SafrasView(SafraService service, VariedadeService variedades, ProducaoService producao) {
        this.service = service;
        this.variedades = variedades;
        this.producao = producao;
    }

    /** As safras e o que já foi colhido em cada uma (chave = id da safra). */
    private record Dados(PainelSafras painel, Map<UUID, ProducaoAcumulada> producao) {

        ProducaoAcumulada de(SafraResumo safra) {
            return producao.getOrDefault(safra.id(), ProducaoAcumulada.VAZIA);
        }
    }

    @Override
    public Rota rota() {
        return Rota.SAFRAS;
    }

    @Override
    public Node criar() {
        return new Tela().raiz;
    }

    /** Uma instância por abertura da tela (guarda os nós dela). */
    private final class Tela {

        private final KpiCard atual = new KpiCard("Safra Atual", Feather.CALENDAR, KpiCard.Cor.VINHO);
        private final KpiCard meta = new KpiCard("Meta vs. Safra Anterior", Feather.TRENDING_UP, KpiCard.Cor.DOURADO);
        private final KpiCard qualidade = new KpiCard("Qualidade SCA", Feather.AWARD, KpiCard.Cor.AZUL);
        private final KpiCard colhido = new KpiCard("Colheita Atual", Feather.PERCENT, KpiCard.Cor.MARROM);
        private final VBox conteudo = new VBox();
        private final VBox raiz;

        Tela() {
            Button nova = Botoes.primario("Nova Safra", Feather.PLUS);
            nova.setOnAction(e -> abrirFormulario(null));
            CabecalhoPagina cabecalho = new CabecalhoPagina(Rota.SAFRAS.rotulo(), Rota.SAFRAS.subtitulo(), nova);

            GradeResponsiva kpis = new GradeResponsiva(Responsivo.KPIS, atual, meta, qualidade, colhido);
            raiz = new VBox(24, cabecalho, kpis, conteudo);
            carregar();
        }

        private void carregar() {
            Task<Dados> tarefa = Tarefas.de(() -> new Dados(service.painel(), producao.porSafra()));
            tarefa.setOnSucceeded(e -> mostrar(tarefa.getValue()));
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível carregar as safras."));
            Tarefas.executar(tarefa);
        }

        private Dados dados;

        private void mostrar(Dados novos) {
            dados = novos;
            PainelSafras painel = novos.painel();
            mostrarIndicadores(painel.indicadores());

            Label titulo = new Label("Histórico de Safras");
            titulo.getStyleClass().add("card-title");
            VBox card = new VBox(16, titulo);
            card.getStyleClass().add("card");
            if (painel.safras().isEmpty()) {
                card.getChildren().add(new EstadoVazio(Feather.CALENDAR, "Nenhuma safra cadastrada ainda.",
                        "Cadastrar a primeira safra", () -> abrirFormulario(null)));
            } else {
                card.getChildren().add(tabela(painel.safras()));
            }
            conteudo.getChildren().setAll(card);
        }

        private void mostrarIndicadores(IndicadoresSafras kpis) {
            kpis.atual().ifPresentOrElse(s -> {
                atual.setValor("Safra " + s.ano());
                atual.setIndicador("Meta: " + Fmt.sacas(s.metaSacas()) + " · " + s.status().rotulo(),
                        KpiCard.Tendencia.NEUTRA);
            }, () -> {
                atual.setValor(null);
                atual.setIndicador("Nenhuma safra começou ainda", KpiCard.Tendencia.NEUTRA);
            });
            mostrarProducao(kpis);
            kpis.variacaoMetaPct().ifPresentOrElse(v -> {
                int sinal = v.signum();
                meta.setValor((sinal > 0 ? "+" : "") + Fmt.percentual(v));
                KpiCard.Tendencia tendencia = sinal > 0 ? KpiCard.Tendencia.POSITIVA
                        : sinal < 0 ? KpiCard.Tendencia.NEGATIVA : KpiCard.Tendencia.NEUTRA;
                meta.setIndicador("Meta " + kpis.atual().orElseThrow().ano() + " vs. "
                        + kpis.anterior().orElseThrow().ano(), tendencia);
            }, () -> {
                meta.setValor(null);
                meta.setIndicador("Sem safra do ano anterior para comparar", KpiCard.Tendencia.NEUTRA);
            });
        }

        /** Qualidade SCA e % colhido da safra atual, a partir dos registros de produção. */
        private void mostrarProducao(IndicadoresSafras kpis) {
            if (kpis.atual().isEmpty()) {
                qualidade.setValor(null);
                qualidade.setIndicador("Sem safra atual", KpiCard.Tendencia.NEUTRA);
                colhido.setValor(null);
                colhido.setIndicador("Sem safra atual", KpiCard.Tendencia.NEUTRA);
                return;
            }
            SafraResumo safra = kpis.atual().get();
            ProducaoAcumulada colhida = dados.de(safra);
            colhida.qualidadeMedia().ifPresentOrElse(q -> {
                qualidade.setValor(Fmt.numero(q, 1) + " pts");
                qualidade.setIndicador("Média da safra " + safra.ano() + ", ponderada pelas sacas",
                        KpiCard.Tendencia.NEUTRA);
            }, () -> {
                qualidade.setValor(null);
                qualidade.setIndicador("Nenhuma nota SCA na safra " + safra.ano(), KpiCard.Tendencia.NEUTRA);
            });
            if (colhida.sacas().signum() == 0) {
                colhido.setValor(Fmt.percentual(0));
                colhido.setIndicador("Nada colhido na safra " + safra.ano() + " ainda", KpiCard.Tendencia.NEUTRA);
            } else {
                colhido.setValor(Fmt.percentual(colhida.percentualDe(safra.metaSacas())));
                colhido.setIndicador(Fmt.sacas(colhida.sacas()) + " de " + Fmt.sacas(safra.metaSacas()),
                        KpiCard.Tendencia.NEUTRA);
            }
        }

        // ------------------------------------------------------------------ Tabela

        private Node tabela(List<SafraResumo> safras) {
            Tabela tabela = new Tabela(List.of(
                    new Tabela.Coluna("Safra", 9),
                    new Tabela.Coluna("Status", 14),
                    new Tabela.Coluna("Variedade", 15),
                    new Tabela.Coluna("Área", 9, HPos.RIGHT),
                    new Tabela.Coluna("Meta", 12, HPos.RIGHT),
                    new Tabela.Coluna("Início", 11),
                    new Tabela.Coluna("Término previsto", 12),
                    new Tabela.Coluna("", 18, HPos.RIGHT)));
            for (SafraResumo safra : safras) {
                Button detalhes = Botoes.icone(Feather.EYE, Botoes.Variante.FANTASMA, "Detalhes");
                detalhes.getStyleClass().add("btn-sm");
                detalhes.setOnAction(e -> abrirDetalhes(safra));
                Button editar = Botoes.icone(Feather.EDIT_2, Botoes.Variante.FANTASMA, "Editar");
                editar.getStyleClass().add("btn-sm");
                editar.setOnAction(e -> abrirFormulario(safra));
                BotaoExcluir excluir = new BotaoExcluir();
                excluir.setAoConfirmar(() -> excluir(safra));

                tabela.adicionarLinha(
                        Tabela.destaque(String.valueOf(safra.ano())),
                        new Badge(Status.de(safra.status())),
                        Tabela.texto(safra.variedadeNome()),
                        Tabela.texto(Fmt.hectares(safra.areaHa())),
                        Tabela.texto(Fmt.sacas(safra.metaSacas())),
                        Tabela.texto(Fmt.data(safra.inicio())),
                        Tabela.texto(Fmt.data(safra.previsaoTermino())),
                        Tabela.grupo(detalhes, editar, excluir));
            }
            return tabela;
        }

        private void excluir(SafraResumo safra) {
            Task<Void> tarefa = Tarefas.de(() -> {
                service.excluir(safra.id());
                return null;
            });
            tarefa.setOnSucceeded(e -> {
                Toast.sucesso("Safra " + safra.ano() + " excluída.");
                carregar();
            });
            tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível excluir a safra."));
            Tarefas.executar(tarefa);
        }

        // ------------------------------------------------------------------ Detalhes

        private void abrirDetalhes(SafraResumo safra) {
            InfoGrid info = new InfoGrid();
            info.adicionar("Status", safra.status().rotulo());
            info.adicionar("Meta", Fmt.sacas(safra.metaSacas()));
            ProducaoAcumulada colhida = dados.de(safra);
            info.adicionar("Colhido", Fmt.sacas(colhida.sacas()) + " ("
                    + Fmt.percentual(colhida.percentualDe(safra.metaSacas())) + " da meta)");
            info.adicionar("Qualidade SCA", colhida.qualidadeMedia().map(q -> Fmt.numero(q, 1) + " pts")
                    .orElse(null));
            info.adicionar("Variedade", safra.variedadeNome());
            info.adicionar("Área", Fmt.hectares(safra.areaHa()));
            info.adicionar("Início", Fmt.data(safra.inicio()));
            info.adicionar("Término previsto", Fmt.data(safra.previsaoTermino()));
            info.adicionar("Cadastrada em", safra.criadoEm() == null ? null
                    : Fmt.data(LocalDate.ofInstant(safra.criadoEm(), ZoneId.systemDefault())));

            VBox corpo = new VBox(16, info);
            if (safra.observacoes() != null) {
                Label rotulo = new Label("Observações");
                rotulo.getStyleClass().add("info-rotulo");
                Label texto = new Label(safra.observacoes());
                texto.getStyleClass().add("text-sm");
                texto.setWrapText(true);
                VBox obs = new VBox(4, rotulo, texto);
                obs.getStyleClass().add("info-celula");
                corpo.getChildren().add(obs);
            }

            Button fechar = Botoes.secundario("Fechar");
            Button editar = Botoes.primario("Editar", Feather.EDIT_2);
            Modal modal = Modal.abrirLargo("Safra " + safra.ano(), "Detalhes da safra.", corpo, fechar, editar);
            fechar.setOnAction(e -> modal.fechar());
            editar.setOnAction(e -> {
                modal.fechar();
                abrirFormulario(safra);
            });
        }

        // ------------------------------------------------------------------ Formulário

        /** Modal de criar ({@code existente} nulo) ou editar. */
        private void abrirFormulario(SafraResumo existente) {
            boolean nova = existente == null;
            TextField campoAno = new TextField(nova ? "" : String.valueOf(existente.ano()));
            campoAno.setPromptText("Ex.: " + LocalDate.now().getYear());
            TextField campoMeta = new TextField(nova ? "" : Fmt.numero(existente.metaSacas()));
            campoMeta.setPromptText("Ex.: 1.200");
            Select<VariedadeResumo> campoVariedade = new Select<>("Selecione a variedade", VariedadeResumo::nome);
            TextField campoArea = new TextField(nova ? "" : LeituraNumero.paraCampo(existente.areaHa()));
            campoArea.setPromptText("Ex.: 45,5");
            Data campoInicio = new Data(nova ? null : existente.inicio());
            Data campoTermino = new Data(nova ? null : existente.previsaoTermino());
            AreaTexto campoObs = new AreaTexto("Clima, mudanças no manejo, metas especiais…");
            campoObs.setText(nova || existente.observacoes() == null ? "" : existente.observacoes());

            Map<String, CampoFormulario> campos = new LinkedHashMap<>();
            campos.put(SafraForm.ANO, new CampoFormulario("Ano", campoAno));
            campos.put(SafraForm.META, new CampoFormulario("Meta (sacas)", campoMeta));
            campos.put(SafraForm.VARIEDADE, new CampoFormulario("Variedade (opcional)", campoVariedade));
            campos.put(SafraForm.AREA, new CampoFormulario("Área (ha, opcional)", campoArea));
            campos.put(SafraForm.INICIO, new CampoFormulario("Início", campoInicio));
            campos.put(SafraForm.PREVISAO, new CampoFormulario("Previsão de término (opcional)", campoTermino));
            campos.put(SafraForm.OBSERVACOES, new CampoFormulario("Observações (opcional)", campoObs));
            campos.get(SafraForm.META).setAjuda("Sacas de 60 kg que a fazenda espera colher.");

            // Duas colunas (Ano | Meta, Variedade | Área, Início | Término) e Observações embaixo,
            // para o formulário caber sem rolagem.
            GridPane formulario = new GridPane();
            formulario.setHgap(16);
            formulario.setVgap(16);
            for (int i = 0; i < 2; i++) {
                ColumnConstraints coluna = new ColumnConstraints();
                coluna.setPercentWidth(50);
                formulario.getColumnConstraints().add(coluna);
            }
            List<CampoFormulario> lista = List.copyOf(campos.values());
            for (int i = 0; i < lista.size() - 1; i++) {
                formulario.add(lista.get(i), i % 2, i / 2);
            }
            formulario.add(campos.get(SafraForm.OBSERVACOES), 0, 3, 2, 1);

            Task<List<VariedadeResumo>> busca = Tarefas.de(variedades::listar);
            busca.setOnSucceeded(e -> {
                campoVariedade.setItens(busca.getValue());
                if (!nova && existente.variedadeId() != null) {
                    busca.getValue().stream().filter(v -> v.id().equals(existente.variedadeId())).findFirst()
                            .ifPresent(campoVariedade::setValue);
                }
            });
            busca.setOnFailed(e -> Erros.tratar(busca.getException(), "Não foi possível carregar as variedades."));
            Tarefas.executar(busca);

            Button cancelar = Botoes.secundario("Cancelar");
            Button salvar = Botoes.primario("Salvar");
            Modal modal = Modal.abrirLargo(nova ? "Nova Safra" : "Editar: Safra " + existente.ano(),
                    nova ? "Defina a meta e o período da safra." : null, formulario, cancelar, salvar);
            cancelar.setOnAction(e -> modal.fechar());
            salvar.setOnAction(e -> {
                // Números digitados errado são avisados aqui mesmo, antes de ir para o Service.
                Map<String, String> errosDigitacao = new LinkedHashMap<>();
                Integer ano = lerInteiro(campoAno.getText(), SafraForm.ANO, errosDigitacao);
                Integer metaSacas = lerInteiro(campoMeta.getText(), SafraForm.META, errosDigitacao);
                BigDecimal area = lerDecimal(campoArea.getText(), SafraForm.AREA, errosDigitacao);
                CampoFormulario.mostrarErros(campos, errosDigitacao);
                if (!errosDigitacao.isEmpty()) {
                    return;
                }
                VariedadeResumo variedade = campoVariedade.getValue();
                UUID id = nova ? null : existente.id();
                SafraForm form = new SafraForm(id, ano, metaSacas, variedade == null ? null : variedade.id(),
                        area, campoInicio.getValue(), campoTermino.getValue(), campoObs.getText());
                Task<SafraResumo> tarefa = Tarefas.de(() -> service.salvar(form));
                tarefa.setOnSucceeded(ev -> {
                    modal.fechar();
                    Toast.sucesso(nova ? "Safra " + tarefa.getValue().ano() + " cadastrada." : "Alterações salvas.");
                    carregar();
                });
                tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                        "Não foi possível salvar a safra. Tente novamente."));
                Botoes.executar(salvar, "Salvando…", tarefa);
            });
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
                erros.put(campo, "Digite só números, como 45,5.");
                return null;
            }
        }
    }
}
