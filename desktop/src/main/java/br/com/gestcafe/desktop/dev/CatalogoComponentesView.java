package br.com.gestcafe.desktop.dev;

import java.time.LocalDate;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import br.com.gestcafe.desktop.banco.StatusBanco;
import br.com.gestcafe.desktop.banco.StatusBancoService;

/**
 * Catálogo de Componentes: vitrine do tema, SOMENTE no perfil "dev".
 *
 * <p>Serve para validar o visual (seção 5 do guia) antes de construir as telas.
 * Os textos de exemplo daqui são de demonstração e nunca aparecem para a usuária.</p>
 *
 * <p>Na Parte 2 os elementos são controles JavaFX com as classes CSS do tema.
 * Na Parte 3 eles serão trocados pelos componentes reutilizáveis (Botoes, Badge...).</p>
 */
@Component
@Profile("dev")
@Scope("prototype")
public class CatalogoComponentesView {

    /** Id do nó de conteúdo (usado pela captura de tela). */
    public static final String ID_CONTEUDO = "catalogo-conteudo";

    private static final Logger log = LoggerFactory.getLogger(CatalogoComponentesView.class);

    private final StatusBancoService statusBancoService;

    public CatalogoComponentesView(StatusBancoService statusBancoService) {
        this.statusBancoService = statusBancoService;
    }

    public Parent criar() {
        VBox conteudo = new VBox(24,
                cabecalho(),
                secao("Tipografia", tipografia()),
                secao("Cores", cores()),
                secao("Botões", botoes()),
                secao("Campos", campos()),
                secao("Selos (badges)", badges()),
                secao("Barras de progresso", barras()),
                secao("Cards e caixas", cardsECaixas()),
                secao("Ícones (Feather)", icones()));
        conteudo.setId(ID_CONTEUDO);
        conteudo.getStyleClass().add("area-conteudo-corpo");

        ScrollPane rolagem = new ScrollPane(conteudo);
        rolagem.setFitToWidth(true);
        rolagem.getStyleClass().add("area-conteudo");
        return rolagem;
    }

    // ------------------------------------------------------------------ Seções

    private Node cabecalho() {
        Label titulo = rotulo("Catálogo de Componentes", "page-title");
        Label subtitulo = rotulo(
                "Somente no perfil dev. Confira aqui o visual do tema antes de seguir.", "page-subtitle");
        Label status = rotulo("Verificando conexão com o banco de dados…", "text-xs");
        verificarBanco(status);
        return new VBox(4, titulo, subtitulo, status);
    }

    private Node tipografia() {
        return new VBox(12,
                amostraTexto("Visão geral da fazenda", "page-title", ".page-title — 24px bold gray-900"),
                amostraTexto("Acompanhe a produção e o financeiro", "page-subtitle", ".page-subtitle — 14px gray-500"),
                amostraTexto("Produção por mês", "section-title", ".section-title — 18px semibold gray-800"),
                amostraTexto("Talhão do exemplo", "card-title", ".card-title — 16px semibold gray-800"),
                amostraTexto("Texto comum de apoio para ler com calma.", "text-sm", ".text-sm — 14px gray-700"),
                amostraTexto("Atualizado agora", "text-xs", ".text-xs — 12px gray-500"),
                amostraTexto("1.234 sacas", "kpi-valor", ".kpi-valor — 24px bold"),
                amostraTexto("DATA   DESCRIÇÃO   VALOR", "tabela-cabecalho", ".tabela-cabecalho — 12px gray-500"),
                new HBox(16,
                        rotulo("Regular 400", "text-sm"),
                        rotulo("Medium 500", "text-sm", "fonte-medium"),
                        rotulo("SemiBold 600", "text-sm", "fonte-semibold"),
                        rotulo("Bold 700", "text-sm", "fonte-bold")));
    }

    private Node cores() {
        return new VBox(16,
                grupoCores("Marca", List.of("-gc-vinho", "-gc-vinho-escuro", "-gc-sidebar",
                        "-gc-verde", "-gc-verde-claro")),
                grupoCores("Dados", List.of("-gc-dourado", "-gc-marrom", "-gc-azul", "-gc-despesa")),
                grupoCores("Superfícies", List.of("-gc-bege", "-gc-bege-forte", "-gc-borda", "-gc-branco")),
                grupoCores("Transparências", List.of("-gc-vinho-20", "-gc-vinho-foco", "-gc-despesa-20",
                        "-gc-preto-50", "-gc-sombra-forte")),
                grupoCores("Gráficos", List.of("-gc-grafico-grade", "-gc-grafico-eixo")),
                escala("gray", List.of("50", "100", "200", "300", "400", "500", "600", "700", "800", "900")),
                escala("green", TONS),
                escala("amber", TONS),
                escala("red", TONS),
                escala("blue", TONS),
                escala("orange", TONS),
                escala("purple", TONS),
                escala("cyan", TONS));
    }

