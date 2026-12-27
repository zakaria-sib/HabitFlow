/*
 * Projet : HabitFlow
 * Fichier : HabitDetailActivity.java
 * Description : Détail et suivi de progression d'une habitude (F7), lus dans
 *               SQLite : objectif, séries et historique des 7 derniers jours
 *               calculés depuis la table realisation, « fait aujourd'hui »
 *               (insert / delete), modification et suppression confirmée par
 *               AlertDialog (supprimerHabitude)
 * Responsable(s) :
 * - ELJAATI Yahya
 */
package com.emsi.habitflow.ui;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.HabitUi;
import com.emsi.habitflow.util.ProgressCalculator;

import java.util.Calendar;
import java.util.Set;

/**
 * Reçoit l'identifiant (getLongExtra) et le nom (getStringExtra) de l'habitude.
 * Les données sont relues dans la base dans onResume() pour refléter une
 * modification faite dans AddHabitActivity.
 */
public class HabitDetailActivity extends BaseActivity {

    /** Nombre de jours affichés dans l'historique. */
    private static final int HISTORY_SHOWN = 7;

    private DatabaseHelper db;
    private long userId;
    private long habitId;
    private Habit habit;
    /** Dates (yyyy-MM-dd) des réalisations de l'habitude, relues à chaque affichage. */
    private Set<String> doneDates;

    private ImageView imageCategory;
    private TextView textName;
    private TextView textCategory;
    private TextView textTarget;
    private TextView textReminder;
    private TextView textStartDate;
    private TextView textCurrentStreak;
    private TextView textBestStreak;
    private TextView textStreakGoal;
    private ProgressBar progressStreak;
    private TextView textStreakProgress;
    private CheckBox checkDoneToday;
    private TableRow rowLetters;
    private TableRow rowDots;
    private TableRow rowDates;
    private TextView textWeekSummary;

    /** « Réalisée aujourd'hui » : cocher -> INSERT dans realisation, décocher -> DELETE. */
    private final CompoundButton.OnCheckedChangeListener doneListener = (button, isChecked) -> {
        // TODO multithreading : exécuter hors du thread UI
        String today = DateUtils.todayDb();
        boolean success = isChecked
                ? db.ajouterRealisation(habitId, today) != -1
                : db.supprimerRealisation(habitId, today) > 0;
        if (success) {
            Toast.makeText(this, getString(isChecked ? R.string.toast_marked_done : R.string.toast_marked_undone,
                    habit.getName()), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.error_db_write, Toast.LENGTH_SHORT).show();
        }
        bindHabit(); // séries et historique recalculés depuis la base
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_detail);

        // Données reçues de MainActivity : identifiant et nom
        habitId = getIntent().getLongExtra(Extras.HABIT_ID, -1);
        db = DatabaseHelper.getInstance(this);
        userId = SessionManager.getUtilisateurId(this);
        String habitName = getIntent().getStringExtra(Extras.HABIT_NAME);
        setupToolbar(habitName != null ? habitName : getString(R.string.app_name), true);

        imageCategory = findViewById(R.id.image_category);
        textName = findViewById(R.id.text_name);
        textCategory = findViewById(R.id.text_category);
        textTarget = findViewById(R.id.text_target);
        textReminder = findViewById(R.id.text_reminder);
        textStartDate = findViewById(R.id.text_start_date);
        textCurrentStreak = findViewById(R.id.text_current_streak);
        textBestStreak = findViewById(R.id.text_best_streak);
        textStreakGoal = findViewById(R.id.text_streak_goal);
        progressStreak = findViewById(R.id.progress_streak);
        textStreakProgress = findViewById(R.id.text_streak_progress);
        checkDoneToday = findViewById(R.id.check_done_today);
        rowLetters = findViewById(R.id.row_history_letters);
        rowDots = findViewById(R.id.row_history_dots);
        rowDates = findViewById(R.id.row_history_dates);
        textWeekSummary = findViewById(R.id.text_week_summary);

