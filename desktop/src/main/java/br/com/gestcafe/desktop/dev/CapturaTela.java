package br.com.gestcafe.desktop.dev;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.util.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ferramenta de desenvolvimento: salva uma imagem PNG de um nó da tela.
 *
 * <p>Ativada pela propriedade de JVM {@code -Dgestcafe.captura=C:/caminho/arquivo.png}
 * (ver "Capturar o catálogo como imagem" no README).
 * Útil para revisar o catálogo ou mandar o visual para o orientador.
 * Sem a propriedade, não faz nada.</p>
 */
public final class CapturaTela {

    public static final String PROPRIEDADE = "gestcafe.captura";
    /** Com {@code -Dgestcafe.captura.sair=true}, fecha o app depois de salvar. */
    public static final String PROPRIEDADE_SAIR = "gestcafe.captura.sair";

    private static final Logger log = LoggerFactory.getLogger(CapturaTela.class);

    private CapturaTela() {
    }

    /** Agenda a captura para 1,5 s depois (tempo de o CSS e o layout assentarem). */
    public static void agendarSeSolicitado(Node no) {
        String destino = System.getProperty(PROPRIEDADE);
        if (destino == null || destino.isBlank() || no == null) {
            return;
        }
        PauseTransition espera = new PauseTransition(Duration.millis(1500));
        espera.setOnFinished(e -> {
            salvar(no, new File(destino));
            if (Boolean.getBoolean(PROPRIEDADE_SAIR)) {
                Platform.exit();
            }
        });
        espera.play();
    }

    private static void salvar(Node no, File destino) {
        WritableImage imagem = no.snapshot(new SnapshotParameters(), null);
        int largura = (int) imagem.getWidth();
        int altura = (int) imagem.getHeight();
        int[] pixels = new int[largura * altura];
        PixelReader leitor = imagem.getPixelReader();
        leitor.getPixels(0, 0, largura, altura, PixelFormat.getIntArgbInstance(), pixels, 0, largura);

        BufferedImage saida = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        saida.setRGB(0, 0, largura, altura, pixels, 0, largura);
        try {
            File pasta = destino.getAbsoluteFile().getParentFile();
            if (pasta != null) {
                pasta.mkdirs();
            }
            ImageIO.write(saida, "png", destino);
            log.info("Captura salva em {} ({}x{})", destino.getAbsolutePath(), largura, altura);
        } catch (IOException e) {
            log.error("Não foi possível salvar a captura em {}", destino, e);
        }
    }
}
