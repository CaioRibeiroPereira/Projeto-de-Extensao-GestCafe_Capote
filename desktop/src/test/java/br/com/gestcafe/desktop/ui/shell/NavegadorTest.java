package br.com.gestcafe.desktop.ui.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.Node;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class NavegadorTest {

    /** Tela falsa: só registra que foi montada (não precisa de janela). */
    private static FabricaTela telaFalsa(Rota rota, List<Rota> montadas) {
        return new FabricaTela() {
            @Override
            public Rota rota() {
                return rota;
            }

            @Override
            public Node criar() {
                montadas.add(rota);
                return null;
            }
        };
    }

    @Test
    void comecaSemTelaENavegaParaARotaPedida() {
        Navegador navegador = new Navegador(List.of());
        assertThat(navegador.getRotaAtual()).isNull();

        navegador.ir(Rota.TERRENOS);

        assertThat(navegador.getRotaAtual()).isEqualTo(Rota.TERRENOS);
    }

    @Test
    void avisaQuemObservaATrocaDeTela() {
        Navegador navegador = new Navegador(List.of());
        List<Rota> avisos = new ArrayList<>();
        navegador.rotaAtualProperty().addListener((obs, antes, depois) -> avisos.add(depois));

        navegador.ir(Rota.DASHBOARD);
        navegador.ir(Rota.SAFRAS);
        navegador.ir(Rota.SAFRAS); // mesma tela: não avisa de novo

        assertThat(avisos).containsExactly(Rota.DASHBOARD, Rota.SAFRAS);
    }

    @Test
    void usaATelaRegistradaParaARota() {
        List<Rota> montadas = new ArrayList<>();
        Navegador navegador = new Navegador(List.of(telaFalsa(Rota.TERRENOS, montadas)));

        navegador.criarTela(Rota.TERRENOS);

        assertThat(montadas).containsExactly(Rota.TERRENOS);
        assertThat(navegador.temTelaPronta(Rota.TERRENOS)).isTrue();
        assertThat(navegador.temTelaPronta(Rota.SAFRAS)).isFalse();
    }

    @Test
    void catalogoSoApareceNoMenuQuandoExisteATela() {
        Navegador semCatalogo = new Navegador(List.of());
        Navegador comCatalogo = new Navegador(List.of(telaFalsa(Rota.CATALOGO, new ArrayList<>())));

        assertThat(semCatalogo.visivelNoMenu(Rota.CATALOGO)).isFalse();
        assertThat(comCatalogo.visivelNoMenu(Rota.CATALOGO)).isTrue();
        assertThat(semCatalogo.visivelNoMenu(Rota.TERRENOS)).isTrue();
    }

    @Test
    void recusaDuasTelasParaAMesmaRota() {
        List<Rota> montadas = new ArrayList<>();
        assertThatThrownBy(() -> new Navegador(List.of(
                telaFalsa(Rota.TERRENOS, montadas), telaFalsa(Rota.TERRENOS, montadas))))
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @EnumSource(Rota.class)
    void todaRotaTemNomeIconeESubtitulo(Rota rota) {
        assertThat(rota.rotulo()).isNotBlank();
        assertThat(rota.icone()).isNotNull();
        assertThat(rota.subtitulo()).isNotBlank();
    }

    @Test
    void menuTemOsDezItensDoGuiaNaOrdem() {
        List<Rota> menu = List.of(Rota.values()).stream()
                .filter(r -> r.grupo() == Rota.Grupo.MENU)
                .toList();

        assertThat(menu).extracting(Rota::rotulo).containsExactly(
                "Dashboard", "Terrenos", "Safras", "Produção", "Estoque",
                "Insumos", "Funcionários", "Financeiro", "Relatórios", "Clima");
    }
}
