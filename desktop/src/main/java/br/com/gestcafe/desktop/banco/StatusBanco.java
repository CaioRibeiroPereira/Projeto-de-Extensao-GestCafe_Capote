package br.com.gestcafe.desktop.banco;

/**
 * Resultado da verificação de conexão com o banco local.
 *
 * <p>{@code record} é uma classe imutável só de dados (pense num {@code type} do
 * TypeScript com {@code readonly} em tudo): o Java gera construtor, getters,
 * {@code equals}, {@code hashCode} e {@code toString}.</p>
 *
 * @param nomeBanco    nome do banco conectado (ex.: "gestcafe")
 * @param versaoServidor versão do PostgreSQL (ex.: "16.15")
 */
public record StatusBanco(String nomeBanco, String versaoServidor) {

    /** Texto amigável mostrado na janela. */
    public String descricao() {
        String versaoCurta = versaoServidor == null ? "" : versaoServidor.split(" ")[0];
        return "Conectado ao banco \"%s\" (PostgreSQL %s)".formatted(nomeBanco, versaoCurta);
    }
}
