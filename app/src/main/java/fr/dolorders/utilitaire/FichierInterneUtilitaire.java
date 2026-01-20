package fr.dolorders.utilitaire;

import android.content.Context;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

public final class FichierInterneUtilitaire {

    private FichierInterneUtilitaire() {
    }

    public static String lireFichier(Context context, String nomFichier) throws IOException {
        String contenu = "";

        try {
            FileInputStream flux = context.openFileInput(nomFichier);
            BufferedReader br = new BufferedReader(new InputStreamReader(flux));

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

    public static void ecrireFichier(Context context, String nomFichier, String contenu) throws IOException {
        FileOutputStream fichier = context.openFileOutput(nomFichier, Context.MODE_PRIVATE);
        fichier.write(contenu.getBytes());
        fichier.close();
    }
}