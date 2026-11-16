package br.com.gestcafe.desktop.ui.shell;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Node;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Controla qual tela está aberta.
 *
 * <p>O Spring entrega a lista de todas as {@link FabricaTela} existentes (injeção de
 * uma lista de beans). Rotas sem tela pronta mostram a {@link TelaEmConstrucao}.
 * Quem quiser reagir à troca de tela observa {@link #rotaAtualProperty()}
 * (parecido com um {@code useState} compartilhado).</p>
 */
@Component
public class Navegador {

    private final Map<Rota, FabricaTela> fabricas = new EnumMap<>(Rota.class);
    private final ReadOnlyObjectWrapper<Rota> rotaAtual = new ReadOnlyObjectWrapper<>();

    /** Usado pelo Spring: {@code ObjectProvider} aceita "nenhuma tela registrada" sem erro. */
    @Autowired
    public Navegador(ObjectProvider<FabricaTela> telas) {
        this(telas.orderedStream().toList());
    }

    /** Usado nos testes, com uma lista montada à mão. */
    public Navegador(List<FabricaTela> telas) {
        for (FabricaTela tela : telas) {
            FabricaTela anterior = fabricas.put(tela.rota(), tela);
            if (anterior != null) {
                throw new IllegalStateException("Duas telas para a rota " + tela.rota());
            }
        }
    }

    /** Abre a tela da rota (se já estiver nela, não faz nada). */
    public void ir(Rota rota) {
        rotaAtual.set(Objects.requireNonNull(rota));
    }

    public Rota getRotaAtual() {
        return rotaAtual.get();
    }

    public ReadOnlyObjectProperty<Rota> rotaAtualProperty() {
        return rotaAtual.getReadOnlyProperty();
    }

    /** A rota aparece no menu? (as de desenvolvimento só se tiverem tela registrada) */
    public boolean visivelNoMenu(Rota rota) {
        return rota.grupo() != Rota.Grupo.DESENVOLVIMENTO || fabricas.containsKey(rota);
    }

    /** Já existe uma tela de verdade para a rota? */
    public boolean temTelaPronta(Rota rota) {
        return fabricas.containsKey(rota);
    }

    /** Monta a tela da rota: a tela real ou, se ainda não existir, a "em construção". */
    public Node criarTela(Rota rota) {
        FabricaTela fabrica = fabricas.get(rota);
        return fabrica != null ? fabrica.criar() : TelaEmConstrucao.criar(rota);
    }
}
