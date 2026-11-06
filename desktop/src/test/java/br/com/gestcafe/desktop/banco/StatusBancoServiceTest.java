package br.com.gestcafe.desktop.banco;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/**
 * Teste unitário com Mockito: o JdbcTemplate é "de mentira" (como um jest.fn()),
 * então o teste roda sem banco. Testes com banco de verdade chegam na Parte 5
 * (Testcontainers).
 */
@ExtendWith(MockitoExtension.class)
class StatusBancoServiceTest {

    @Mock
    private JdbcTemplate jdbc;

    @Mock
    private ResultSet linha;

    @Test
    @SuppressWarnings("unchecked")
    void consultarConverteALinhaDoBancoEmStatusBanco() throws Exception {
        when(linha.getString(1)).thenReturn("gestcafe");
        when(linha.getString(2)).thenReturn("16.15");
        // Quando o service chamar queryForObject, executamos o RowMapper dele na linha falsa.
        when(jdbc.queryForObject(anyString(), any(RowMapper.class)))
                .thenAnswer(chamada -> {
                    RowMapper<StatusBanco> mapper = chamada.getArgument(1);
                    return mapper.mapRow(linha, 0);
                });

        StatusBanco status = new StatusBancoService(jdbc).consultar();

        assertThat(status).isEqualTo(new StatusBanco("gestcafe", "16.15"));
    }
}