        // Navigation : Détail -> AddHabitActivity en mode « modification » + identifiant
        findViewById(R.id.button_edit).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddHabitActivity.class);
            intent.putExtra(Extras.MODE, Extras.MODE_EDIT);
            intent.putExtra(Extras.HABIT_ID, habitId);
            startActivity(intent);
        });

        findViewById(R.id.button_delete).setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Lecture par identifiant : l'habitude a pu être modifiée dans le formulaire
        // TODO multithreading : exécuter hors du thread UI
        habit = db.trouverHabitude(habitId, userId);
        if (habit == null) {
            Toast.makeText(this, R.string.error_habit_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bindHabit();
    }

    /** Affiche toutes les informations de l'habitude. */
    private void bindHabit() {
        // TODO multithreading : exécuter hors du thread UI
        doneDates = db.lireDatesRealisees(habitId);
        Calendar today = Calendar.getInstance();

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(habit.getName());
        }
        imageCategory.setImageResource(HabitUi.categoryIcon(habit));
        textName.setText(habit.getName());
        textCategory.setText(getString(R.string.format_category_frequency,
                HabitUi.categoryLabel(this, habit), HabitUi.frequencyLabel(this, habit)));
        textTarget.setText(HabitUi.targetLabel(this, habit));
        textReminder.setText(HabitUi.reminderLabel(this, habit));
        textStartDate.setText(getString(R.string.format_started_on,
                DateUtils.formatShortDate(habit.getStartDate())));

        // Séries calculées à partir de la table realisation
        int current = ProgressCalculator.calculerSerieActuelle(habit, doneDates, today);
        textCurrentStreak.setText(String.valueOf(current));
        textBestStreak.setText(String.valueOf(ProgressCalculator.calculerMeilleureSerie(habit, doneDates, today)));
        textStreakGoal.setText(String.valueOf(habit.getStreakGoal()));

        int goal = habit.getStreakGoal();
        progressStreak.setMax(goal);
        progressStreak.setProgress(Math.min(current, goal));
        textStreakProgress.setText(getString(R.string.format_streak_progress,
                current, goal, Math.min(100, HabitUi.percent(current, goal))));

        // On retire l'écouteur avant setChecked() pour ne pas déclencher d'enregistrement
        checkDoneToday.setOnCheckedChangeListener(null);
        checkDoneToday.setChecked(doneDates.contains(DateUtils.toDbDate(today)));
        checkDoneToday.setOnCheckedChangeListener(doneListener);

        bindHistory(today);
    }

    /** Remplit le TableLayout : lettres des jours, pastilles d'état, numéros des jours. */
    private void bindHistory(Calendar today) {
        rowLetters.removeAllViews();
        rowDots.removeAllViews();
        rowDates.removeAllViews();
        String[] letters = getResources().getStringArray(R.array.day_letters);
        int dotSize = getResources().getDimensionPixelSize(R.dimen.day_dot);
        int padding = getResources().getDimensionPixelSize(R.dimen.space_s);

        for (int daysAgo = HISTORY_SHOWN - 1; daysAgo >= 0; daysAgo--) {
            Calendar day = DateUtils.daysAgo(daysAgo);
            boolean isToday = daysAgo == 0;

            TextView letter = createCell(letters[Habit.dayIndexOf(day)], true);
            rowLetters.addView(letter);

            // La colonne (stretchColumns) impose sa largeur à la cellule : la pastille
            // est centrée dans un FrameLayout pour rester ronde (dotSize x dotSize).
            FrameLayout cell = new FrameLayout(this);
            cell.setLayoutParams(new TableRow.LayoutParams(
                    TableRow.LayoutParams.MATCH_PARENT, TableRow.LayoutParams.WRAP_CONTENT));
            ImageView dot = new ImageView(this);
            dot.setLayoutParams(new FrameLayout.LayoutParams(dotSize, dotSize, Gravity.CENTER));
            dot.setPadding(padding, padding, padding, padding);
            cell.addView(dot);
            String dayLabel = DateUtils.formatShortDate(day.getTimeInMillis());
            if (!habit.isScheduledOn(day)) {
                dot.setBackgroundResource(R.drawable.bg_day_off);
                dot.setContentDescription(getString(R.string.cd_day_off, dayLabel));
            } else if (doneDates.contains(DateUtils.toDbDate(day))) {
                dot.setBackgroundResource(R.drawable.bg_day_done);
                dot.setImageResource(R.drawable.ic_check);
                dot.setContentDescription(getString(R.string.cd_day_done, dayLabel));
            } else {
                dot.setBackgroundResource(R.drawable.bg_day_missed);
                dot.setContentDescription(getString(R.string.cd_day_missed, dayLabel));
            }
            rowDots.addView(cell);

            String dateText = isToday ? getString(R.string.detail_today_short)
                    : String.valueOf(day.get(Calendar.DAY_OF_MONTH));
            TextView date = createCell(dateText, false);
            if (isToday) {
                date.setTextColor(ContextCompat.getColor(this, R.color.accent));
            }
            rowDates.addView(date);
        }

        int scheduled = ProgressCalculator.compterJoursPrevus(habit, today, HISTORY_SHOWN);
        int done = ProgressCalculator.compterJoursFaits(habit, doneDates, today, HISTORY_SHOWN);
        textWeekSummary.setText(getString(R.string.format_week_summary,
                done, scheduled, ProgressCalculator.calculerTaux(done, scheduled)));
    }

    private TextView createCell(String text, boolean header) {
        TextView cell = new TextView(this);
        cell.setText(text);
        cell.setGravity(Gravity.CENTER);
        cell.setTextAppearance(header ? R.style.HabitFlow_TableCell_Header : R.style.HabitFlow_TableCell);
        int p = getResources().getDimensionPixelSize(R.dimen.space_xs);
        cell.setPadding(p, p, p, p);
        return cell;
    }

    /** AlertDialog : confirmation de la suppression. */
    private void confirmDelete() {
        Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_delete);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(ContextCompat.getColor(this, R.color.error));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, habit.getName()))
                .setIcon(icon)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    // DELETE : les réalisations suivent grâce à ON DELETE CASCADE
                    // TODO multithreading : exécuter hors du thread UI
                    int rows = db.supprimerHabitude(habitId, userId);
                    if (rows > 0) {
                        Toast.makeText(this, getString(R.string.toast_habit_deleted, habit.getName()),
                                Toast.LENGTH_SHORT).show();
                        finish(); // retour à l'accueil, qui se recharge dans onResume()
                    } else {
                        Toast.makeText(this, R.string.error_delete_failed, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
