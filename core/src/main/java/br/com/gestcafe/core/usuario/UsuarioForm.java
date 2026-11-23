package br.com.gestcafe.core.usuario;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados do formulário de usuário (criar ou editar). {@code id} nulo = usuário novo.
 * As mensagens já estão no português que a usuária vai ler embaixo de cada campo.
 *
 * <p>Na edição, senha em branco significa "manter a senha atual".</p>
 */
public record UsuarioForm(
        UUID id,

        @NotBlank(message = "Informe o nome.")
        @Size(max = 120, message = "Use no máximo 120 caracteres.")
        String nome,

        @NotBlank(message = "Informe o e-mail.")
        @Email(regexp = ".+@.+\\..+", message = "Digite um e-mail válido, como nome@exemplo.com.")
        @Size(max = 160, message = "Use no máximo 160 caracteres.")
        String email,

        @NotNull(message = "Escolha o tipo de acesso.")
        Papel papel,

        String senha,

        String confirmacaoSenha) {

    /** Nomes dos campos (as chaves do mapa de erros). */
    public static final String NOME = "nome";
    public static final String EMAIL = "email";
    public static final String PAPEL = "papel";
    public static final String SENHA = "senha";
    public static final String CONFIRMACAO = "confirmacaoSenha";
}
