package br.com.gestcafe.core.comum;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Senhas nunca são guardadas como texto: só o "resumo" BCrypt (como o bcrypt do Node).
 * Mesmo quem abrir o banco não consegue descobrir a senha.
 */
@Configuration
public class SegurancaConfig {

    @Bean
    public PasswordEncoder codificadorDeSenha() {
        return new BCryptPasswordEncoder();
    }
}
