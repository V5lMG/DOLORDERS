/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * NotificationService.java
 */
package fr.dolorders.modele.service;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import fr.dolorders.R;

public class NotificationService {

    private final Context context;
    private AlertDialog dialog;
    
    private ImageView iconClients, iconArticles;
    private ProgressBar hBarClients, hBarArticles;
    private TextView textClients, textArticles;
    private Button btnOk;

    private int tachesTerminees = 0;
    private Runnable onFermetureListener;

    public NotificationService(Context context) {
        this.context = context;
    }

    /**
     * Lance la pop-up basée sur le layout XML dialog_synchronisation.xml
     */
    public void demarrerMultiSynchronisation(Runnable onFermeture) {
        this.onFermetureListener = onFermeture;
        this.tachesTerminees = 0;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setCancelable(false);

        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.dialog_synchronisation, null);

        iconClients = view.findViewById(R.id.img_icon_clients);
        textClients = view.findViewById(R.id.tv_status_clients);
        hBarClients = view.findViewById(R.id.pb_clients);

        iconArticles = view.findViewById(R.id.img_icon_articles);
        textArticles = view.findViewById(R.id.tv_status_articles);
        hBarArticles = view.findViewById(R.id.pb_articles);

        btnOk = view.findViewById(R.id.btn_terminer_sync);

        btnOk.setOnClickListener(v -> {
            if (dialog != null) dialog.dismiss();
            if (onFermetureListener != null) onFermetureListener.run();
        });

        builder.setView(view);
        dialog = builder.create();
        dialog.show();
    }

    public void setClientsTermine(boolean succes, String message) {
        ligneMiseAJour(iconClients, textClients, hBarClients, succes, message);
        verifierFinSynchronisation();
    }

    public void setArticlesTermine(boolean succes, String message) {
        ligneMiseAJour(iconArticles, textArticles, hBarArticles, succes, message);
        verifierFinSynchronisation();
    }

    private void ligneMiseAJour(ImageView icon, TextView tv, ProgressBar pbHoriz, boolean succes, String msg) {
        if (dialog == null || !dialog.isShowing()) return;

        pbHoriz.setVisibility(View.GONE);

        if (succes) {
            icon.setImageResource(android.R.drawable.btn_star_big_on);
            icon.setColorFilter(Color.parseColor("#2E7D32")); // Vert
            tv.setText(msg);
            tv.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            icon.setImageResource(android.R.drawable.ic_delete);
            icon.setColorFilter(Color.RED);
            tv.setText(msg);
            tv.setTextColor(Color.RED);
        }
    }

    private void verifierFinSynchronisation() {
        tachesTerminees++;
        if (tachesTerminees >= 2) {
            if (btnOk != null) {
                btnOk.setVisibility(View.VISIBLE);
            }
        }
    }

    public void afficherMessageErreur(String titre, String message) {
        if (dialog != null && dialog.isShowing()) dialog.dismiss();
        new AlertDialog.Builder(context)
            .setTitle(titre)
            .setMessage(message)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setPositiveButton("Compris", (d, i) -> d.dismiss())
            .show();
    }
}