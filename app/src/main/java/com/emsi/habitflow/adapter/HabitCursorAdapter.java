/*
 * Projet : HabitFlow
 * Fichier : HabitCursorAdapter.java
 * Description : SimpleCursorAdapter de la liste des habitudes (accueil) :
 *               colonnes du Cursor -> TextView de item_habit.xml (from / to),
 *               ViewBinder pour la mise en forme, bindView() pour la CheckBox
 *               « fait », l'icône, la série et le bouton « ⋮ »
 * Responsable(s) :
 * - CHAFIQ Oussama
 */
package com.emsi.habitflow.adapter;

import android.content.Context;
import android.database.Cursor;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.util.HabitUi;

/**
 * Le Cursor vient de {@link DatabaseHelper#afficherHabitudes} : il contient la
 * colonne {@code _id} exigée par l'adaptateur et la colonne calculée
 * {@code fait_aujourdhui}.
 * <ul>
 *   <li>{@code from} / {@code to} : nom, objectif et fréquence sont copiés dans
 *       les TextView par SimpleCursorAdapter ;</li>
 *   <li>{@link SimpleCursorAdapter.ViewBinder} : l'objectif (« 8 verres par
 *       jour ») et la fréquence (« Quotidienne · Rappel à 09:00 ») sont mis en
 *       forme au lieu d'afficher la valeur brute de la colonne ;</li>
 *   <li>{@link #bindView} : les vues qui ne sont pas des TextView liées à une
 *       colonne (CheckBox, icône, série, bouton « ⋮ », fond de la carte).</li>
 * </ul>
 * L'adaptateur possède son Cursor : l'activité ne le ferme jamais elle-même,
 * elle le remplace avec changeCursor() (qui ferme l'ancien).
 */
public class HabitCursorAdapter extends SimpleCursorAdapter {

    /** Actions de la ligne transmises à l'activité (on transmet des valeurs, jamais le Cursor). */
    public interface Listener {
        /** La CheckBox « fait » a été cochée / décochée. */
        void onDoneChanged(long habitId, String habitName, boolean done);

        /** Le bouton « ⋮ » a été cliqué : l'activité ouvre le PopupMenu. */
        void onMoreClicked(long habitId, String habitName, boolean doneToday, View anchor);
    }

    /** Colonnes du Cursor ... */
    private static final String[] FROM = {
            DatabaseHelper.COL_NOM,
            DatabaseHelper.COL_OBJECTIF_VALEUR,
            DatabaseHelper.COL_FREQUENCE
    };
    /** ... affichées dans ces TextView de item_habit.xml (même ordre). */
    private static final int[] TO = {
            R.id.text_name,
            R.id.text_target,
            R.id.text_details
    };

    private final Listener listener;
    private final DatabaseHelper db;

    public HabitCursorAdapter(Context context, Cursor cursor, Listener listener) {
        // flags = 0 : pas de ré-interrogation automatique, on rafraîchit avec changeCursor()
        super(context, R.layout.item_habit, cursor, FROM, TO, 0);
        this.listener = listener;
        this.db = DatabaseHelper.getInstance(context);
        setViewBinder(new HabitViewBinder(context));
    }

    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        // 1) from / to (+ ViewBinder) : nom, objectif, fréquence
        super.bindView(view, context, cursor);

        // 2) Valeurs de la ligne courante, copiées AVANT de créer les écouteurs :
        //    le Cursor se déplacera ensuite sur d'autres lignes.
        Habit habit = DatabaseHelper.lireHabitude(cursor);
        long habitId = habit.getId();
        String habitName = habit.getName();
        boolean doneToday = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_FAIT_AUJOURDHUI)) == 1;

        view.setBackgroundResource(doneToday ? R.drawable.bg_card_done : R.drawable.bg_card);
        ImageView imageCategory = view.findViewById(R.id.image_category);
        imageCategory.setImageResource(HabitUi.categoryIcon(habit));

        // Série actuelle calculée depuis la table realisation
        // TODO multithreading : exécuter hors du thread UI
        TextView textStreak = view.findViewById(R.id.text_streak);
        textStreak.setText(String.valueOf(db.calculerSerieActuelle(habit)));

        // Vue recyclée : on retire l'ancien écouteur AVANT setChecked(), sinon
        // l'écouteur de la ligne précédente serait déclenché pour cette habitude.
        CheckBox checkDone = view.findViewById(R.id.check_done);
        checkDone.setOnCheckedChangeListener(null);
        checkDone.setChecked(doneToday);
        checkDone.setOnCheckedChangeListener((button, isChecked) ->
                listener.onDoneChanged(habitId, habitName, isChecked));

        // ImageButton se rend focusable dans son constructeur (après lecture du XML) :
        // android:focusable="false" est ignoré, on le retire donc ici. Sinon le
        // bouton capte le focus et les clics sur la ligne (OnItemClickListener) sont perdus.
        View buttonMore = view.findViewById(R.id.button_more);
        buttonMore.setFocusable(false);
        buttonMore.setOnClickListener(v -> listener.onMoreClicked(habitId, habitName, doneToday, v));
    }

    /**
     * ViewBinder : appelé pour chaque couple (colonne, vue) de from / to.
     * Renvoie true si la vue a été remplie ici, false pour laisser
     * SimpleCursorAdapter faire un simple setText() de la valeur.
     */
    private static final class HabitViewBinder implements SimpleCursorAdapter.ViewBinder {

        private final Context context;

        HabitViewBinder(Context context) {
            this.context = context;
        }

        @Override
        public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
            String column = cursor.getColumnName(columnIndex);
            if (DatabaseHelper.COL_OBJECTIF_VALEUR.equals(column)) {
                // « 8 » + « VERRES » -> « 8 verres par jour »
                ((TextView) view).setText(HabitUi.targetLabel(context, DatabaseHelper.lireHabitude(cursor)));
                return true;
            }
            if (DatabaseHelper.COL_FREQUENCE.equals(column)) {
                // « DAILY » -> « Quotidienne · Rappel à 09:00 » (ou « Pas prévue aujourd'hui »)
                Habit habit = DatabaseHelper.lireHabitude(cursor);
                String second = habit.isScheduledToday()
                        ? HabitUi.reminderLabel(context, habit)
                        : context.getString(R.string.habit_not_today);
                ((TextView) view).setText(context.getString(R.string.format_category_frequency,
                        HabitUi.frequencyLabel(context, habit), second));
                return true;
            }
            return false; // colonne « nom » : affichage par défaut
        }
    }
}
