package br.com.gestcafe.desktop.ui.componentes;

import java.util.Map;

import br.com.gestcafe.core.comum.RegraNegocioException;
import br.com.gestcafe.core.comum.ValidacaoException;

/**
 * Trata a falha de uma tarefa do jeito padrão de todas as telas:
 * <ul>
 *   <li>erro de preenchimento → mensagem embaixo de cada campo</li>
 *   <li>regra do sistema → aviso vermelho com a mensagem amigável</li>
 *   <li>erro inesperado → aviso vermelho genérico; o detalhe técnico vai para o log</li>
 * </ul>
 */
public final class Erros {

    private Erros() {
    }

    public static void tratar(Throwable erro, Map<String, CampoFormulario> campos, String mensagemInesperada) {
        if (erro instanceof ValidacaoException validacao) {
            Map<String, String> semCampo = CampoFormulario.mostrarErros(campos, validacao.getErros());
            semCampo.values().stream().findFirst().ifPresent(Toast::erro);
        } else if (erro instanceof RegraNegocioException regra) {
            Toast.erro(regra.getMessage());
        } else {
            Toast.erro(mensagemInesperada, erro);
        }
    }

    /** Para telas sem formulário (ex.: excluir um item da lista). */
    public static void tratar(Throwable erro, String mensagemInesperada) {
        tratar(erro, Map.of(), mensagemInesperada);
    }
}
