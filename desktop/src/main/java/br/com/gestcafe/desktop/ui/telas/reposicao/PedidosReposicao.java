package br.com.gestcafe.desktop.ui.telas.reposicao;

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

import br.com.gestcafe.core.reposicao.AlvoReposicao;
import br.com.gestcafe.core.reposicao.ReposicaoService;
import br.com.gestcafe.core.reposicao.SolicitacaoForm;
import br.com.gestcafe.core.reposicao.SolicitacaoResumo;
import br.com.gestcafe.desktop.ui.componentes.BotaoExcluir;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.Erros;
import br.com.gestcafe.desktop.ui.componentes.Fmt;
import br.com.gestcafe.desktop.ui.componentes.LeituraNumero;
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Toast;

/**
 * Pedidos de reposição: o card com os pendentes e o modal de pedir.
 * Usado pelas telas Estoque (cafés) e Insumos, para as duas funcionarem igual.
 */
@Component
public class PedidosReposicao {

    private final ReposicaoService service;

    public PedidosReposicao(ReposicaoService service) {
        this.service = service;
    }

    /** Chamar em segundo plano (vai ao banco). */
    public List<SolicitacaoResumo> pendentes(AlvoReposicao alvo) {
        return service.pendentes(alvo);
    }

    public static boolean temPedido(List<SolicitacaoResumo> pendentes, UUID alvoId) {
        return pendentes.stream().anyMatch(p -> p.alvoId().equals(alvoId));
    }

    /**
     * Botão "Pedir reposição" de um item, ou o aviso "Reposição pedida" se já houver pedido.
     *
     * @param sugestao quantidade que já vem preenchida
     * @param aoMudar  recarregar a tela
     */
    public Node botaoPedir(List<SolicitacaoResumo> pendentes, AlvoReposicao alvo, UUID id, String nome,
            String unidade, BigDecimal sugestao, Runnable aoMudar) {
        if (temPedido(pendentes, id)) {
            Label pedido = new Label("Reposição pedida");
            pedido.getStyleClass().add("text-xs");
            pedido.setMinWidth(Region.USE_PREF_SIZE);
            return pedido;
        }
        Button pedir = Botoes.criar(Botoes.Variante.CONTORNO, Botoes.Tamanho.PEQUENO, "Pedir reposição", null);
        pedir.setMinWidth(Region.USE_PREF_SIZE);
        pedir.setOnAction(e -> abrir(alvo, id, nome, unidade, sugestao, aoMudar));
        return pedir;
    }

    /** Card com os pedidos esperando; cada um pode ser atendido ou cancelado. */
    public Node card(List<SolicitacaoResumo> pendentes, Runnable aoMudar) {
        Label titulo = new Label("Pedidos de Reposição");
        titulo.getStyleClass().add("card-title");
        VBox card = new VBox(12, titulo);
        card.getStyleClass().add("card");
        for (SolicitacaoResumo p : pendentes) {
            Label nome = new Label(p.nome());
            nome.getStyleClass().add("tabela-celula-destaque");
            nome.setWrapText(true);
            Label detalhe = new Label(Fmt.numero(p.quantidade()) + " " + p.unidade() + " · pedido em "
                    + Fmt.data(p.pedidaEm()));
            detalhe.getStyleClass().add("text-xs");
            VBox textos = new VBox(2, nome, detalhe);
            if (p.observacao() != null) {
                Label observacao = new Label(p.observacao());
                observacao.getStyleClass().add("text-xs");
                observacao.setWrapText(true);
                textos.getChildren().add(observacao);
            }
            Button atender = Botoes.criar(Botoes.Variante.CONTORNO, Botoes.Tamanho.PEQUENO, "Já chegou",
                    Feather.CHECK);
            atender.setOnAction(e -> executar(() -> service.atender(p.id()),
                    "Pedido de " + p.nome() + " marcado como atendido.", aoMudar));
            BotaoExcluir cancelar = new BotaoExcluir();
            cancelar.setAoConfirmar(() -> executar(() -> service.cancelar(p.id()), "Pedido excluído.", aoMudar));
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            HBox acoes = new HBox(8, atender, espaco, cancelar);
            acoes.setAlignment(Pos.CENTER_LEFT);
            VBox pedido = new VBox(10, textos, acoes);
            pedido.getStyleClass().add("atividade");
            card.getChildren().add(pedido);
        }
        return card;
    }

    private void abrir(AlvoReposicao alvo, UUID id, String nome, String unidade, BigDecimal sugestao,
            Runnable aoMudar) {
        TextField quantidade = new TextField(sugestao.signum() > 0 ? LeituraNumero.paraCampo(sugestao) : "");
        TextField observacao = new TextField();
        observacao.setPromptText("Ex.: pedir na cooperativa");
        Map<String, CampoFormulario> campos = new LinkedHashMap<>();
        campos.put(SolicitacaoForm.QUANTIDADE, new CampoFormulario("Quantidade (" + unidade + ")", quantidade));
        campos.put(SolicitacaoForm.OBSERVACAO, new CampoFormulario("Observação (opcional)", observacao));
        campos.get(SolicitacaoForm.QUANTIDADE).setAjuda("Sugestão: o que falta para encher o estoque.");

        Button cancelar = Botoes.secundario("Cancelar");
        Button salvar = Botoes.primario("Pedir reposição");
        Modal modal = Modal.abrir("Pedir reposição: " + nome,
                "O pedido fica na lista até você marcar que chegou. Ele não muda o saldo.",
                new VBox(16, campos.values().toArray(Node[]::new)), cancelar, salvar);
        cancelar.setOnAction(e -> modal.fechar());
        salvar.setOnAction(e -> {
            Map<String, String> erros = new LinkedHashMap<>();
            BigDecimal valor = LeituraNumero.decimal(quantidade.getText(), SolicitacaoForm.QUANTIDADE, erros);
            CampoFormulario.mostrarErros(campos, erros);
            if (!erros.isEmpty()) {
                return;
            }
            SolicitacaoForm form = new SolicitacaoForm(alvo, id, valor, observacao.getText());
            Task<SolicitacaoResumo> tarefa = Tarefas.de(() -> service.solicitar(form));
            tarefa.setOnSucceeded(ev -> {
                modal.fechar();
                Toast.sucesso("Reposição de " + nome + " pedida.");
                aoMudar.run();
            });
            tarefa.setOnFailed(ev -> Erros.tratar(tarefa.getException(), campos,
                    "Não foi possível registrar o pedido. Tente novamente."));
            Botoes.executar(salvar, "Salvando…", tarefa);
        });
    }

    private static void executar(Runnable acao, String mensagem, Runnable aoMudar) {
        Task<Void> tarefa = Tarefas.de(() -> {
            acao.run();
            return null;
        });
        tarefa.setOnSucceeded(e -> {
            Toast.sucesso(mensagem);
            aoMudar.run();
        });
        tarefa.setOnFailed(e -> Erros.tratar(tarefa.getException(), "Não foi possível atualizar o pedido."));
        Tarefas.executar(tarefa);
    }
}
