package br.com.gestcafe.core.producao;

/**
 * Por onde passa o café depois de colhido, na ordem.
 * Tudo o que ainda não foi armazenado conta como "em processamento".
 */
public enum EtapaProducao {
    COLHIDO("Colhido"),
    SECAGEM("Secagem"),
    BENEFICIAMENTO("Beneficiamento"),
    ARMAZENADO("Armazenado");

    private final String rotulo;

    EtapaProducao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    public boolean emProcessamento() {
        return this != ARMAZENADO;
    }
}
