/*
 * Projet : HabitFlow
 * Fichier : StatsActivity.java
 * Description : Statistiques (F8) : taux de réalisation global et par habitude
 *               sur la période choisie (Spinner semaine / mois), tableau
 *               récapitulatif construit dans un TableLayout
 * Responsable(s) :
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.core.content.ContextCompat;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.HabitRepository;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.HabitUi;

import java.util.List;

/**
 * Reçoit le nom de l'utilisateur (getStringExtra) depuis MainActivity.
 */
public class StatsActivity extends BaseActivity {

    /** Durée (en jours) de chaque période, dans l'ordre de R.array.stats_periods. */
    private static final int[] PERIOD_DAYS = {7, 30};

    private static final int RATE_GOOD = 80;
    private static final int RATE_MEDIUM = 50;

    private TextView textGlobalRate;
    private ProgressBar progressGlobal;
    private TextView textGlobalDetail;
    private TextView textHabitsCount;
    private TextView textBestStreak;
    private TableLayout tableStats;
    private TextView textBestHabit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        setupToolbar(R.string.title_stats, true);

        String username = getIntent().getStringExtra(Extras.USERNAME);
        TextView textOwner = findViewById(R.id.text_owner);
        textOwner.setText(getString(R.string.format_stats_owner,
                TextUtils.isEmpty(username) ? getString(R.string.app_name) : username));

        textGlobalRate = findViewById(R.id.text_global_rate);
        progressGlobal = findViewById(R.id.progress_global);
        textGlobalDetail = findViewById(R.id.text_global_detail);
        textHabitsCount = findViewById(R.id.text_habits_count);
        textBestStreak = findViewById(R.id.text_best_streak);
        tableStats = findViewById(R.id.table_stats);
        textBestHabit = findViewById(R.id.text_best_habit);

        // Spinner de période alimenté par un ArrayAdapter
        Spinner spinnerPeriod = findViewById(R.id.spinner_period);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner,
                getResources().getStringArray(R.array.stats_periods));
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinnerPeriod.setAdapter(adapter);

        // OnItemSelectedListener : recalcul à chaque changement de période
        spinnerPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showStats(PERIOD_DAYS[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // rien à faire
            }
        });
    }

    /** Calcule et affiche les statistiques sur les {@code days} derniers jours. */
    private void showStats(int days) {
        List<Habit> habits = HabitRepository.getInstance().getAll();

        // On garde la ligne d'en-tête (index 0) et on supprime les anciennes lignes
        tableStats.removeViews(1, tableStats.getChildCount() - 1);

        int totalDone = 0;
        int totalPlanned = 0;
        int bestCurrentStreak = 0;
        Habit bestHabit = null;
        int bestRate = -1;

        for (Habit habit : habits) {
            int done = habit.countDoneDays(days);
            int planned = habit.countScheduledDays(days);
            int rate = HabitUi.percent(done, planned);
            totalDone += done;
            totalPlanned += planned;
            bestCurrentStreak = Math.max(bestCurrentStreak, habit.getCurrentStreak());
            if (planned > 0 && rate > bestRate) {
                bestRate = rate;
                bestHabit = habit;
            }
            tableStats.addView(createRow(habit.getName(), done, planned, rate));
        }

        int globalRate = HabitUi.percent(totalDone, totalPlanned);
        textGlobalRate.setText(getString(R.string.format_percent, globalRate));
        progressGlobal.setProgress(globalRate);
        textGlobalDetail.setText(getString(R.string.format_stats_global_detail, totalDone, totalPlanned));
        textHabitsCount.setText(String.valueOf(habits.size()));
        textBestStreak.setText(getString(R.string.format_days_count, bestCurrentStreak));

        if (bestHabit == null) {
            textBestHabit.setText(R.string.stats_empty);
        } else {
            textBestHabit.setText(getString(R.string.format_stats_best_habit, bestHabit.getName(), bestRate));
        }
    }

    /** Ligne du tableau : nom | fait | prévu | taux (coloré selon le résultat). */
    private TableRow createRow(String name, int done, int planned, int rate) {
        TableRow row = new TableRow(this);
        row.addView(createCell(name, Gravity.START | Gravity.CENTER_VERTICAL, R.color.text_primary));
        row.addView(createCell(String.valueOf(done), Gravity.CENTER, R.color.text_primary));
        row.addView(createCell(String.valueOf(planned), Gravity.CENTER, R.color.text_secondary));
        int color = rate >= RATE_GOOD ? R.color.primary : rate >= RATE_MEDIUM ? R.color.accent : R.color.error;
        TextView rateCell = createCell(getString(R.string.format_percent, rate), Gravity.CENTER, color);
        rateCell.setTypeface(rateCell.getTypeface(), android.graphics.Typeface.BOLD);
        row.addView(rateCell);
        return row;
    }

    private TextView createCell(String text, int gravity, @ColorRes int color) {
        TextView cell = new TextView(this);
        cell.setTextAppearance(R.style.HabitFlow_TableCell);
        int p = getResources().getDimensionPixelSize(R.dimen.space_s);
        cell.setPadding(p, p, p, p);
        cell.setGravity(gravity);
        cell.setTextColor(ContextCompat.getColor(this, color));
        cell.setText(text);
        return cell;
    }
}
