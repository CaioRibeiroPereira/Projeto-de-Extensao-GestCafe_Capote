package br.com.gestcafe.desktop;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Configuração raiz do Spring.
 *
 * <p>Não tem {@code main}: quem sobe o Spring é o {@link GestCafeApp#init()}.
 * Os pacotes apontam para {@code br.com.gestcafe} inteiro para enxergar também
 * as entidades e repositórios que vão morar no módulo {@code core}.</p>
 */
@SpringBootApplication(scanBasePackages = "br.com.gestcafe")
@EntityScan("br.com.gestcafe")
@EnableJpaRepositories("br.com.gestcafe")
public class GestCafeDesktopApplication {
}
