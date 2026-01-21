/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * FichierInterneUtilitaire.java
 */
package fr.dolorders.utilitaire;

import android.content.Context;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * Utilitaire de lecture et écriture de fichiers internes.
 * Fournit :
 * - lecture d'un fichier interne en String
 * - écriture d'un contenu dans un fichier interne
 */
public final class FichierInterneUtilitaire {

    /**
     * Constructeur privé pour empêcher l'instanciation.
     */
    private FichierInterneUtilitaire() {
    }

    /**
     * Lit le contenu d'un fichier interne.
     * Si le fichier n'existe pas, retourne une chaîne vide.
     *
     * @param context contexte Android
     * @param nomFichier nom du fichier à lire
     * @return contenu du fichier ou chaîne vide
     * @throws IOException erreur I/O autre que fichier absent
     */
    public static String lireFichier(Context context, String nomFichier)
            throws IOException {
        String contenu = "";

        try {
            FileInputStream flux = context.openFileInput(nomFichier);
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(flux)
            );

            StringBuilder sb = new StringBuilder();
            String ligne = br.readLine();

            while (ligne != null) {
                sb.append(ligne);
                ligne = br.readLine();
            }

            flux.close();
            contenu = sb.toString();
        } catch (FileNotFoundException e) {
            contenu = "";
        }

        return contenu;
    }

    /**
     * Écrit un contenu dans un fichier interne.
     * Le fichier est créé s'il n'existe pas et écrasé sinon.
     *
     * @param context contexte Android
     * @param nomFichier nom du fichier à écrire
     * @param contenu contenu à enregistrer
     * @throws IOException erreur d'écriture
     */
    public static void ecrireFichier(Context context, String nomFichier, String contenu)
            throws IOException {
        FileOutputStream fichier = context.openFileOutput(
                nomFichier, Context.MODE_PRIVATE
        );
        fichier.write(contenu.getBytes());
        fichier.close();
    }
}