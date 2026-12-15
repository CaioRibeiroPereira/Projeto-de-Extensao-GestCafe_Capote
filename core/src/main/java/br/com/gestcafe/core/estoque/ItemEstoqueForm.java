package br.com.gestcafe.core.estoque;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados do formulário de item de estoque (criar ou editar). {@code id} nulo = item novo. */
public record ItemEstoqueForm(
        UUID id,

        @NotBlank(message = "Informe o nome do café.")
        @Size(max = 60, message = "Use no máximo 60 letras.")
        String nome,

        @NotNull(message = "Informe o estoque ideal em sacas.")
        @Positive(message = "O estoque ideal precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão de sacas.")
        @Digits(integer = 20, fraction = 1, message = "Use no máximo uma casa depois da vírgula.")
        BigDecimal estoqueIdeal) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String NOME = "nome";
    public static final String IDEAL = "estoqueIdeal";
}
