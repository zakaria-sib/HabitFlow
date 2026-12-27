/*
 * Projet : HabitFlow
 * Fichier : BaseActivity.java
 * Description : Activité de base commune : affichage bord à bord, Toolbar
 *               avec titre et flèche de retour, gestion des marges système
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.ui;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.emsi.habitflow.R;

/**
 * Factorise le code répété dans toutes les activités pour garder celles-ci
 * centrées sur leur fonctionnalité.
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Barres système transparentes : icônes claires sur la Toolbar verte
        int transparent = ContextCompat.getColor(this, R.color.transparent);
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(transparent),
                SystemBarStyle.light(transparent, ContextCompat.getColor(this, R.color.nav_bar_scrim)));
    }

    /**
     * Installe la Toolbar du layout (include view_toolbar) comme ActionBar.
     *
     * @param title    titre de l'écran (ressource)
     * @param showBack affiche la flèche de retour
     */
    protected void setupToolbar(@StringRes int title, boolean showBack) {
        setupToolbar(getString(title), showBack);
    }

    /** Variante avec un titre dynamique (ex. nom de l'habitude reçu en extra). */
    protected void setupToolbar(CharSequence title, boolean showBack) {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(title);
            actionBar.setDisplayHomeAsUpEnabled(showBack);
            if (showBack) {
                actionBar.setHomeActionContentDescription(R.string.action_back);
            }
        }
        applySystemBarInsets(findViewById(R.id.root), findViewById(R.id.app_bar));
    }

    /**
     * Décale le contenu pour qu'il ne passe pas sous la barre d'état, la barre
     * de navigation ou le clavier.
     *
     * @param root   vue racine (reçoit les marges gauche, droite et bas)
     * @param topBar vue qui reçoit la marge du haut (barre verte), ou null pour la racine
     */
    protected void applySystemBarInsets(View root, @Nullable View topBar) {
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        final View topTarget = topBar != null ? topBar : root;
        final int barTop = topTarget.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(left + bars.left, top, right + bars.right, bottom + bars.bottom);
            topTarget.setPadding(topTarget.getPaddingLeft(), barTop + bars.top,
                    topTarget.getPaddingRight(), topTarget.getPaddingBottom());
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Flèche de la Toolbar : même comportement que le bouton retour du téléphone. */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
