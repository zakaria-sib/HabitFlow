/*
 * Projet : HabitFlow
 * Fichier : MainActivity.java
 * Description : Interface d'accueil (F3) : tableau de bord du jour avec la
 *               liste des habitudes (ListView + ArrayAdapter), la progression,
 *               l'Options Menu et le PopupMenu de chaque habitude
 * Responsable(s) :
 * - NOM Prénom
 */
package com.emsi.habitflow.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.emsi.habitflow.R;
import com.emsi.habitflow.adapter.HabitAdapter;
import com.emsi.habitflow.data.HabitRepository;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.HabitUi;

import java.util.ArrayList;
import java.util.List;

/**
 * Navigation au départ de l'accueil :
 * <ul>
 *   <li>« + » ou action « Ajouter » -> AddHabitActivity (mode ajout)</li>
 *   <li>clic sur une habitude -> HabitDetailActivity (identifiant + nom)</li>
 *   <li>appui long / « ⋮ » -> PopupMenu -> « Modifier » -> AddHabitActivity (mode modification + identifiant)</li>
 *   <li>menu « Statistiques » -> StatsActivity (nom de l'utilisateur)</li>
 *   <li>menu « Profil » -> ProfileActivity (nom et e-mail de l'utilisateur)</li>
 * </ul>
 */
public class MainActivity extends BaseActivity implements HabitAdapter.Listener {

    private final HabitRepository repository = HabitRepository.getInstance();
    /** Collection affichée par la ListView (copie du dépôt, rechargée à chaque modification). */
    private final List<Habit> habits = new ArrayList<>();
    private HabitAdapter adapter;

    private String username;
    private User currentUser;
    private TextView textProgress;
    private TextView textProgressPercent;
    private TextView textEncouragement;
    private ProgressBar progressDay;

