package br.com.gestcafe.core.producao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/**
 * Dados do formulário "Atualizar produção" (criar ou editar um registro).
 * {@code id} nulo = registro novo. A nota SCA é opcional.
 */
public record RegistroForm(
        UUID id,

        @NotNull(message = "Escolha a colheita.")
        UUID colheitaId,

        @NotNull(message = "Informe a data.")
        LocalDate data,

        @NotNull(message = "Informe quantas sacas.")
        @DecimalMin(value = "0.1", message = "As sacas precisam ser maiores que zero.")
        @Digits(integer = 9, fraction = 1, message = "Use no máximo 1 casa decimal.")
        BigDecimal sacas,

        @DecimalMin(value = "0", message = "A nota SCA vai de 0 a 100.")
        @DecimalMax(value = "100", message = "A nota SCA vai de 0 a 100.")
        @Digits(integer = 3, fraction = 1, message = "Use no máximo 1 casa decimal.")
        BigDecimal qualidadeSca,

        @NotNull(message = "Escolha a etapa.")
        EtapaProducao etapa) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String COLHEITA = "colheitaId";
    public static final String DATA = "data";
    public static final String SACAS = "sacas";
    public static final String QUALIDADE = "qualidadeSca";
    public static final String ETAPA = "etapa";
}
