/*
 * Projet : HabitFlow
 * Fichier : MainActivity.java
 * Description : Interface d'accueil (F3) : tableau de bord du jour avec la
 *               liste des habitudes lue dans SQLite (ListView +
 *               SimpleCursorAdapter), filtre par catégorie, progression du
 *               jour, Options Menu et PopupMenu de chaque habitude
 * Responsable(s) :
 * - CHAFIQ Oussama
 */
package com.emsi.habitflow.ui;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.emsi.habitflow.R;
import com.emsi.habitflow.adapter.HabitCursorAdapter;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.HabitUi;

import java.util.ArrayList;
import java.util.Arrays;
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
 * La liste est rechargée (nouveau SELECT + changeCursor()) après chaque
 * INSERT / UPDATE / DELETE, à chaque changement de filtre et dans onResume().
 */
public class MainActivity extends BaseActivity implements HabitCursorAdapter.Listener {

    private DatabaseHelper db;
    private long userId;
    private User currentUser;
    private String username;

    private HabitCursorAdapter adapter;
    private Spinner spinnerFilter;
    private TextView textEmpty;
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
                refreshList(); // INSERT / UPDATE effectué par le formulaire
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sécurité : aucune session (SharedPreferences) ou compte introuvable -> Login
        // TODO multithreading : exécuter hors du thread UI
        db = DatabaseHelper.getInstance(this);
        userId = SessionManager.getUtilisateurId(this);
        currentUser = db.trouverUtilisateurParId(userId);
        if (currentUser == null) {
            SessionManager.fermerSession(this);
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
        textEmpty = findViewById(R.id.text_empty);

        // ListView + SimpleCursorAdapter : le premier Cursor est fourni par refreshList()
        ListView listHabits = findViewById(R.id.list_habits);
        adapter = new HabitCursorAdapter(this, null, this);
        listHabits.setAdapter(adapter);
        listHabits.setEmptyView(textEmpty);

        // OnItemClickListener : l'identifiant est le paramètre id (colonne _id du Cursor)
        listHabits.setOnItemClickListener((parent, view, position, id) -> {
            Cursor row = (Cursor) parent.getItemAtPosition(position); // Cursor placé sur la ligne cliquée
            String name = row.getString(row.getColumnIndexOrThrow(DatabaseHelper.COL_NOM));
            openDetail(id, name);
        });

        // OnItemLongClickListener : appui long -> PopupMenu de la ligne
        listHabits.setOnItemLongClickListener((parent, view, position, id) -> {
            Cursor row = (Cursor) parent.getItemAtPosition(position);
            String name = row.getString(row.getColumnIndexOrThrow(DatabaseHelper.COL_NOM));
            boolean done = row.getInt(row.getColumnIndexOrThrow(DatabaseHelper.COL_FAIT_AUJOURDHUI)) == 1;
            showHabitPopup(id, name, done, view.findViewById(R.id.button_more));
            return true;
        });

        setupCategoryFilter();
        findViewById(R.id.fab_add).setOnClickListener(v -> openAddHabit());
    }

    /** Spinner « Catégorie » : « Toutes » + les catégories de R.array.habit_categories. */
    private void setupCategoryFilter() {
        List<String> items = new ArrayList<>();
        items.add(getString(R.string.filter_all_categories));
        items.addAll(Arrays.asList(getResources().getStringArray(R.array.habit_categories)));
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, R.layout.item_spinner, items);
        filterAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinnerFilter = findViewById(R.id.spinner_filter);
        spinnerFilter.setAdapter(filterAdapter);

