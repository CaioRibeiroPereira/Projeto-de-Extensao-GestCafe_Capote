package br.com.gestcafe.core.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CodigoRecuperacaoTest {

    @Test
    void temFormatoDeTresBlocosDeQuatro() {
        assertThat(CodigoRecuperacao.gerar()).matches("[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}");
    }

    @Test
    void naoUsaCaracteresQueSeConfundemAoAnotar() {
        String codigo = CodigoRecuperacao.gerar(new Random(42));
        for (int i = 0; i < 200; i++) {
            codigo += CodigoRecuperacao.gerar(new Random(i));
        }
        assertThat(codigo).doesNotContain("0", "O", "1", "I", "L");
    }

    @Test
    void geraCodigosDiferentes() {
        Set<String> codigos = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            codigos.add(CodigoRecuperacao.gerar());
        }
        assertThat(codigos).hasSize(100);
    }

    @Test
    void normalizarIgnoraMaiusculasEspacosETracos() {
        assertThat(CodigoRecuperacao.normalizar(" k7qx-2mpa 9trd ")).isEqualTo("K7QX2MPA9TRD");
        assertThat(CodigoRecuperacao.normalizar("K7QX-2MPA-9TRD")).isEqualTo("K7QX2MPA9TRD");
        assertThat(CodigoRecuperacao.normalizar(null)).isEmpty();
    }
}
