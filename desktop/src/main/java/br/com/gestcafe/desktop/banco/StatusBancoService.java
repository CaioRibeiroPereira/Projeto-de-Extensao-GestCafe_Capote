package br.com.gestcafe.desktop.banco;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Pergunta ao banco quem ele é. Serve para provar que o desktop está conectado.
 *
 * <p>O {@link JdbcTemplate} chega pelo construtor (injeção de dependência): o Spring
 * vê que este Service precisa dele e entrega a instância pronta, já ligada ao
 * banco configurado em {@code application-dev.yml}.</p>
 */
@Service
public class StatusBancoService {

    private static final String SQL =
            "select current_database(), current_setting('server_version')";

    private final JdbcTemplate jdbc;

    public StatusBancoService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Executa uma consulta real no banco. Chame fora da thread da interface. */
    public StatusBanco consultar() {
        return jdbc.queryForObject(SQL,
                (linha, numero) -> new StatusBanco(linha.getString(1), linha.getString(2)));
    }
}
