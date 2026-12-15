package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dados do formulário de movimentação. A entrada usa só o destino, a saída só a origem
 * e a transferência os dois; o Service ignora o armazém que não vale para o tipo.
 */
public record MovimentacaoForm(
        @NotNull(message = "Escolha o tipo.")
        TipoMovimentacao tipo,

        @NotNull(message = "Escolha o café.")
        UUID itemId,

        UUID origemId,

        UUID destinoId,

        @NotNull(message = "Informe a quantidade de sacas.")
        @Positive(message = "As sacas precisam ser maiores que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão de sacas.")
        @Digits(integer = 20, fraction = 1, message = "Use no máximo uma casa depois da vírgula.")
        BigDecimal sacas,

        @NotNull(message = "Informe a data.")
        LocalDate data,

        @Size(max = 200, message = "Use no máximo 200 letras.")
        String observacao) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String TIPO = "tipo";
    public static final String ITEM = "itemId";
    public static final String ORIGEM = "origemId";
    public static final String DESTINO = "destinoId";
    public static final String SACAS = "sacas";
    public static final String DATA = "data";
    public static final String OBSERVACAO = "observacao";
}