    private static final List<String> TONS = List.of("50", "100", "200", "500", "600", "700", "800");

    private Node botoes() {
        FlowPane variantes = linha(
                botao("Adicionar Terreno", Feather.PLUS, "btn-default"),
                botao("Exportar", Feather.DOWNLOAD, "btn-outline"),
                botao("Excluir", Feather.TRASH_2, "btn-destructive"),
                botao("Repor", Feather.REFRESH_CW, "btn-amber"),
                botao("Cancelar", null, "btn-secondary"),
                botao("Detalhes", Feather.EYE, "btn-ghost"),
                botao("Esqueceu sua senha?", null, "btn-link"));

        Button iconeGrande = botao(null, Feather.EDIT_2, "btn-outline", "btn-icon");
        Button iconePequeno = botao(null, Feather.X, "btn-ghost", "btn-icon", "btn-sm");
        FlowPane tamanhos = linha(
                botao("Pequeno (32)", Feather.PLUS, "btn-default", "btn-sm"),
                botao("Normal (36)", Feather.PLUS, "btn-default"),
                botao("Grande (44)", Feather.PLUS, "btn-default", "btn-lg"),
                iconeGrande,
                iconePequeno);

        Button desabilitado = botao("Salvando…", null, "btn-default");
        desabilitado.setDisable(true);
        Button desabilitadoOutline = botao("Indisponível (em breve)", null, "btn-outline");
        desabilitadoOutline.setDisable(true);
        FlowPane estados = linha(desabilitado, desabilitadoOutline);

        return new VBox(12,
                legenda("Variantes"), variantes,
                legenda("Tamanhos"), tamanhos,
                legenda("Desabilitado"), estados,
                rotulo("Passe o mouse para ver o hover. Use Tab para ver o anel de foco.", "text-xs"));
    }

    private Node campos() {
        TextField nome = new TextField();
        nome.setPromptText("Ex.: Talhão da Serra");
        nome.getStyleClass().add("campo");

        PasswordField senha = new PasswordField();
        senha.setPromptText("Sua senha");
        senha.getStyleClass().add("campo");

        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList(
                "Em Produção", "Pré-colheita", "Manutenção"));
        status.setPromptText("Selecione o status");
        status.getStyleClass().add("campo");
        status.setMaxWidth(Double.MAX_VALUE);

        DatePicker data = new DatePicker(LocalDate.now());
        data.getStyleClass().add("campo");
        data.setMaxWidth(Double.MAX_VALUE);

        TextArea observacoes = new TextArea();
        observacoes.setPromptText("Observações (opcional)");
        observacoes.getStyleClass().add("campo");
        observacoes.setWrapText(true);

        TextField comErro = new TextField("abc");
        comErro.getStyleClass().addAll("campo", "erro");

        TextField desabilitado = new TextField("Campo bloqueado");
        desabilitado.getStyleClass().add("campo");
        desabilitado.setDisable(true);

        CheckBox lembrar = new CheckBox("Lembrar acesso");
        lembrar.setSelected(true);
        CheckBox naoMarcado = new CheckBox("Receber avisos de colheita");

