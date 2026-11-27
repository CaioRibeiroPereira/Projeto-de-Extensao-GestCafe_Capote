package br.com.gestcafe.core.terreno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados do formulário de terreno (criar ou editar). {@code id} nulo = terreno novo.
 * Variedade, produtividade e próxima colheita são opcionais.
 */
public record TerrenoForm(
        UUID id,

        @NotBlank(message = "Informe o nome do terreno.")
        @Size(max = 120, message = "Use no máximo 120 caracteres.")
        String nome,

        @NotNull(message = "Informe a área em hectares.")
        @DecimalMin(value = "0.01", message = "A área precisa ser maior que zero.")
        @Digits(integer = 8, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal areaHa,

        @NotNull(message = "Escolha o status.")
        StatusTerreno status,

        UUID variedadeId,

        @DecimalMin(value = "0", message = "A produtividade não pode ser negativa.")
        @DecimalMax(value = "150", message = "Confira o valor: mais de 150 sacas/ha não é realista.")
        @Digits(integer = 3, fraction = 1, message = "Use no máximo 1 casa decimal.")
        BigDecimal produtividade,

        LocalDate proximaColheita) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String NOME = "nome";
    public static final String AREA = "areaHa";
    public static final String STATUS = "status";
    public static final String VARIEDADE = "variedadeId";
    public static final String PRODUTIVIDADE = "produtividade";
    public static final String PROXIMA_COLHEITA = "proximaColheita";
}
