package br.com.gestcafe.desktop.ui.tema;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Regras do guia de estilo verificadas automaticamente (como um lint do ESLint).
 *
 * <ul>
 *   <li>Nenhuma cor em hex/rgb fora de {@code tokens.css} (CSS, Java e FXML).</li>
 *   <li>Peso 500/600 só pelo nome da família ("Inter Medium"/"Inter SemiBold").</li>
 *   <li>Todos os arquivos que o {@link Tema} carrega existem.</li>
 * </ul>
 */
class TemaRegrasTest {

    private static final Path MAIN = Path.of("src", "main");
    private static final String TOKENS = "tokens.css";

    /** #RGB, #RRGGBB ou #RRGGBBAA como palavra inteira. */
    private static final Pattern HEX = Pattern.compile(
            "#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3})\\b");
    /** rgb(...) / rgba(...) em CSS, ou Color.rgb/Color.web no Java. */
    private static final Pattern RGB = Pattern.compile(
            "\\brgba?\\s*\\(|Color\\.(?:rgb|web|valueOf)\\s*\\(");
    /** -fx-font-weight numérico ou semi/medium (não funciona com a Inter no Windows). */
    private static final Pattern PESO_PROIBIDO = Pattern.compile(
            "-fx-font-weight\\s*:\\s*(?:[1-9]00|semi-?bold|medium)", Pattern.CASE_INSENSITIVE);

    @Test
    void nenhumaCorForaDoArquivoDeTokens() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Path arquivo : arquivos(".css", ".java", ".fxml")) {
            if (arquivo.getFileName().toString().equals(TOKENS)) {
                continue;
            }
            procurar(arquivo, HEX, violacoes);
            procurar(arquivo, RGB, violacoes);
        }
        assertThat(violacoes)
                .as("Use um token de tokens.css (ex.: -gc-vinho) em vez de cor literal")
                .isEmpty();
    }

    @Test
    void detectoresPegamViolacoesENaoDaoFalsoPositivo() {
        assertThat(HEX.matcher("-fx-background-color: #922020;").find()).isTrue();
        assertThat(HEX.matcher("cor: #fff;").find()).isTrue();
        assertThat(RGB.matcher("-fx-fill: rgba(0,0,0,0.5);").find()).isTrue();
        assertThat(RGB.matcher("Color.web(\"red\")").find()).isTrue();
        assertThat(PESO_PROIBIDO.matcher("-fx-font-weight: 600;").find()).isTrue();

        assertThat(HEX.matcher("onAction=\"#adicionar\"").find()).isFalse();
        assertThat(HEX.matcher("raiz.lookup(\"#\" + ID)").find()).isFalse();
        assertThat(PESO_PROIBIDO.matcher("-fx-font-weight: bold;").find()).isFalse();
    }

    @Test
    void pesosIntermediariosUsamNomeDaFamilia() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Path arquivo : arquivos(".css", ".fxml")) {
            procurar(arquivo, PESO_PROIBIDO, violacoes);
        }
        assertThat(violacoes)
                .as("Use -fx-font-family: \"Inter SemiBold\" / \"Inter Medium\" (ou a classe .fonte-semibold)")
                .isEmpty();
    }

    @Test
    void fontesEFolhasDeEstiloExistemNoClasspath() {
        Tema.FONTES.forEach(fonte ->
                assertThat(Tema.class.getResource("/fonts/" + fonte)).as(fonte).isNotNull());
        Tema.FOLHAS_DE_ESTILO.forEach(folha ->
                assertThat(Tema.class.getResource(folha)).as(folha).isNotNull());
        assertThat(Tema.FOLHAS_DE_ESTILO.getFirst()).endsWith(TOKENS);
    }

    private static List<Path> arquivos(String... extensoes) throws IOException {
        try (Stream<Path> todos = Files.walk(MAIN)) {
            return todos.filter(Files::isRegularFile)
                    .filter(p -> Stream.of(extensoes).anyMatch(p.toString()::endsWith))
                    .toList();
        }
    }

    private static void procurar(Path arquivo, Pattern padrao, List<String> violacoes) throws IOException {
        List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        for (int i = 0; i < linhas.size(); i++) {
            Matcher m = padrao.matcher(linhas.get(i));
            if (m.find()) {
                violacoes.add("%s:%d → %s".formatted(arquivo, i + 1, linhas.get(i).strip()));
            }
        }
    }
}
