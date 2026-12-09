package br.com.gestcafe.core.dashboard;

/**
 * Um aviso do Dashboard, GERADO a partir dos dados (nunca digitado).
 *
 * @param nivel      gravidade (define a cor e a ordem)
 * @param titulo     frase curta ("Colheita atrasada")
 * @param descricao  o detalhe ("Talhão da Serra passou da previsão de 15/12/2026")
 */
public record Alerta(Nivel nivel, String titulo, String descricao) {

    /** Do mais grave para o mais leve (é a ordem da lista). */
    public enum Nivel {
        PERIGO,
        ATENCAO,
        INFORMACAO
    }
}
