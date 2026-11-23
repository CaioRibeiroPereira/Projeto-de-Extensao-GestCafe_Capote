package br.com.gestcafe.core.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import br.com.gestcafe.core.comum.EntidadeBase;

/** Pessoa que pode entrar no sistema. A senha fica guardada só como resumo BCrypt. */
@Entity
@Table(name = "usuarios")
public class Usuario extends EntidadeBase {

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Papel papel;

    @Column(name = "codigo_recuperacao_hash", length = 100)
    private String codigoRecuperacaoHash;

    protected Usuario() {
        // exigido pelo JPA
    }

    public Usuario(String nome, String email, String senhaHash, Papel papel) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.papel = papel;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public Papel getPapel() {
        return papel;
    }

    public void setPapel(Papel papel) {
        this.papel = papel;
    }

    public String getCodigoRecuperacaoHash() {
        return codigoRecuperacaoHash;
    }

    public void setCodigoRecuperacaoHash(String codigoRecuperacaoHash) {
        this.codigoRecuperacaoHash = codigoRecuperacaoHash;
    }

    public boolean isAdmin() {
        return papel == Papel.ADMIN;
    }
}
