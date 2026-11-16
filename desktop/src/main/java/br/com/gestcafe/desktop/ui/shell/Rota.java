package br.com.gestcafe.desktop.ui.shell;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

/**
 * Todas as telas do sistema (como as rotas de um React Router).
 * Cada rota sabe seu nome no menu, ícone, título, subtítulo e onde aparece no menu.
 */
public enum Rota {
    DASHBOARD("Dashboard", Feather.GRID, "Visão geral da fazenda", Grupo.MENU),
    TERRENOS("Terrenos", Feather.MAP, "Gerencie as áreas de plantio da fazenda", Grupo.MENU),
    SAFRAS("Safras", Feather.CALENDAR, "Acompanhe as safras e a qualidade do café", Grupo.MENU),
    PRODUCAO("Produção", Feather.TRENDING_UP, "Colheitas em andamento e processamento", Grupo.MENU),
    ESTOQUE("Estoque", Feather.PACKAGE, "Café armazenado e movimentações", Grupo.MENU),
    INSUMOS("Insumos", Feather.DROPLET, "Fertilizantes, defensivos e outros insumos", Grupo.MENU),
    FUNCIONARIOS("Funcionários", Feather.USERS, "Equipe, escala do dia e folha de pagamento", Grupo.MENU),
    FINANCEIRO("Financeiro", Feather.DOLLAR_SIGN, "Receitas, despesas e resultado", Grupo.MENU),
    RELATORIOS("Relatórios", Feather.FILE_TEXT, "Relatórios em PDF para imprimir ou enviar", Grupo.MENU),
    CLIMA("Clima", Feather.CLOUD, "Previsão do tempo e recomendações para a lavoura", Grupo.MENU),
    CONFIGURACOES("Configurações", Feather.SETTINGS, "Dados da propriedade e notificações", Grupo.RODAPE),
    USUARIOS("Usuários", Feather.USER_CHECK, "Quem pode acessar o sistema", Grupo.RODAPE),
    CATALOGO("Catálogo", Feather.LAYERS, "Somente no modo de desenvolvimento", Grupo.DESENVOLVIMENTO);

    /** Onde o item aparece no menu lateral. */
    public enum Grupo {
        MENU,
        RODAPE,
        /** Só aparece se existir uma tela registrada (perfil dev). */
        DESENVOLVIMENTO
    }

    private final String rotulo;
    private final Ikon icone;
    private final String subtitulo;
    private final Grupo grupo;

    Rota(String rotulo, Ikon icone, String subtitulo, Grupo grupo) {
        this.rotulo = rotulo;
        this.icone = icone;
        this.subtitulo = subtitulo;
        this.grupo = grupo;
    }

    /** Texto do item no menu e título da tela. */
    public String rotulo() {
        return rotulo;
    }

    public Ikon icone() {
        return icone;
    }

    public String subtitulo() {
        return subtitulo;
    }

    public Grupo grupo() {
        return grupo;
    }
}
