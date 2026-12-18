package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dados do formulário de compra.
 *
 * @param lancarDespesa {@code true} gera a despesa no Financeiro (aí o preço é obrigatório);
 *                      {@code false} para o que já estava na fazenda
 */
public record CompraForm(
        @NotNull(message = "Escolha o insumo.")
        UUID insumoId,

        @NotNull(message = "Informe a data.")
        LocalDate data,

        @NotNull(message = "Informe a quantidade.")
        @Positive(message = "A quantidade precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal quantidade,

        @Positive(message = "O preço precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal preco,

        @Size(max = 60, message = "Use no máximo 60 letras.")
        String fornecedor,

        boolean lancarDespesa) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String INSUMO = "insumoId";
    public static final String DATA = "data";
    public static final String QUANTIDADE = "quantidade";
    public static final String PRECO = "preco";
    public static final String FORNECEDOR = "fornecedor";
}
