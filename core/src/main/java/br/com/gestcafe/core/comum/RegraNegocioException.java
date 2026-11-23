package br.com.gestcafe.core.comum;

/**
 * Uma regra do sistema impediu a operação (ex.: "Você não pode excluir o próprio usuário").
 * A mensagem já é amigável e pode ser mostrada diretamente à usuária.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagemAmigavel) {
        super(mensagemAmigavel);
    }
}