    /** Formulaire d'habitude : on récupère le résumé renvoyé par setResult(). */
    private final ActivityResultLauncher<Intent> habitFormLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() != RESULT_OK || data == null) {
                    return; // « Annuler » : rien à faire
                }
                String name = data.getStringExtra(Extras.HABIT_NAME);
                String category = data.getStringExtra(Extras.HABIT_CATEGORY);
                int target = data.getIntExtra(Extras.HABIT_TARGET, 0);
                String reminder = data.getStringExtra(Extras.HABIT_REMINDER);
                boolean edited = Extras.MODE_EDIT.equals(data.getStringExtra(Extras.MODE));

                String message = getString(edited ? R.string.toast_habit_updated : R.string.toast_habit_added,
                        name, category, target);
                if (!TextUtils.isEmpty(reminder)) {
                    message = getString(R.string.format_category_frequency, message,
                            getString(R.string.toast_reminder_suffix, reminder));
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                refreshList();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sécurité : aucune session (SharedPreferences) ou compte introuvable -> Login
        // TODO multithreading : exécuter hors du thread UI
        currentUser = DatabaseHelper.getInstance(this).trouverUtilisateurParId(SessionManager.getUtilisateurId(this));
        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        setupToolbar(R.string.title_main, false);

        // Donnée reçue du Login : nom de l'utilisateur
        username = getIntent().getStringExtra(Extras.USERNAME);
        if (TextUtils.isEmpty(username)) {
            username = currentUser.getName();
        }

        TextView textGreeting = findViewById(R.id.text_greeting);
        TextView textDate = findViewById(R.id.text_date);
        textGreeting.setText(getString(R.string.format_greeting, username));
        textDate.setText(DateUtils.formatFullDate(System.currentTimeMillis()));
        textProgress = findViewById(R.id.text_progress);
        textProgressPercent = findViewById(R.id.text_progress_percent);
        textEncouragement = findViewById(R.id.text_encouragement);
        progressDay = findViewById(R.id.progress_day);

        // ListView + ArrayAdapter personnalisé
        ListView listHabits = findViewById(R.id.list_habits);
        adapter = new HabitAdapter(this, habits, this);
        listHabits.setAdapter(adapter);
        listHabits.setEmptyView(findViewById(R.id.text_empty));

        // OnItemClickListener : sélection d'une habitude -> affichage de son détail
        listHabits.setOnItemClickListener((parent, view, position, id) ->
                openDetail(adapter.getItem(position)));

        // OnItemLongClickListener : appui long -> PopupMenu de la ligne
        listHabits.setOnItemLongClickListener((parent, view, position, id) -> {
            Habit habit = adapter.getItem(position);
            if (habit != null) {
                showHabitPopup(habit, view.findViewById(R.id.button_more));
            }
            return true;
        });

        findViewById(R.id.fab_add).setOnClickListener(v -> openAddHabit());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Rechargement : une habitude a pu être modifiée / supprimée dans un autre écran
        refreshList();
    }

    /** Recharge la collection depuis le dépôt et rafraîchit la ListView. */
    private void refreshList() {
        habits.clear();
        habits.addAll(repository.getAll());
        adapter.notifyDataSetChanged();
        updateDayProgress();
    }

    /** Progression du jour, ex. « 3 / 6 habitudes réalisées ». */
    private void updateDayProgress() {
        int total = repository.count();
        int done = repository.countDoneToday();
        int percent = HabitUi.percent(done, total);
        textProgress.setText(getString(R.string.format_day_progress, done, total));
        textProgressPercent.setText(getString(R.string.format_percent, percent));
        progressDay.setMax(100);
        progressDay.setProgress(percent);
        textEncouragement.setText(total > 0 && done == total
                ? R.string.day_progress_perfect : R.string.day_progress_encourage);
    }

    // ---------------------------------------------------------------------
    // Actions de la ligne (HabitAdapter.Listener)
    // ---------------------------------------------------------------------

    @Override
    public void onDoneChanged(Habit habit, boolean done) {
        repository.setDoneToday(habit.getId(), done);
        adapter.notifyDataSetChanged(); // fond de la carte et série mis à jour
        updateDayProgress();
    }

    @Override
    public void onMoreClicked(Habit habit, View anchor) {
        showHabitPopup(habit, anchor);
    }

    /** PopupMenu associé au bouton « ⋮ » : Marquer fait / Modifier / Supprimer. */
    private void showHabitPopup(Habit habit, View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_habit_popup, popup.getMenu());
        popup.getMenu().findItem(R.id.popup_mark_done).setTitle(
                habit.isDoneToday() ? R.string.action_mark_undone : R.string.action_mark_done);
        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.popup_mark_done) {
                onDoneChanged(habit, !habit.isDoneToday());
                return true;
            } else if (itemId == R.id.popup_edit) {
                openEditHabit(habit);
                return true;
            } else if (itemId == R.id.popup_delete) {
                confirmDelete(habit);
                return true;
            }
            return false;
        });
        popup.show();
    }

    /** AlertDialog : confirmation de la suppression. */
    private void confirmDelete(Habit habit) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, habit.getName()))
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    repository.delete(habit.getId());
                    refreshList();
                    Toast.makeText(this, getString(R.string.toast_habit_deleted, habit.getName()),
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ---------------------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------------------

    private void openDetail(Habit habit) {
        if (habit == null) {
            return;
        }
        Intent intent = new Intent(this, HabitDetailActivity.class);
        intent.putExtra(Extras.HABIT_ID, habit.getId());
        intent.putExtra(Extras.HABIT_NAME, habit.getName());
        startActivity(intent);
    }

    private void openAddHabit() {
        Intent intent = new Intent(this, AddHabitActivity.class);
        intent.putExtra(Extras.MODE, Extras.MODE_ADD);
        habitFormLauncher.launch(intent);
    }

    private void openEditHabit(Habit habit) {
        Intent intent = new Intent(this, AddHabitActivity.class);
        intent.putExtra(Extras.MODE, Extras.MODE_EDIT);
        intent.putExtra(Extras.HABIT_ID, habit.getId());
        habitFormLauncher.launch(intent);
    }

    // ---------------------------------------------------------------------
    // Options Menu de la Toolbar
    // ---------------------------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_add) {
            openAddHabit();
            return true;
        } else if (itemId == R.id.action_stats) {
            Intent intent = new Intent(this, StatsActivity.class);
            intent.putExtra(Extras.USERNAME, username);
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_profile) {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.putExtra(Extras.USERNAME, username);
            intent.putExtra(Extras.EMAIL, currentUser.getEmail());
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_about) {
            showAboutDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** AlertDialog d'information « À propos ». */
    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_about_title)
                .setMessage(R.string.dialog_about_message)
                .setIcon(R.mipmap.ic_launcher)
                .setPositiveButton(R.string.action_ok, null)
                .show();
    }
}
