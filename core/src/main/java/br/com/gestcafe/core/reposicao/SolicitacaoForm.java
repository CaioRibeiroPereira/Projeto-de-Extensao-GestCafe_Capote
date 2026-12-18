package br.com.gestcafe.core.reposicao;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados do pedido de reposição. Alvo e id vêm da tela (o botão do item), não são digitados. */
public record SolicitacaoForm(
        @NotNull AlvoReposicao alvo,

        @NotNull UUID alvoId,

        @NotNull(message = "Informe a quantidade.")
        @Positive(message = "A quantidade precisa ser maior que zero.")
        @DecimalMax(value = "1000000", message = "Confira o valor: passa de 1 milhão.")
        @Digits(integer = 20, fraction = 2, message = "Use no máximo duas casas depois da vírgula.")
        BigDecimal quantidade,

        @Size(max = 200, message = "Use no máximo 200 letras.")
        String observacao) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String QUANTIDADE = "quantidade";
    public static final String OBSERVACAO = "observacao";
}
