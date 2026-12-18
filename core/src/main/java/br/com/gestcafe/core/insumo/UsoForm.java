package br.com.gestcafe.core.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados do formulário de uso. {@code terrenoId} nulo = uso geral da fazenda. */
public record UsoForm(
        @NotNull(message = "Escolha o insumo.")
        UUID insumoId,

        UUID terrenoId,

        @NotNull(message = "Informe a data.")
        LocalDate data,

        @NotNull(message = "Informe a quantidade.")
        @Positive(message = "A quantidade precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal quantidade,

        @Size(max = 200, message = "Use no máximo 200 letras.")
        String observacao) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String INSUMO = "insumoId";
    public static final String TERRENO = "terrenoId";
    public static final String DATA = "data";
    public static final String QUANTIDADE = "quantidade";
    public static final String OBSERVACAO = "observacao";
}
