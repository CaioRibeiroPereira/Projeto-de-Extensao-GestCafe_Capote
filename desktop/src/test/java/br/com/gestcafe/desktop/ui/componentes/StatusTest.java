package br.com.gestcafe.desktop.ui.componentes;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import br.com.gestcafe.core.estoque.NivelEstoque;

class StatusTest {

    private static final Path COMPONENTS_CSS = Path.of("src", "main", "resources", "css", "components.css");

    @ParameterizedTest
    @EnumSource(Status.class)
    void todoStatusTemRotuloEClasseDefinidaNoCss(Status status) throws IOException {
        String css = Files.readString(COMPONENTS_CSS, StandardCharsets.UTF_8);

        assertThat(status.rotulo()).isNotBlank();
        assertThat(status.classeCss()).startsWith("badge-");
        assertThat(css).as("components.css precisa estilizar ." + status.classeCss())
                .contains("." + status.classeCss() + " ");
    }

    @Test
    void nivelDeEstoqueViraOSeloCerto() {
        assertThat(Status.de(NivelEstoque.NORMAL)).isEqualTo(Status.NORMAL);
        assertThat(Status.de(NivelEstoque.BAIXO)).isEqualTo(Status.BAIXO);
        assertThat(Status.de(NivelEstoque.CRITICO)).isEqualTo(Status.CRITICO);
    }
}
