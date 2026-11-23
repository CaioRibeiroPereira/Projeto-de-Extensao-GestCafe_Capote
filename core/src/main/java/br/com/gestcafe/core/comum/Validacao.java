package br.com.gestcafe.core.comum;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.stereotype.Component;

/**
 * Roda as anotações de Bean Validation ({@code @NotBlank}, {@code @Email}...) de um DTO e
 * devolve um mapa campo → primeira mensagem (como o {@code errors} do react-hook-form).
 */
@Component
public class Validacao {

    private final Validator validator;

    public Validacao(Validator validator) {
        this.validator = validator;
    }

    /** Mapa mutável: o Service pode acrescentar erros das suas próprias regras. */
    public Map<String, String> verificar(Object formulario) {
        Map<String, String> erros = new LinkedHashMap<>();
        validator.validate(formulario).stream()
                .sorted(Comparator.comparing((ConstraintViolation<Object> v) -> v.getPropertyPath().toString()))
                .forEach(v -> erros.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return erros;
    }

    /** Lança {@link ValidacaoException} se houver algum erro. */
    public static void exigirSemErros(Map<String, String> erros) {
        if (!erros.isEmpty()) {
            throw new ValidacaoException(erros);
        }
    }
}
