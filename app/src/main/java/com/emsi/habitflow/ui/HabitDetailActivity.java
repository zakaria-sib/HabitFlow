/*
 * Projet : HabitFlow
 * Fichier : HabitDetailActivity.java
 * Description : Détail et suivi de progression d'une habitude (F7) : objectif,
 *               séries, barre de progression, historique des 7 derniers jours,
 *               modification et suppression confirmée par AlertDialog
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
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.HabitRepository;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.HabitUi;

import java.util.Calendar;

/**
 * Reçoit l'identifiant (getIntExtra) et le nom (getStringExtra) de l'habitude.
 * Les données sont rechargées dans onResume() pour refléter une modification
 * faite dans AddHabitActivity.
 */
public class HabitDetailActivity extends BaseActivity {

    /** Nombre de jours affichés dans l'historique. */
    private static final int HISTORY_SHOWN = 7;

    private int habitId;
    private Habit habit;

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

    private final CompoundButton.OnCheckedChangeListener doneListener = (button, isChecked) -> {
        HabitRepository.getInstance().setDoneToday(habitId, isChecked);
        bindHabit();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_detail);

        // Données reçues de MainActivity : identifiant et nom
        habitId = getIntent().getIntExtra(Extras.HABIT_ID, -1);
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
        // Rechargement : l'habitude a pu être modifiée dans le formulaire
        habit = HabitRepository.getInstance().getById(habitId);
        if (habit == null) {
            Toast.makeText(this, R.string.error_habit_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bindHabit();
    }

    /** Affiche toutes les informations de l'habitude. */
    private void bindHabit() {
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

        int current = habit.getCurrentStreak();
        textCurrentStreak.setText(String.valueOf(current));
        textBestStreak.setText(String.valueOf(habit.getBestStreak()));
        textStreakGoal.setText(String.valueOf(habit.getStreakGoal()));

        int goal = habit.getStreakGoal();
        progressStreak.setMax(goal);
        progressStreak.setProgress(Math.min(current, goal));
        textStreakProgress.setText(getString(R.string.format_streak_progress,
                current, goal, Math.min(100, HabitUi.percent(current, goal))));

        // On retire l'écouteur avant setChecked() pour ne pas déclencher d'enregistrement
        checkDoneToday.setOnCheckedChangeListener(null);
        checkDoneToday.setChecked(habit.isDoneToday());
        checkDoneToday.setOnCheckedChangeListener(doneListener);

        bindHistory();
    }

    /** Remplit le TableLayout : lettres des jours, pastilles d'état, numéros des jours. */
    private void bindHistory() {
        rowLetters.removeAllViews();
        rowDots.removeAllViews();
        rowDates.removeAllViews();
        String[] letters = getResources().getStringArray(R.array.day_letters);
        int dotSize = getResources().getDimensionPixelSize(R.dimen.day_dot);
        int padding = getResources().getDimensionPixelSize(R.dimen.space_s);

        for (int i = Habit.HISTORY_DAYS - HISTORY_SHOWN; i < Habit.HISTORY_DAYS; i++) {
            Calendar day = Habit.dateOfHistoryIndex(i);
            boolean isToday = i == Habit.HISTORY_DAYS - 1;

            TextView letter = createCell(letters[Habit.dayIndexOf(day)], true);
            rowLetters.addView(letter);

            ImageView dot = new ImageView(this);
            TableRow.LayoutParams dotParams = new TableRow.LayoutParams(dotSize, dotSize);
            dotParams.gravity = Gravity.CENTER_HORIZONTAL;
            dot.setLayoutParams(dotParams);
            dot.setPadding(padding, padding, padding, padding);
            String dayLabel = DateUtils.formatShortDate(day.getTimeInMillis());
            if (!habit.isScheduledAtHistoryIndex(i)) {
                dot.setBackgroundResource(R.drawable.bg_day_off);
                dot.setContentDescription(getString(R.string.cd_day_off, dayLabel));
            } else if (habit.isDoneAtHistoryIndex(i)) {
                dot.setBackgroundResource(R.drawable.bg_day_done);
                dot.setImageResource(R.drawable.ic_check);
                dot.setContentDescription(getString(R.string.cd_day_done, dayLabel));
            } else {
                dot.setBackgroundResource(R.drawable.bg_day_missed);
                dot.setContentDescription(getString(R.string.cd_day_missed, dayLabel));
            }
            rowDots.addView(dot);

            String dateText = isToday ? getString(R.string.detail_today_short)
                    : String.valueOf(day.get(Calendar.DAY_OF_MONTH));
            TextView date = createCell(dateText, false);
            if (isToday) {
                date.setTextColor(ContextCompat.getColor(this, R.color.accent));
            }
            rowDates.addView(date);
        }

        int scheduled = habit.countScheduledDays(HISTORY_SHOWN);
        int done = habit.countDoneDays(HISTORY_SHOWN);
        textWeekSummary.setText(getString(R.string.format_week_summary,
                done, scheduled, HabitUi.percent(done, scheduled)));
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
                    HabitRepository.getInstance().delete(habitId);
                    Toast.makeText(this, getString(R.string.toast_habit_deleted, habit.getName()),
                            Toast.LENGTH_SHORT).show();
                    finish(); // retour à l'accueil, qui se recharge dans onResume()
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
