package app.blocharam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Petit bandeau de pub (cours d'arabe du Merkez al 'ouloum).
 * Il apparait 7 secondes toutes les minutes, UNIQUEMENT quand l'application est ouverte
 * a l'ecran. Des que l'application passe en arriere-plan, tout s'arrete.
 * Utilisation : Pub.start(this) dans onResume(), Pub.stop() dans onPause().
 */
public final class Pub {
    private static final String LIEN = "https://t.me/merkezalouloum";
    private static final long PREMIERE_FOIS_MS = 20_000L; // 1re apparition, 20 s apres l'ouverture
    private static final long ATTENTE_MS = 53_000L;       // 53 s sans pub + 7 s de pub = 1 minute
    private static final long DUREE_MS = 7_000L;          // la pub reste 7 secondes

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Activity act;
    private static View vue;

    private static final Runnable MONTRER = new Runnable() {
        @Override public void run() {
            if (act == null) return;
            afficher();
            H.postDelayed(CACHER, DUREE_MS);
        }
    };
    private static final Runnable CACHER = new Runnable() {
        @Override public void run() {
            retirer();
            if (act != null) H.postDelayed(MONTRER, ATTENTE_MS);
        }
    };

    private Pub() {}

    /** A appeler dans onResume() : l'application est ouverte a l'ecran. */
    public static void start(Activity a) {
        stop();
        act = a;
        H.postDelayed(MONTRER, PREMIERE_FOIS_MS);
    }

    /** A appeler dans onPause() : l'application n'est plus a l'ecran, plus aucune pub. */
    public static void stop() {
        H.removeCallbacks(MONTRER);
        H.removeCallbacks(CACHER);
        retirer();
        act = null;
    }

    private static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    private static void afficher() {
        final Activity a = act;
        if (a == null || a.isFinishing() || vue != null) return;
        try {
            LinearLayout b = new LinearLayout(a);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(Color.parseColor("#0F3D2E"));
            fond.setCornerRadius(dp(a, 14));
            fond.setStroke(dp(a, 1), Color.parseColor("#C9A24B"));
            b.setBackground(fond);

            TextView t1 = new TextView(a);
            t1.setText("Cours d'arabe en ligne");
            t1.setTextColor(Color.parseColor("#F3E3B0"));
            t1.setTextSize(15);
            t1.setTypeface(Typeface.DEFAULT_BOLD);
            b.addView(t1);

            TextView t2 = new TextView(a);
            t2.setText("Le Merkez du frère Housny Abou Sheyma, étudiant à l'Université islamique de Médine. Appuie ici pour voir ses cours ›");
            t2.setTextColor(Color.WHITE);
            t2.setTextSize(13);
            t2.setPadding(0, dp(a, 3), 0, 0);
            b.addView(t2);

            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(LIEN));
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        a.startActivity(i);
                    } catch (Exception ignore) { }
                }
            });

            FrameLayout cadre = new FrameLayout(a);
            cadre.setPadding(dp(a, 10), 0, dp(a, 10), dp(a, 10));
            cadre.addView(b, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            cadre.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets ins) {
                    v.setPadding(dp(a, 10), 0, dp(a, 10), dp(a, 10) + ins.getSystemWindowInsetBottom());
                    return ins;
                }
            });
            cadre.setElevation(dp(a, 12));

            a.addContentView(cadre, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
            vue = cadre;
        } catch (Exception e) {
            vue = null;
        }
    }

    private static void retirer() {
        View v = vue;
        vue = null;
        if (v != null && v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
    }
}
