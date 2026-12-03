package br.com.gestcafe.core.safra;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados do formulário de safra (criar ou editar). {@code id} nulo = safra nova.
 * Variedade, área, previsão de término e observações são opcionais.
 */
public record SafraForm(
        UUID id,

        @NotNull(message = "Informe o ano da safra.")
        @Min(value = 2000, message = "Use um ano entre 2000 e 2100.")
        @Max(value = 2100, message = "Use um ano entre 2000 e 2100.")
        Integer ano,

        @NotNull(message = "Informe a meta em sacas.")
        @Min(value = 1, message = "A meta precisa ser de pelo menos 1 saca.")
        @Max(value = 1_000_000, message = "Confira o valor: a meta passa de 1 milhão de sacas.")
        Integer metaSacas,

        UUID variedadeId,

        @DecimalMin(value = "0.01", message = "A área precisa ser maior que zero.")
        @Digits(integer = 8, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal areaHa,

        @NotNull(message = "Informe a data de início.")
        LocalDate inicio,

        LocalDate previsaoTermino,

        @Size(max = 500, message = "Use no máximo 500 caracteres.")
        String observacoes) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String ANO = "ano";
    public static final String META = "metaSacas";
    public static final String VARIEDADE = "variedadeId";
    public static final String AREA = "areaHa";
    public static final String INICIO = "inicio";
    public static final String PREVISAO = "previsaoTermino";
    public static final String OBSERVACOES = "observacoes";
}
