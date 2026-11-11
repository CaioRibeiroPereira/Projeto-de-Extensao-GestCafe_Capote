package br.com.gestcafe.desktop.ui.componentes;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import javafx.concurrent.Task;

/**
 * Executa trabalho demorado (banco, PDF, internet) FORA da thread da interface.
 *
 * <p>Pense numa Promise: {@code Tarefas.de(() -> service.listar())} cria a tarefa,
 * {@code setOnSucceeded} é o {@code .then} e {@code setOnFailed} é o {@code .catch}.
 * Os dois já rodam na thread da tela, então podem mexer em componentes.</p>
 */
public final class Tarefas {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    /** Threads "daemon": não impedem o programa de fechar. */
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(trabalho -> {
        Thread thread = new Thread(trabalho, "gestcafe-tarefa-" + CONTADOR.incrementAndGet());
        thread.setDaemon(true);
        return thread;
    });

    private Tarefas() {
    }

    /** Cria uma tarefa a partir de uma função (ainda não inicia). */
    public static <T> Task<T> de(Callable<T> trabalho) {
        return new Task<>() {
            @Override
            protected T call() throws Exception {
                return trabalho.call();
            }
        };
    }

    /** Inicia a tarefa em segundo plano e devolve ela mesma (para encadear). */
    public static <T> Task<T> executar(Task<T> tarefa) {
        EXECUTOR.execute(tarefa);
        return tarefa;
    }
}
