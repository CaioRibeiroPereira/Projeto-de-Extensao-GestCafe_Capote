package br.com.gestcafe.desktop.banco;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StatusBancoTest {

    @Test
    void descricaoMostraNomeEVersaoCurta() {
        var status = new StatusBanco("gestcafe", "16.15 (Debian 16.15-1.pgdg120+1)");

        assertThat(status.descricao())
                .isEqualTo("Conectado ao banco \"gestcafe\" (PostgreSQL 16.15)");
    }

    @Test
    void descricaoToleraVersaoAusente() {
        var status = new StatusBanco("gestcafe", null);

        assertThat(status.descricao()).isEqualTo("Conectado ao banco \"gestcafe\" (PostgreSQL )");
    }
}
