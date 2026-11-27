package br.com.gestcafe.core.terreno;

import java.util.UUID;

/** Variedade com a quantidade de terrenos que a usam (para a lista de variedades). */
public record VariedadeResumo(UUID id, String nome, long terrenos) {
}
