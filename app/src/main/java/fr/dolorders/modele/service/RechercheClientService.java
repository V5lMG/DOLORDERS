/*
 * Pas de copyright ni de droit d'auteur
 * RechercheClientService.java
 */
package fr.dolorders.modele.service;

import com.google.android.material.textfield.TextInputEditText;

/**
 * Service gérant la logique de la recherche client (nettoyage des champs).
 * @author Xavier Taborda Rodrigo
 */
public class RechercheClientService {

    /**
     * Lit le texte d'un champ en évitant de récupérer un null.
     * @param champ Le champ à lire.
     * @return Le texte du champ ou une chaîne vide si null.
     */
    public String lireChamp(TextInputEditText champ) {
        if (champ != null && champ.getText() != null) {
            return champ.getText().toString().trim();
        }
        return "";
    }
}