package fr.dolorders.utilitaire;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class AideUtilitaire {

    // Nom exact de ton fichier dans assets
    private static final String NOM_FICHIER = "manuel.pdf";

    /**
     * Méthode statique pour ouvrir le manuel directement à la bonne page
     * @param context : l'activité en cours (ex: StockActivity.this)
     * @param numeroPage : la page souhaitée (1 pour le début)
     */
    public static void ouvrirManuel(Context context, int numeroPage) {
        // 1. Copier le fichier (si nécessaire)
        File pdfFile = copierVersCache(context);

        if (pdfFile == null) {
            Toast.makeText(context, "Erreur lors de la copie du manuel", Toast.LENGTH_SHORT).show();
            return;
        }

        // 2. Créer l'URI sécurisée
        Uri uri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".provider",
                pdfFile
        );

        // 3. Préparer l'ouverture externe
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        // --- TENTATIVES POUR FORCER LA PAGE ---
        // On essaie plusieurs mots-clés connus par différentes applis PDF
        intent.putExtra("page", numeroPage);       // Adobe Reader
        intent.putExtra("page_number", numeroPage);// D'autres lecteurs
        intent.putExtra("OpenActions", "page=" + numeroPage); // Autre standard
        // ---------------------------------------

        // 4. Lancer
        try {
            context.startActivity(Intent.createChooser(intent, "Consulter le manuel"));
        } catch (Exception e) {
            Toast.makeText(context, "Aucune application PDF trouvée", Toast.LENGTH_SHORT).show();
        }
    }

    // Ta méthode de copie, rendue privée car elle ne sert qu'à l'intérieur de cette classe
    private static File copierVersCache(Context context) {
        File file = new File(context.getCacheDir(), NOM_FICHIER);

        // On écrase le fichier à chaque fois pour être sûr d'avoir la dernière version du manuel
        // (La copie est très rapide, ça ne ralentira pas l'appli)
        try (InputStream input = context.getAssets().open(NOM_FICHIER);
             OutputStream output = new FileOutputStream(file)) {

            byte[] buffer = new byte[1024]; // Tu peux mettre 4096 ou 8192 pour aller un peu plus vite
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.flush();
            // Pas besoin de close(), le "try" s'en charge tout seul

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
        return file;
    }
}