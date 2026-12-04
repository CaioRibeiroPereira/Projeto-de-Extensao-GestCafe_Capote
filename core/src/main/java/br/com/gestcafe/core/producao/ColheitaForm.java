package br.com.gestcafe.core.producao;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Dados do formulário de colheita (criar ou editar). {@code id} nulo = colheita nova.
 * Equipe e previsão de término são opcionais.
 */
public record ColheitaForm(
        UUID id,

        @NotNull(message = "Escolha a safra.")
        UUID safraId,

        @NotNull(message = "Escolha o terreno.")
        UUID terrenoId,

        @NotNull(message = "Informe a meta em sacas.")
        @Min(value = 1, message = "A meta precisa ser de pelo menos 1 saca.")
        @Max(value = 1_000_000, message = "Confira o valor: a meta passa de 1 milhão de sacas.")
        Integer metaSacas,

        @Min(value = 0, message = "A equipe não pode ser negativa.")
        @Max(value = 10_000, message = "Confira o número de pessoas.")
        Integer equipe,

        @NotNull(message = "Informe a data de início.")
        LocalDate inicio,

        LocalDate previsaoTermino,

        @NotNull(message = "Escolha o status.")
        StatusColheita status) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String SAFRA = "safraId";
    public static final String TERRENO = "terrenoId";
    public static final String META = "metaSacas";
    public static final String EQUIPE = "equipe";
    public static final String INICIO = "inicio";
    public static final String PREVISAO = "previsaoTermino";
    public static final String STATUS = "status";
}
