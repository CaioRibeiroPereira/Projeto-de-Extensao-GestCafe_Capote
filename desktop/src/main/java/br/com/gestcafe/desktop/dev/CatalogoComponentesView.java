package br.com.gestcafe.desktop.dev;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;

import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import br.com.gestcafe.desktop.banco.StatusBanco;
import br.com.gestcafe.desktop.banco.StatusBancoService;
import br.com.gestcafe.desktop.ui.componentes.Avatar;
import br.com.gestcafe.desktop.ui.componentes.Badge;
import br.com.gestcafe.desktop.ui.componentes.BarraProgresso;
import br.com.gestcafe.desktop.ui.componentes.Botoes;
import br.com.gestcafe.desktop.ui.componentes.Botoes.Tamanho;
import br.com.gestcafe.desktop.ui.componentes.Botoes.Variante;
import br.com.gestcafe.desktop.ui.componentes.AreaTexto;
import br.com.gestcafe.desktop.ui.componentes.CabecalhoPagina;
import br.com.gestcafe.desktop.ui.componentes.CampoComIcone;
import br.com.gestcafe.desktop.ui.componentes.CampoFormulario;
import br.com.gestcafe.desktop.ui.componentes.Data;
import br.com.gestcafe.desktop.ui.componentes.EstadoVazio;
import br.com.gestcafe.desktop.ui.componentes.Fmt;
import br.com.gestcafe.desktop.ui.componentes.GradeResponsiva;
import br.com.gestcafe.desktop.ui.componentes.KpiCard;
import br.com.gestcafe.desktop.ui.componentes.Modal;
import br.com.gestcafe.desktop.ui.componentes.Toast;
import br.com.gestcafe.desktop.ui.componentes.Responsivo;
import br.com.gestcafe.desktop.ui.componentes.Select;
import br.com.gestcafe.desktop.ui.componentes.Status;
import br.com.gestcafe.desktop.ui.componentes.Tarefas;
import br.com.gestcafe.desktop.ui.componentes.Camadas;
import br.com.gestcafe.desktop.ui.shell.FabricaTela;
import br.com.gestcafe.desktop.ui.shell.GuestLayout;
import br.com.gestcafe.desktop.ui.shell.Rota;

/**
 * Catálogo de Componentes: vitrine do tema, SOMENTE no perfil "dev".
 *
 * <p>Serve para validar o visual (seção 5 do guia) antes de construir as telas.
 * Os valores de exemplo daqui são de demonstração e nunca aparecem para a usuária.</p>
 */
@Component
@Profile("dev")
public class CatalogoComponentesView implements FabricaTela {

    /** Id do nó de conteúdo (usado pela captura de tela). */
    public static final String ID_CONTEUDO = "catalogo-conteudo";

    private static final Logger log = LoggerFactory.getLogger(CatalogoComponentesView.class);
    private static final List<String> TONS = List.of("50", "100", "200", "500", "600", "700", "800");

    private final StatusBancoService statusBancoService;
    private boolean demoExecutada;

    public CatalogoComponentesView(StatusBancoService statusBancoService) {
        this.statusBancoService = statusBancoService;
    }

    @Override
    public Rota rota() {
        return Rota.CATALOGO;
    }

    @Override
    public Node criar() {
        VBox conteudo = new VBox(24,
                cabecalho(),
                secao("Layout de login (GuestLayout)", layoutLogin()),
                secao("Tipografia", tipografia()),
                secao("Cores", cores()),
                secao("Botões", botoes()),
                secao("Modal e Toast", modalEToast()),
                secao("Indicadores (KpiCard + GradeResponsiva)", kpis()),
                secao("Formulário (CampoFormulario, CampoComIcone, Select, Data, AreaTexto)", campos()),
                secao("Selos (Badge + Status)", badges()),
                secao("Barras de progresso (BarraProgresso)", barras()),
                secao("Formatação pt-BR (Fmt)", formatacao()),
                secao("Avatar", avatares()),
                secao("Cabeçalho de página (CabecalhoPagina)", cabecalhoExemplo()),
                secao("Estado vazio (EstadoVazio)", estadoVazio()),
                secao("Cards e caixas", cardsECaixas()),
                secao("Ícones (Feather)", icones()));
        conteudo.setId(ID_CONTEUDO);

        // Ferramentas de dev para prints (uma vez por execução):
        //   -Dgestcafe.catalogo.demo=modal  abre o modal e um aviso
        //   -Dgestcafe.catalogo.demo=login  mostra o layout de login
        String demo = System.getProperty("gestcafe.catalogo.demo");
        if (demo != null && !demoExecutada) {
            demoExecutada = true;
            PauseTransition espera = new PauseTransition(javafx.util.Duration.millis(600));
            espera.setOnFinished(e -> {
                if ("modal".equals(demo)) {
                    abrirModalExemplo();
                    Toast.sucesso("Terreno \"Talhão da Serra\" salvo com sucesso.");
                } else if ("login".equals(demo)) {
                    mostrarLayoutLogin();
                }
            });
            espera.play();
        }
        return conteudo;
    }