        // Nouveau SELECT paramétré (WHERE categorie = ?) à chaque changement de filtre
        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // rien à faire
            }
        });
    }

    /** Code de catégorie sélectionné dans le filtre, ou null pour « Toutes ». */
    @Nullable
    private String selectedCategory() {
        int position = spinnerFilter.getSelectedItemPosition();
        return position <= 0 ? null : Habit.codeAt(Habit.CATEGORY_CODES, position - 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Rechargement : une habitude a pu être modifiée / supprimée dans un autre écran
        if (adapter != null) {
            refreshList();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Le Cursor appartient à l'adaptateur : changeCursor(null) le ferme proprement.
        // On ne ferme PAS le DatabaseHelper : il est partagé par toutes les activités
        // (singleton) et le fermer ici couperait l'accès à la base des autres écrans.
        if (adapter != null) {
            adapter.changeCursor(null);
        }
    }

    /**
     * Nouveau SELECT puis changeCursor() : l'adaptateur affiche le nouveau
     * Cursor et ferme l'ancien.
     */
    private void refreshList() {
        // TODO multithreading : exécuter hors du thread UI
        String category = selectedCategory();
        Cursor cursor = db.afficherHabitudes(userId, category);
        adapter.changeCursor(cursor);
        textEmpty.setText(category == null ? R.string.main_empty : R.string.main_empty_filter);
        updateDayProgress();
    }

    /** Progression du jour calculée en SQL (COUNT), ex. « 3 / 6 habitudes réalisées ». */
    private void updateDayProgress() {
        // TODO multithreading : exécuter hors du thread UI
        int total = db.compterHabitudes(userId);
        int done = db.compterRealiseesAujourdhui(userId);
        int percent = HabitUi.percent(done, total);
        textProgress.setText(getString(R.string.format_day_progress, done, total));
        textProgressPercent.setText(getString(R.string.format_percent, percent));
        progressDay.setMax(100);
        progressDay.setProgress(percent);
        textEncouragement.setText(total > 0 && done == total
                ? R.string.day_progress_perfect : R.string.day_progress_encourage);
    }

    // ---------------------------------------------------------------------
    // Actions de la ligne (HabitCursorAdapter.Listener)
    // ---------------------------------------------------------------------

    /** Cocher -> INSERT dans realisation ; décocher -> DELETE. */
    @Override
    public void onDoneChanged(long habitId, String habitName, boolean done) {
        // TODO multithreading : exécuter hors du thread UI
        String today = DateUtils.todayDb();
        boolean success = done
                ? db.ajouterRealisation(habitId, today) != -1
                : db.supprimerRealisation(habitId, today) > 0;
        if (success) {
            Toast.makeText(this, getString(done ? R.string.toast_marked_done : R.string.toast_marked_undone,
                    habitName), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.error_db_write, Toast.LENGTH_SHORT).show();
        }
        refreshList(); // fond de la carte, série et progression mis à jour
    }

    @Override
    public void onMoreClicked(long habitId, String habitName, boolean doneToday, View anchor) {
        showHabitPopup(habitId, habitName, doneToday, anchor);
    }

    /** PopupMenu associé au bouton « ⋮ » : Marquer fait / Modifier / Supprimer. */
    private void showHabitPopup(long habitId, String habitName, boolean doneToday, View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_habit_popup, popup.getMenu());
        popup.getMenu().findItem(R.id.popup_mark_done).setTitle(
                doneToday ? R.string.action_mark_undone : R.string.action_mark_done);
        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.popup_mark_done) {
                onDoneChanged(habitId, habitName, !doneToday);
                return true;
            } else if (itemId == R.id.popup_edit) {
                openEditHabit(habitId);
                return true;
            } else if (itemId == R.id.popup_delete) {
                confirmDelete(habitId, habitName);
                return true;
            }
            return false;
        });
        popup.show();
    }

    /** AlertDialog : confirmation de la suppression, puis DELETE. */
    private void confirmDelete(long habitId, String habitName) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, habitName))
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    // TODO multithreading : exécuter hors du thread UI
                    int rows = db.supprimerHabitude(habitId, userId);
                    if (rows > 0) {
                        Toast.makeText(this, getString(R.string.toast_habit_deleted, habitName),
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, R.string.error_delete_failed, Toast.LENGTH_SHORT).show();
                    }
                    refreshList();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ---------------------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------------------

    private void openDetail(long habitId, String habitName) {
        Intent intent = new Intent(this, HabitDetailActivity.class);
        intent.putExtra(Extras.HABIT_ID, habitId);
        intent.putExtra(Extras.HABIT_NAME, habitName);
        startActivity(intent);
    }

    private void openAddHabit() {
        Intent intent = new Intent(this, AddHabitActivity.class);
        intent.putExtra(Extras.MODE, Extras.MODE_ADD);
        habitFormLauncher.launch(intent);
    }

    private void openEditHabit(long habitId) {
        Intent intent = new Intent(this, AddHabitActivity.class);
        intent.putExtra(Extras.MODE, Extras.MODE_EDIT);
        intent.putExtra(Extras.HABIT_ID, habitId);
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
