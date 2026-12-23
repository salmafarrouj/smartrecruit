package com.codevision.smartrecruit.dto;

import java.util.Arrays;
import java.util.List;

/** Conversion entre une liste et le texte « a, b, c » enregistré dans la base. */
public final class Listes {

    private Listes() {
    }

    public static String versTexte(List<String> valeurs) {
        return valeurs == null ? "" : String.join(", ", valeurs);
    }

    public static List<String> depuisTexte(String texte) {
        if (texte == null || texte.isBlank()) {
            return List.of();
        }
        return Arrays.stream(texte.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
