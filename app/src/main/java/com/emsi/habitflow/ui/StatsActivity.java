/*
 * Projet : HabitFlow
 * Fichier : StatsActivity.java
 * Description : Statistiques (F8) calculées depuis la base SQLite : taux de
 *               réalisation global et par habitude sur la période choisie
 *               (Spinner semaine / mois), meilleure et pire habitude, tableau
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
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.HabitStats;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.ProgressCalculator;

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
    private TextView textWorstHabit;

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
        textWorstHabit = findViewById(R.id.text_worst_habit);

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

    /** Lit les statistiques de la base et les affiche pour les {@code days} derniers jours. */
    private void showStats(int days) {
        // COUNT + GROUP BY sur la période, voir DatabaseHelper.calculerStatistiques()
        // TODO multithreading : exécuter hors du thread UI
        List<HabitStats> stats = DatabaseHelper.getInstance(this)
                .calculerStatistiques(SessionManager.getUtilisateurId(this), days);

        // On garde la ligne d'en-tête (index 0) et on supprime les anciennes lignes
        tableStats.removeViews(1, tableStats.getChildCount() - 1);

        int totalDone = 0;
        int totalPlanned = 0;
        int bestCurrentStreak = 0;
        HabitStats best = null;
        HabitStats worst = null;

        for (HabitStats habit : stats) {
            totalDone += habit.getDone();
            totalPlanned += habit.getPlanned();
            bestCurrentStreak = Math.max(bestCurrentStreak, habit.getCurrentStreak());
            if (habit.getPlanned() > 0) {
                if (best == null || habit.getRate() > best.getRate()) {
                    best = habit;
                }
                if (worst == null || habit.getRate() < worst.getRate()) {
                    worst = habit;
                }
            }
            tableStats.addView(createRow(habit.getName(), habit.getDone(), habit.getPlanned(), habit.getRate()));
        }

        int globalRate = ProgressCalculator.calculerTaux(totalDone, totalPlanned);
        textGlobalRate.setText(getString(R.string.format_percent, globalRate));
        progressGlobal.setProgress(globalRate);
        textGlobalDetail.setText(getString(R.string.format_stats_global_detail, totalDone, totalPlanned));
        textHabitsCount.setText(String.valueOf(stats.size()));
        textBestStreak.setText(getString(R.string.format_days_count, bestCurrentStreak));

        if (best == null) {
            textBestHabit.setText(R.string.stats_empty);
            textWorstHabit.setVisibility(View.GONE);
        } else {
            textBestHabit.setText(getString(R.string.format_stats_best_habit, best.getName(), best.getRate()));
            // La pire habitude n'a de sens que s'il y en a au moins deux à comparer
            boolean showWorst = worst != best;
            textWorstHabit.setVisibility(showWorst ? View.VISIBLE : View.GONE);
            if (showWorst) {
                textWorstHabit.setText(getString(R.string.format_stats_worst_habit, worst.getName(), worst.getRate()));
            }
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