    // ------------------------------------------------------------------ Seções

    private Node layoutLogin() {
        Button ver = Botoes.primario("Ver layout de login", Feather.LOG_IN);
        ver.setOnAction(e -> mostrarLayoutLogin());
        return new VBox(12, ver, rotulo("Prévia só do visual (fundo vinho, círculos e card). "
                + "O login de verdade, com usuário e senha conferidos no banco, vem na próxima etapa.", "text-xs"));
    }

    /** Troca a tela inteira pelo GuestLayout com um formulário de exemplo; "Voltar" restaura. */
    private void mostrarLayoutLogin() {
        Camadas camadas = Camadas.atual();
        Node anterior = camadas.getConteudo();

        Label boasVindas = rotulo("Bem-vindo de volta", "section-title");
        Label apoio = rotulo("Entre com seu e-mail e senha para acessar o sistema.", "page-subtitle");
        apoio.setWrapText(true);
        CampoFormulario email = new CampoFormulario("E-mail", CampoComIcone.texto(Feather.MAIL, "seu@email.com"));
        CampoFormulario senha = new CampoFormulario("Senha", CampoComIcone.senha(Feather.LOCK, "Sua senha"));
        CheckBox lembrar = new CheckBox("Lembrar acesso");
        Button entrar = Botoes.criar(Botoes.Variante.PRIMARIO, Botoes.Tamanho.GRANDE, "Entrar no Sistema (prévia)", null);
        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.setDisable(true);
        Button voltar = Botoes.link("← Voltar ao catálogo");
        voltar.setOnAction(ev -> camadas.setConteudo(anterior));

        VBox formulario = new VBox(16, new VBox(4, boasVindas, apoio), email, senha, lembrar, entrar, voltar);
        formulario.setAlignment(Pos.CENTER_LEFT);
        camadas.setConteudo(new GuestLayout(formulario));
    }

