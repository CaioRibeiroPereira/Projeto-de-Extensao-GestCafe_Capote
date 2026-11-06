package br.com.gestcafe.desktop.ui;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import br.com.gestcafe.desktop.banco.StatusBanco;
import br.com.gestcafe.desktop.banco.StatusBancoService;

/**
 * Controller da janela inicial (provisória, substituída pelo AppShell na Parte 4).
 *
 * <p>É um bean do Spring ({@code @Component}) com escopo {@code prototype}: cada vez
 * que o FXML é carregado, o Spring cria um controller novo.</p>
 */
@Component
@Scope("prototype")
public class JanelaPrincipalController {

    private static final Logger log = LoggerFactory.getLogger(JanelaPrincipalController.class);

    private final StatusBancoService statusBancoService;

    @FXML
    private Label lblStatus;

    public JanelaPrincipalController(StatusBancoService statusBancoService) {
        this.statusBancoService = statusBancoService;
    }

    /** Chamado pelo FXMLLoader depois de ligar os campos {@code @FXML}. */
    @FXML
    private void initialize() {
        lblStatus.setText("Verificando conexão com o banco de dados…");

        // Task = trabalho em segundo plano (parecido com uma Promise rodando num worker).
        Task<StatusBanco> consulta = new Task<>() {
            @Override
            protected StatusBanco call() {
                return statusBancoService.consultar();
            }
        };
        // onSucceeded/onFailed já rodam na thread da interface: podemos mexer na tela.
        consulta.setOnSucceeded(e -> {
            StatusBanco status = consulta.getValue();
            log.info("Banco OK: {}", status.descricao());
            lblStatus.setText(status.descricao());
        });
        consulta.setOnFailed(e -> {
            log.error("Falha ao consultar o banco", consulta.getException());
            lblStatus.setText("Não foi possível falar com o banco de dados.");
        });

        Thread thread = new Thread(consulta, "consulta-status-banco");
        thread.setDaemon(true);
        thread.start();
    }
}
