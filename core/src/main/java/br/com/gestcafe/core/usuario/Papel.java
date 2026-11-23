package br.com.gestcafe.core.usuario;

/** Tipo de acesso ao sistema. */
public enum Papel {
    /** Pode tudo, inclusive gerenciar usuários. */
    ADMIN("Administrador"),
    /** Usa o sistema, mas não gerencia usuários. */
    COMUM("Comum");

    private final String rotulo;

    Papel(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