        GridPane grade = new GridPane();
        grade.setHgap(24);
        grade.setVgap(16);
        grade.add(campo("Nome", nome, null, null), 0, 0);
        grade.add(campo("Senha", senha, null, null), 1, 0);
        grade.add(campo("Status (Select)", status, null, null), 0, 1);
        grade.add(campo("Próxima colheita (Data)", data, null, null), 1, 1);
        grade.add(campo("Área (ha)", comErro, "Informe um número maior que zero.", null), 0, 2);
        grade.add(campo("Desabilitado", desabilitado, null, "Somente leitura"), 1, 2);
        grade.add(campo("Observações (Textarea)", observacoes, null, null), 0, 3, 2, 1);
        grade.add(new HBox(24, lembrar, naoMarcado), 0, 4, 2, 1);
        for (int i = 0; i < 2; i++) {
            var coluna = new javafx.scene.layout.ColumnConstraints();
            coluna.setPercentWidth(50);
            grade.getColumnConstraints().add(coluna);
        }
        return grade;
    }

    private Node badges() {
        return new VBox(12,
                legenda("Terrenos"),
                linha(badge("Em Produção", "em-producao"), badge("Pré-colheita", "pre-colheita"),
                        badge("Manutenção", "manutencao")),
                legenda("Colheitas"),
                linha(badge("Em Andamento", "em-andamento"), badge("Finalizando", "finalizando"),
                        badge("Concluída", "concluida")),
                legenda("Funcionários"),
                linha(badge("Ativo", "ativo"), badge("Férias", "ferias"), badge("Inativo", "inativo")),
                legenda("Estoque"),
                linha(badge("Normal", "normal"), badge("Baixo", "baixo"), badge("Crítico", "critico")),
                legenda("Relatórios"),
                linha(badge("PDF", "pdf"), badge("Anual", "anual"), badge("Mensal", "mensal"),
                        badge("Semanal", "semanal"), badge("Por Lote", "por-lote")),
                legenda("Outros"),
                linha(badge("Fertilizante", "categoria"), badgeVoce()));
    }

    private Node barras() {
        return new VBox(12,
                barra("Normal — 75%", 0.75, null),
                barra("Atenção (≤ 40%) — 35%", 0.35, "atencao"),
                barra("Perigo (≤ 20%) — 15%", 0.15, "perigo"),
                rotulo("A regra que escolhe a cor pelo percentual chega na Parte 3.", "text-xs"));
    }

    private Node cardsECaixas() {
        VBox card = new VBox(8,
                rotulo("Card", "card-title"),
                rotulo("Raio 12, borda gray-200, sombra leve, padding 20.", "text-sm"));
        card.getStyleClass().add("card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);

        VBox caixa = new VBox(4, rotulo("Área", "text-xs"), rotulo("12,5 ha", "text-sm", "fonte-semibold"));
        caixa.getStyleClass().add("caixa");
        HBox.setHgrow(caixa, Priority.ALWAYS);
        caixa.setMaxWidth(Double.MAX_VALUE);

        VBox destaque = new VBox(4, rotulo("Etapa", "text-xs"), rotulo("Secagem", "text-sm", "fonte-semibold"));
        destaque.getStyleClass().add("caixa-destaque");
        HBox.setHgrow(destaque, Priority.ALWAYS);
        destaque.setMaxWidth(Double.MAX_VALUE);

        HBox linha = new HBox(16, card, caixa, destaque);
        linha.setAlignment(Pos.TOP_LEFT);
        return linha;
    }

    private Node icones() {
        List<Feather> amostra = List.of(Feather.COFFEE, Feather.HOME, Feather.MAP, Feather.CALENDAR,
                Feather.TRENDING_UP, Feather.PACKAGE, Feather.DROPLET, Feather.USERS, Feather.DOLLAR_SIGN,
                Feather.FILE_TEXT, Feather.CLOUD, Feather.SETTINGS, Feather.LOG_OUT, Feather.MAIL,
                Feather.LOCK, Feather.SEARCH, Feather.PLUS, Feather.CHECK, Feather.X, Feather.ALERT_TRIANGLE);
        FlowPane linha = new FlowPane(16, 16);
        for (Feather icone : amostra) {
            FontIcon fi = new FontIcon(icone);
            fi.setIconSize(20);
            fi.getStyleClass().add("icone-cinza");
            Label nome = rotulo(icone.name().toLowerCase().replace('_', '-'), "catalogo-legenda");
            VBox item = new VBox(6, fi, nome);
            item.setAlignment(Pos.CENTER);
            item.setMinWidth(88);
            linha.getChildren().add(item);
        }
        FontIcon vinho = new FontIcon(Feather.COFFEE);
        vinho.setIconSize(24);
        vinho.getStyleClass().add("icone-vinho");
        FontIcon verde = new FontIcon(Feather.COFFEE);
        verde.setIconSize(24);
        verde.getStyleClass().add("icone-verde");
        return new VBox(16, linha, new HBox(12, vinho, verde, rotulo("Cores por classe: .icone-vinho e .icone-verde", "text-xs")));
    }

    // ------------------------------------------------------------------ Auxiliares

    private VBox secao(String titulo, Node corpo) {
        VBox card = new VBox(16, rotulo(titulo, "section-title"), corpo);
        card.getStyleClass().add("card");
        return card;
    }

    private Node amostraTexto(String texto, String classe, String descricao) {
        Label exemplo = rotulo(texto, classe);
        Label legenda = rotulo(descricao, "catalogo-legenda");
        legenda.setMinWidth(300);
        HBox linha = new HBox(24, legenda, exemplo);
        linha.setAlignment(Pos.CENTER_LEFT);
        return linha;
    }

    private Node grupoCores(String nome, List<String> tokens) {
        FlowPane linha = new FlowPane(12, 12);
        tokens.forEach(t -> linha.getChildren().add(amostraCor(t, t)));
        return new VBox(8, legenda(nome), linha);
    }

    private Node escala(String nome, List<String> tons) {
        FlowPane linha = new FlowPane(8, 8);
        tons.forEach(tom -> linha.getChildren().add(amostraCor("-gc-" + nome + "-" + tom, tom)));
        return new VBox(8, legenda(nome + " (-gc-" + nome + "-*)"), linha);
    }

    /** Quadradinho pintado com o token (só o NOME do token: nenhum hex no Java). */
    private Node amostraCor(String token, String legenda) {
        Region amostra = new Region();
        amostra.getStyleClass().add("catalogo-amostra-cor");
        amostra.setStyle("-fx-background-color: -gc-borda, " + token + "; -fx-background-insets: 0, 1;");
        VBox caixa = new VBox(4, amostra, rotulo(legenda, "catalogo-legenda"));
        caixa.setAlignment(Pos.TOP_CENTER);
        return caixa;
    }

    private Button botao(String texto, Ikon icone, String... classes) {
        Button botao = new Button(texto);
        botao.getStyleClass().add("btn");
        botao.getStyleClass().addAll(classes);
        if (icone != null) {
            botao.setGraphic(new FontIcon(icone));
        }
        return botao;
    }

    private Node campo(String rotulo, Region controle, String erro, String ajuda) {
        controle.setMaxWidth(Double.MAX_VALUE);
        VBox caixa = new VBox(6, rotulo(rotulo, "campo-rotulo"), controle);
        if (erro != null) {
            caixa.getChildren().add(rotulo(erro, "campo-mensagem-erro"));
        }
        if (ajuda != null) {
            caixa.getChildren().add(rotulo(ajuda, "campo-ajuda"));
        }
        return caixa;
    }

    private Label badge(String texto, String variante) {
        Label badge = new Label(texto);
        badge.getStyleClass().addAll("badge", "badge-" + variante);
        return badge;
    }

    private Label badgeVoce() {
        Label badge = badge("Você", "voce");
        badge.setGraphic(new FontIcon(Feather.SHIELD));
        return badge;
    }

    private Node barra(String texto, double valor, String classe) {
        ProgressBar barra = new ProgressBar(valor);
        barra.getStyleClass().add("barra-progresso");
        if (classe != null) {
            barra.getStyleClass().add(classe);
        }
        barra.setMaxWidth(Double.MAX_VALUE);
        return new VBox(6, rotulo(texto, "text-xs"), barra);
    }

    private FlowPane linha(Node... nos) {
        FlowPane linha = new FlowPane(12, 12, nos);
        linha.setAlignment(Pos.CENTER_LEFT);
        return linha;
    }

    private Label legenda(String texto) {
        return rotulo(texto.toUpperCase(), "tabela-cabecalho");
    }

    private Label rotulo(String texto, String... classes) {
        Label label = new Label(texto);
        label.getStyleClass().addAll(classes);
        return label;
    }

    private void verificarBanco(Label status) {
        Task<StatusBanco> consulta = new Task<>() {
            @Override
            protected StatusBanco call() {
                return statusBancoService.consultar();
            }
        };
        consulta.setOnSucceeded(e -> {
            status.setText(consulta.getValue().descricao());
            status.getStyleClass().add("catalogo-status-ok");
        });
        consulta.setOnFailed(e -> {
            log.error("Falha ao consultar o banco", consulta.getException());
            status.setText("Não foi possível falar com o banco de dados.");
            status.getStyleClass().add("catalogo-status-erro");
        });
        Thread thread = new Thread(consulta, "catalogo-status-banco");
        thread.setDaemon(true);
        thread.start();
    }
}
