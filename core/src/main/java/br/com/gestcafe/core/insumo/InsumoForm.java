package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Dados do formulário de insumo (criar ou editar). {@code id} nulo = insumo novo. */
public record InsumoForm(
        UUID id,

        @NotBlank(message = "Informe o nome do insumo.")
        @Size(max = 60, message = "Use no máximo 60 letras.")
        String nome,

        @NotNull(message = "Escolha a categoria.")
        CategoriaInsumo categoria,

        @Size(max = 60, message = "Use no máximo 60 letras.")
        String fornecedor,

        @NotNull(message = "Escolha a unidade.")
        UnidadeInsumo unidade,

        @NotNull(message = "Informe o estoque mínimo.")
        @PositiveOrZero(message = "O mínimo não pode ser negativo.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal minimo,

        @NotNull(message = "Informe o estoque máximo.")
        @Positive(message = "O máximo precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal maximo,

        @Positive(message = "O preço precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal preco) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String NOME = "nome";
    public static final String CATEGORIA = "categoria";
    public static final String FORNECEDOR = "fornecedor";
    public static final String UNIDADE = "unidade";
    public static final String MINIMO = "minimo";
    public static final String MAXIMO = "maximo";
    public static final String PRECO = "preco";
}