    private Node cabecalho() {
        CabecalhoPagina cabecalho = new CabecalhoPagina("Catálogo de Componentes",
                "Somente no perfil dev. Confira aqui o visual do tema antes de seguir.");
        Label status = rotulo("Verificando conexão com o banco de dados…", "text-xs");
        verificarBanco(status);
        return new VBox(4, cabecalho, status);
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

    private Node botoes() {
        FlowPane variantes = linha(
                Botoes.primario("Adicionar Terreno", Feather.PLUS),
                Botoes.contorno("Exportar", Feather.DOWNLOAD),
                Botoes.destrutivo("Excluir", Feather.TRASH_2),
                Botoes.ambar("Repor", Feather.REFRESH_CW),
                Botoes.secundario("Cancelar"),
                Botoes.fantasma("Detalhes", Feather.EYE),
                Botoes.link("Esqueceu sua senha?"));

        FlowPane tamanhos = linha(
                Botoes.criar(Variante.PRIMARIO, Tamanho.PEQUENO, "Pequeno (32)", Feather.PLUS),
                Botoes.criar(Variante.PRIMARIO, Tamanho.NORMAL, "Normal (36)", Feather.PLUS),
                Botoes.criar(Variante.PRIMARIO, Tamanho.GRANDE, "Grande (44)", Feather.PLUS),
                Botoes.icone(Feather.EDIT_2, Variante.CONTORNO, "Editar"),
                Botoes.icone(Feather.X, Variante.FANTASMA, "Fechar"));

        Button indisponivel = Botoes.contorno("Indisponível (em breve)", null);
        indisponivel.setDisable(true);

        // Demonstração do estado ocupado: tarefa falsa de 2 s (só existe no catálogo).
        Label resultado = rotulo("", "text-xs");
        Button salvar = Botoes.primario("Salvar", Feather.CHECK);
        salvar.setOnAction(e -> {
            Task<String> tarefa = Tarefas.de(() -> {
                Thread.sleep(2000);
                return "Salvo às " + java.time.LocalTime.now().withNano(0);
            });
            tarefa.setOnSucceeded(ev -> resultado.setText(tarefa.getValue()));
            Botoes.executar(salvar, "Salvando…", tarefa);
        });
        HBox ocupado = new HBox(12, salvar, indisponivel, resultado);
        ocupado.setAlignment(Pos.CENTER_LEFT);

        return new VBox(12,
                legenda("Variantes"), variantes,
                legenda("Tamanhos e só ícone"), tamanhos,
                legenda("Ocupado e desabilitado (clique em Salvar)"), ocupado,
                rotulo("Passe o mouse para ver o hover. Use Tab para ver o anel de foco.", "text-xs"));
    }

    private Node campos() {
        CampoFormulario email = new CampoFormulario("E-mail (CampoComIcone)",
                CampoComIcone.texto(Feather.MAIL, "seu@email.com"));
        CampoFormulario senha = new CampoFormulario("Senha (CampoComIcone)",
                CampoComIcone.senha(Feather.LOCK, "Sua senha"));

        TextField campoNome = new TextField();
        campoNome.setPromptText("Ex.: Talhão da Serra");
        CampoFormulario nome = new CampoFormulario("Nome do terreno", campoNome);

        Select<Status> selectStatus = new Select<>("Selecione o status", Status::rotulo);
        selectStatus.setItens(List.of(Status.EM_PRODUCAO, Status.PRE_COLHEITA, Status.MANUTENCAO));
        CampoFormulario status = new CampoFormulario("Status (Select)", selectStatus);

        Data campoData = new Data();
        CampoFormulario data = new CampoFormulario("Próxima colheita (Data)", campoData);
        data.setAjuda("Digite dd/mm/aaaa ou escolha no calendário.");

        TextField campoBloqueado = new TextField("Campo bloqueado");
        campoBloqueado.setDisable(true);
        CampoFormulario bloqueado = new CampoFormulario("Desabilitado", campoBloqueado);
        bloqueado.setAjuda("Somente leitura");

        CampoFormulario observacoes = new CampoFormulario("Observações (AreaTexto)",
                new AreaTexto("Observações (opcional)"));

        CheckBox lembrar = new CheckBox("Lembrar acesso");
        lembrar.setSelected(true);
        CheckBox naoMarcado = new CheckBox("Receber avisos de colheita");

        // Demonstração de validação: campos vazios mostram o erro embaixo.
        Button validar = Botoes.primario("Validar", Feather.CHECK_CIRCLE);
        Button limpar = Botoes.contorno("Limpar erros", Feather.X);
        validar.setOnAction(e -> {
            exigir(email, ((CampoComIcone) email.getControle()).getText(), "Informe o e-mail.");
            exigir(senha, ((CampoComIcone) senha.getControle()).getText(), "Informe a senha.");
            exigir(nome, campoNome.getText(), "Informe o nome do terreno.");
            status.setErro(selectStatus.getValue() == null ? "Escolha um status." : null);
            data.setErro(campoData.getValue() == null ? "Informe a data da próxima colheita." : null);
        });
        limpar.setOnAction(e -> List.of(email, senha, nome, status, data).forEach(CampoFormulario::limparErro));

        GridPane grade = gradeDuasColunas();
        grade.add(email, 0, 0);
        grade.add(senha, 1, 0);
        grade.add(nome, 0, 1);
        grade.add(status, 1, 1);
        grade.add(data, 0, 2);
        grade.add(bloqueado, 1, 2);
        grade.add(observacoes, 0, 3, 2, 1);
        grade.add(new HBox(24, lembrar, naoMarcado), 0, 4, 2, 1);
        grade.add(new HBox(12, validar, limpar), 0, 5, 2, 1);
        return grade;
    }

    private Node modalEToast() {
        Button abrirModal = Botoes.primario("Abrir modal (Novo Terreno)", Feather.PLUS);
        abrirModal.setOnAction(e -> abrirModalExemplo());

        Button abrirLargo = Botoes.contorno("Abrir modal largo (Detalhes)", Feather.EYE);
        abrirLargo.setOnAction(e -> {
            GridPane info = gradeDuasColunas();
            String[][] dados = {{"Área", Fmt.hectares(12.5)}, {"Variedade", "Catuaí Vermelho"},
                    {"Produtividade", Fmt.sacas(32) + "/ha"}, {"Próxima colheita", Fmt.data(LocalDate.now().plusMonths(5))}};
            for (int i = 0; i < dados.length; i++) {
                VBox caixa = new VBox(4, rotulo(dados[i][0], "text-xs"), rotulo(dados[i][1], "text-sm", "fonte-semibold"));
                caixa.getStyleClass().add("caixa");
                info.add(caixa, i % 2, i / 2);
            }
            Button fechar = Botoes.secundario("Fechar");
            Modal modal = Modal.abrirLargo("Talhão da Serra (exemplo)", "Detalhes do terreno.", info, fechar);
            fechar.setOnAction(ev -> modal.fechar());
        });

        Button sucesso = Botoes.contorno("Toast de sucesso", Feather.CHECK_CIRCLE);
        sucesso.setOnAction(e -> Toast.sucesso("Terreno salvo com sucesso."));
        Button erro = Botoes.contorno("Toast de erro", Feather.X_CIRCLE);
        erro.setOnAction(e -> Toast.erro("Não foi possível salvar. Verifique a conexão e tente novamente."));

        return new VBox(12,
                linha(abrirModal, abrirLargo, sucesso, erro),
                rotulo("O modal fecha com ESC, no X ou clicando fora. No \"Salvar\", deixe o nome vazio para ver "
                        + "a validação. O aviso some sozinho em 4 s (ou ao clicar).", "text-xs"));
    }

    /** Fluxo completo de cadastro (demonstração): validar → "Salvando…" → fechar → aviso. */
    private void abrirModalExemplo() {
        TextField campoNome = new TextField();
        campoNome.setPromptText("Ex.: Talhão da Serra");
        CampoFormulario nome = new CampoFormulario("Nome", campoNome);
        Select<Status> selectStatus = new Select<>("Selecione o status", Status::rotulo);
        selectStatus.setItens(List.of(Status.EM_PRODUCAO, Status.PRE_COLHEITA, Status.MANUTENCAO));
        CampoFormulario status = new CampoFormulario("Status", selectStatus);
        CampoFormulario colheita = new CampoFormulario("Próxima colheita", new Data());
        VBox formulario = new VBox(16, nome, status, colheita);

        Button cancelar = Botoes.secundario("Cancelar");
        Button salvar = Botoes.primario("Salvar");
        Modal modal = Modal.abrir("Novo Terreno (exemplo)", "Preencha os dados da área de plantio.",
                formulario, cancelar, salvar);
        cancelar.setOnAction(e -> modal.fechar());
        salvar.setOnAction(e -> {
            exigir(nome, campoNome.getText(), "Informe o nome do terreno.");
            if (nome.temErro()) {
                return;
            }
            Task<Void> tarefa = Tarefas.de(() -> {
                Thread.sleep(1200); // simula a gravação no banco
                return null;
            });
            tarefa.setOnSucceeded(ev -> {
                modal.fechar();
                Toast.sucesso("Terreno \"" + campoNome.getText().trim() + "\" salvo com sucesso.");
            });
            Botoes.executar(salvar, "Salvando…", tarefa);
        });
    }

    private static void exigir(CampoFormulario campo, String valor, String mensagem) {
        campo.setErro(valor == null || valor.isBlank() ? mensagem : null);
    }

    private Node kpis() {
        KpiCard producao = new KpiCard("Produção Total", Feather.PACKAGE, KpiCard.Cor.VINHO);
        producao.setValor(Fmt.sacas(1234));
        producao.setIndicador("+12% vs. ano anterior", KpiCard.Tendencia.POSITIVA);

        KpiCard resultado = new KpiCard("Resultado Financeiro", Feather.DOLLAR_SIGN, KpiCard.Cor.DOURADO);
        resultado.setValor(Fmt.moeda(new BigDecimal("48250.90")));
        resultado.setIndicador("-3% vs. mês anterior", KpiCard.Tendencia.NEGATIVA);

        KpiCard chuva = new KpiCard("Chuva no Mês", Feather.CLOUD_RAIN, KpiCard.Cor.AZUL);
        chuva.setValor("86 mm");
        chuva.setIndicador("Dentro da média", KpiCard.Tendencia.NEUTRA);

        KpiCard semDado = new KpiCard("Qualidade Média (sem dados)", Feather.AWARD, KpiCard.Cor.MARROM);

        GradeResponsiva grade = new GradeResponsiva(Responsivo.KPIS, producao, resultado, chuva, semDado);
        return new VBox(12, grade, rotulo("Valores de demonstração. Sem dado, o card mostra \"—\". "
                + "Diminua a janela: 4 → 2 → 1 coluna.", "text-xs"));
    }

    private Node badges() {
        return new VBox(12,
                legenda("Terrenos"), linhaBadges(Status.EM_PRODUCAO, Status.PRE_COLHEITA, Status.MANUTENCAO),
                legenda("Colheitas"), linhaBadges(Status.EM_ANDAMENTO, Status.FINALIZANDO, Status.CONCLUIDA),
                legenda("Funcionários"), linhaBadges(Status.ATIVO, Status.FERIAS, Status.INATIVO),
                legenda("Estoque"), linhaBadges(Status.NORMAL, Status.BAIXO, Status.CRITICO),
                legenda("Relatórios"), linhaBadges(Status.PDF, Status.ANUAL, Status.MENSAL, Status.SEMANAL,
                        Status.POR_LOTE),
                legenda("Outros"), linha(Badge.categoria("Fertilizante"), new Badge(Status.VOCE)));
    }

    private Node barras() {
        return new VBox(12,
                barra("Colheita (sempre vinho) — 65%", new BarraProgresso(65)),
                barra("Estoque por nível — 75% (normal)", BarraProgresso.porNivel(75)),
                barra("Estoque por nível — 35% (≤ 40%: atenção)", BarraProgresso.porNivel(35)),
                barra("Estoque por nível — 15% (≤ 20%: perigo)", BarraProgresso.porNivel(15)),
                rotulo("A cor por nível vem da regra única NivelEstoque (módulo core).", "text-xs"));
    }

    private Node formatacao() {
        Instant agora = Instant.now();
        GridPane grade = gradeDuasColunas();
        Object[][] exemplos = {
                {"Fmt.moeda(1234.5)", Fmt.moeda(new BigDecimal("1234.5"))},
                {"Fmt.moeda(-89.9)", Fmt.moeda(new BigDecimal("-89.9"))},
                {"Fmt.moedaCompacta(12500)", Fmt.moedaCompacta(12_500)},
                {"Fmt.numero(1234.567)", Fmt.numero(new BigDecimal("1234.567"))},
                {"Fmt.percentual(35.5)", Fmt.percentual(35.5)},
                {"Fmt.sacas(1) / sacas(1234)", Fmt.sacas(1) + " / " + Fmt.sacas(1234)},
                {"Fmt.hectares(12.5)", Fmt.hectares(new BigDecimal("12.5"))},
                {"Fmt.data(hoje)", Fmt.data(LocalDate.now())},
                {"Fmt.dataPorExtenso(hoje)", Fmt.dataPorExtenso(LocalDate.now())},
                {"Fmt.mesAno(este mês)", Fmt.mesAno(YearMonth.now())},
                {"Fmt.mesAbreviado(NOVEMBER)", Fmt.mesAbreviado(Month.NOVEMBER)},
                {"Fmt.haQuanto(5 min atrás)", Fmt.haQuanto(agora.minus(Duration.ofMinutes(5)))},
                {"Fmt.haQuanto(3 dias atrás)", Fmt.haQuanto(agora.minus(Duration.ofDays(3)))},
                {"Fmt.moeda(null)", Fmt.moeda(null)},
        };
        for (int i = 0; i < exemplos.length; i++) {
            Label chamada = rotulo((String) exemplos[i][0], "catalogo-legenda");
            Label valor = rotulo((String) exemplos[i][1], "text-sm", "fonte-semibold");
            HBox item = new HBox(16, chamada, valor);
            item.setAlignment(Pos.CENTER_LEFT);
            chamada.setMinWidth(220);
            grade.add(item, i % 2, i / 2);
        }
        return grade;
    }

    private Node avatares() {
        FlowPane linha = linha(
                new Avatar("Maria das Graças Souza"),
                new Avatar("João Pedro"),
                new Avatar("Ana"),
                new Avatar("Maria das Graças Souza", true),
                new Avatar("João Pedro", true));
        return new VBox(8, linha, rotulo("Normal (40px) e pequeno (32px). Iniciais: primeiro e último nome.",
                "text-xs"));
    }

    private Node cabecalhoExemplo() {
        Button acao = Botoes.primario("Adicionar Terreno", Feather.PLUS);
        Label clique = rotulo("", "text-xs");
        acao.setOnAction(e -> clique.setText("Clicou em \"Adicionar Terreno\" (exemplo)"));
        VBox caixa = new VBox(8,
                new CabecalhoPagina("Terrenos", "Gerencie as áreas de plantio da fazenda", acao),
                clique);
        caixa.getStyleClass().add("caixa");
        return caixa;
    }

    private Node estadoVazio() {
        Label clique = rotulo("", "text-xs");
        EstadoVazio vazio = new EstadoVazio(Feather.MAP, "Nenhum terreno cadastrado ainda.",
                "Adicionar o primeiro", () -> clique.setText("Clicou em \"Adicionar o primeiro\" (exemplo)"));
        VBox caixa = new VBox(vazio, clique);
        caixa.setAlignment(Pos.CENTER);
        caixa.getStyleClass().add("caixa");
        return caixa;
    }

    private Node cardsECaixas() {
        VBox card = new VBox(8,
                rotulo("Card", "card-title"),
                rotulo("Raio 12, borda gray-200, sombra leve, padding 20.", "text-sm"));
        card.getStyleClass().add("card");

        VBox caixa = new VBox(4, rotulo("Área", "text-xs"), rotulo("12,5 ha", "text-sm", "fonte-semibold"));
        caixa.getStyleClass().add("caixa");

        VBox destaque = new VBox(4, rotulo("Etapa", "text-xs"), rotulo("Secagem", "text-sm", "fonte-semibold"));
        destaque.getStyleClass().add("caixa-destaque");

        for (Region r : List.of(card, caixa, destaque)) {
            HBox.setHgrow(r, Priority.ALWAYS);
            r.setMaxWidth(Double.MAX_VALUE);
        }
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
            VBox item = new VBox(6, fi, rotulo(icone.name().toLowerCase().replace('_', '-'), "catalogo-legenda"));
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
        HBox cores = new HBox(12, vinho, verde, rotulo("Cores por classe: .icone-vinho e .icone-verde", "text-xs"));
        cores.setAlignment(Pos.CENTER_LEFT);
        return new VBox(16, linha, cores);
    }

    // ------------------------------------------------------------------ Auxiliares

    private VBox secao(String titulo, Node corpo) {
        VBox card = new VBox(16, rotulo(titulo, "section-title"), corpo);
        card.getStyleClass().add("card");
        return card;
    }

    private Node amostraTexto(String texto, String classe, String descricao) {
        Label legenda = rotulo(descricao, "catalogo-legenda");
        legenda.setMinWidth(300);
        HBox linha = new HBox(24, legenda, rotulo(texto, classe));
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

    private Node barra(String texto, BarraProgresso barra) {
        return new VBox(6, rotulo(texto, "text-xs"), barra);
    }

    private FlowPane linhaBadges(Status... status) {
        FlowPane linha = linha();
        for (Status s : status) {
            linha.getChildren().add(new Badge(s));
        }
        return linha;
    }

    private GridPane gradeDuasColunas() {
        GridPane grade = new GridPane();
        grade.setHgap(24);
        grade.setVgap(16);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints coluna = new ColumnConstraints();
            coluna.setPercentWidth(50);
            grade.getColumnConstraints().add(coluna);
        }
        return grade;
    }

    private FlowPane linha(Node... nos) {
        FlowPane linha = new FlowPane(12, 12, nos);
        linha.setAlignment(Pos.CENTER_LEFT);
        return linha;
    }

    private Label legenda(String texto) {
        return rotulo(texto.toUpperCase(Fmt.PT_BR), "tabela-cabecalho");
    }

    private Label rotulo(String texto, String... classes) {
        Label label = new Label(texto);
        label.getStyleClass().addAll(classes);
        return label;
    }

    private void verificarBanco(Label status) {
        Task<StatusBanco> consulta = Tarefas.de(statusBancoService::consultar);
        consulta.setOnSucceeded(e -> {
            status.setText(consulta.getValue().descricao());
            status.getStyleClass().add("catalogo-status-ok");
        });
        consulta.setOnFailed(e -> {
            log.error("Falha ao consultar o banco", consulta.getException());
            status.setText("Não foi possível falar com o banco de dados.");
            status.getStyleClass().add("catalogo-status-erro");
        });
        Tarefas.executar(consulta);
    }
}
