/*
 * Projet : HabitFlow
 * Fichier : AddHabitActivity.java
 * Description : Formulaire d'ajout et de modification d'une habitude
 *               (F4 habitude, F5 objectifs, F6 rappel) enregistrée dans SQLite
 *               (ajouterHabitude / modifierHabitude) ; activité choisie pour
 *               l'étude du cycle de vie et de la rotation de l'écran
 * Responsable(s) :
 * - ELJAATI Yahya
 */
package com.emsi.habitflow.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.HabitUi;
import com.emsi.habitflow.util.ValidationUtils;

import java.util.Calendar;

/**
 * Le même écran sert à l'ajout (Extras.MODE_ADD) et à la modification
 * (Extras.MODE_EDIT + Extras.HABIT_ID).
 * <p>
 * En modification, l'habitude est chargée depuis la base par son identifiant.
 * Au clic sur « Enregistrer », elle est enregistrée dans la base (INSERT ou
 * UPDATE) ; si l'écriture réussit, un résumé (nom, catégorie, objectif, heure du rappel) est renvoyé à l'appelant
 * avec setResult(), puis l'activité se termine (finish()).
 * <p>
 * Cycle de vie : toutes les méthodes sont tracées avec le tag
 * {@value #TAG} (filtrer Logcat sur ce tag).
 */
public class AddHabitActivity extends BaseActivity {

    /** Tag unique des logs du cycle de vie. */
    private static final String TAG = "HabitFlow-Lifecycle";

    // Clés de sauvegarde de l'état non restauré automatiquement par Android
    private static final String STATE_START_DATE = "state_start_date";
    private static final String STATE_REMINDER_HOUR = "state_reminder_hour";
    private static final String STATE_REMINDER_MINUTE = "state_reminder_minute";

    private EditText editName;
    private Spinner spinnerCategory;
    private ImageView imageCategory;
    private EditText editTarget;
    private Spinner spinnerUnit;
    private TextView textTargetPreview;
    private EditText editStreakGoal;
    private RadioGroup radioGroupFrequency;
    private final CheckBox[] dayChecks = new CheckBox[Habit.DAYS_IN_WEEK];
    private Button buttonStartDate;
    private SwitchCompat switchReminder;
    private Button buttonReminderTime;

    /**
     * Date de début et heure du rappel : ces valeurs ne sont affichées que dans
     * le texte d'un bouton, Android ne les sauvegarde donc pas lors d'une
     * rotation. Elles sont sauvegardées dans onSaveInstanceState().
     */
    private long startDate;
    private int reminderHour;
    private int reminderMinute;

    private DatabaseHelper db;
    private long userId;
    private boolean editMode;
    /** Habitude lue dans la base (null en mode ajout). */
    private Habit editedHabit;

    // ---------------------------------------------------------------------
    // Cycle de vie
    // ---------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "AddHabitActivity.onCreate() : savedInstanceState "
                + (savedInstanceState == null ? "= null (premier lancement)" : "!= null (recréation, ex. rotation)"));
        setContentView(R.layout.activity_add_habit);

        // Données reçues : mode « ajout » ou « modification » + identifiant
        String mode = getIntent().getStringExtra(Extras.MODE);
        long habitId = getIntent().getLongExtra(Extras.HABIT_ID, -1);
        editMode = Extras.MODE_EDIT.equals(mode);
        db = DatabaseHelper.getInstance(this);
        userId = SessionManager.getUtilisateurId(this);
        if (editMode) {
            // Lecture par identifiant (SELECT ... WHERE id = ? AND utilisateur_id = ?)
            // TODO multithreading : exécuter hors du thread UI
            editedHabit = db.trouverHabitude(habitId, userId);
            if (editedHabit == null) {
                Toast.makeText(this, R.string.error_habit_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        }

        setupToolbar(editMode ? R.string.title_edit_habit : R.string.title_add_habit, true);
        bindViews();
        setupSpinners();
        setupListeners();

        if (savedInstanceState == null) {
            // Premier affichage : on remplit le formulaire.
            // Après une rotation, Android restaure lui-même les EditText, Spinner,
            // CheckBox, RadioButton et Switch (ils ont un android:id).
            if (editMode) {
                fillForm(editedHabit);
            } else {
                fillDefaults();
            }
        }
        refreshDaysState();
        refreshReminderState();
        refreshTargetPreview();
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "AddHabitActivity.onStart() : l'activité devient visible");
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        // Appelée après onStart(), uniquement en cas de recréation
        startDate = savedInstanceState.getLong(STATE_START_DATE, DateUtils.todayAtMidnight());
        reminderHour = savedInstanceState.getInt(STATE_REMINDER_HOUR, reminderHour);
        reminderMinute = savedInstanceState.getInt(STATE_REMINDER_MINUTE, reminderMinute);
        Log.d(TAG, "AddHabitActivity.onRestoreInstanceState() : date = "
                + DateUtils.formatShortDate(startDate) + ", rappel = "
                + DateUtils.formatTime(this, reminderHour, reminderMinute));
        updateStartDateButton();
        updateReminderTimeButton();
        refreshDaysState();
        refreshReminderState();
        refreshTargetPreview();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "AddHabitActivity.onResume() : l'activité est au premier plan (interactive)");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "AddHabitActivity.onPause() : l'activité perd le focus");
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_START_DATE, startDate);
        outState.putInt(STATE_REMINDER_HOUR, reminderHour);
        outState.putInt(STATE_REMINDER_MINUTE, reminderMinute);
        Log.d(TAG, "AddHabitActivity.onSaveInstanceState() : sauvegarde date = "
                + DateUtils.formatShortDate(startDate) + ", rappel = "
                + DateUtils.formatTime(this, reminderHour, reminderMinute));
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "AddHabitActivity.onStop() : l'activité n'est plus visible");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "AddHabitActivity.onRestart() : retour sur l'activité après onStop()");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isChangingConfigurations()) {
            Log.d(TAG, "AddHabitActivity.onDestroy() : destruction due à un changement de configuration "
                    + "(rotation) -> l'activité va être recréée");
        } else {
            Log.d(TAG, "AddHabitActivity.onDestroy() : destruction définitive (finish() ou retour)");
        }
    }

    // ---------------------------------------------------------------------
    // Initialisation de l'interface
    // ---------------------------------------------------------------------

    private void bindViews() {
        editName = findViewById(R.id.edit_habit_name);
        spinnerCategory = findViewById(R.id.spinner_category);
        imageCategory = findViewById(R.id.image_category);
        editTarget = findViewById(R.id.edit_target);
        spinnerUnit = findViewById(R.id.spinner_unit);
        textTargetPreview = findViewById(R.id.text_target_preview);
        editStreakGoal = findViewById(R.id.edit_streak_goal);
        radioGroupFrequency = findViewById(R.id.radio_group_frequency);
        dayChecks[0] = findViewById(R.id.check_day_mon);
        dayChecks[1] = findViewById(R.id.check_day_tue);
        dayChecks[2] = findViewById(R.id.check_day_wed);
        dayChecks[3] = findViewById(R.id.check_day_thu);
        dayChecks[4] = findViewById(R.id.check_day_fri);
        dayChecks[5] = findViewById(R.id.check_day_sat);
        dayChecks[6] = findViewById(R.id.check_day_sun);
        buttonStartDate = findViewById(R.id.button_start_date);
        switchReminder = findViewById(R.id.switch_reminder);
        buttonReminderTime = findViewById(R.id.button_reminder_time);
    }

    /** Spinner alimentés par des ArrayAdapter construits sur les tableaux de strings.xml. */
    private void setupSpinners() {
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, R.layout.item_spinner,
                getResources().getStringArray(R.array.habit_categories));
        categoryAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinnerCategory.setAdapter(categoryAdapter);

        ArrayAdapter<String> unitAdapter = new ArrayAdapter<>(this, R.layout.item_spinner,
                getResources().getStringArray(R.array.habit_units));
        unitAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinnerUnit.setAdapter(unitAdapter);
    }

    private void setupListeners() {
        // OnItemSelectedListener : l'icône suit la catégorie choisie
        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Habit preview = new Habit();
                preview.setCategoryIndex(position);
                imageCategory.setImageResource(HabitUi.categoryIcon(preview));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // rien à faire
            }
        });

        // OnItemSelectedListener : l'aperçu de l'objectif suit l'unité choisie
        spinnerUnit.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshTargetPreview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // rien à faire
            }
        });

        editTarget.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // non utilisé
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // non utilisé
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshTargetPreview();
            }
        });

        // OnCheckedChangeListener (RadioGroup) : les jours ne sont modifiables qu'en hebdomadaire
        radioGroupFrequency.setOnCheckedChangeListener((group, checkedId) -> refreshDaysState());

        // OnCheckedChangeListener (Switch) : l'heure n'est modifiable que si le rappel est actif
        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> refreshReminderState());

        buttonStartDate.setOnClickListener(v -> showDatePicker());
        buttonReminderTime.setOnClickListener(v -> showTimePicker());

        findViewById(R.id.button_save).setOnClickListener(v -> saveHabit());
        findViewById(R.id.button_cancel).setOnClickListener(v -> confirmDiscard());

        // Bouton retour du téléphone et flèche de la Toolbar
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmDiscard();
            }
        });
    }

    /** Valeurs par défaut d'une nouvelle habitude. */
    private void fillDefaults() {
        startDate = DateUtils.todayAtMidnight();
        // TODO multithreading : exécuter hors du thread UI
        User user = db.trouverUtilisateurParId(userId);
        reminderHour = user != null ? user.getDefaultReminderHour() : 8;
        reminderMinute = user != null ? user.getDefaultReminderMinute() : 0;
        for (CheckBox check : dayChecks) {
            check.setChecked(true);
        }
        updateStartDateButton();
        updateReminderTimeButton();
    }

    /** Pré-remplit le formulaire avec l'habitude à modifier. */
    private void fillForm(Habit habit) {
        editName.setText(habit.getName());
        spinnerCategory.setSelection(habit.getCategoryIndex());
        editTarget.setText(String.valueOf(habit.getTarget()));
        spinnerUnit.setSelection(habit.getUnitIndex());
        editStreakGoal.setText(String.valueOf(habit.getStreakGoal()));
        radioGroupFrequency.check(habit.getFrequency() == Habit.FREQUENCY_WEEKLY
                ? R.id.radio_weekly : R.id.radio_daily);
        boolean[] days = habit.getDays();
        for (int i = 0; i < dayChecks.length; i++) {
            dayChecks[i].setChecked(days[i]);
        }
        startDate = habit.getStartDate();
        switchReminder.setChecked(habit.isReminderEnabled());
        reminderHour = habit.getReminderHour();
        reminderMinute = habit.getReminderMinute();
        updateStartDateButton();
        updateReminderTimeButton();
    }

    // ---------------------------------------------------------------------
    // Mise à jour de l'affichage
    // ---------------------------------------------------------------------

    private boolean isWeekly() {
        return radioGroupFrequency.getCheckedRadioButtonId() == R.id.radio_weekly;
    }

    /** Quotidienne : tous les jours cochés et grisés. Hebdomadaire : jours modifiables. */
    private void refreshDaysState() {
        boolean weekly = isWeekly();
        for (CheckBox check : dayChecks) {
            check.setEnabled(weekly);
            if (!weekly) {
                check.setChecked(true);
            }
        }
    }

    private void refreshReminderState() {
        buttonReminderTime.setEnabled(switchReminder.isChecked());
        buttonReminderTime.setAlpha(switchReminder.isChecked() ? 1f : 0.5f);
    }

    private void refreshTargetPreview() {
        int target = ValidationUtils.parsePositiveInt(ValidationUtils.text(editTarget));
        if (target <= 0) {
            textTargetPreview.setText(R.string.target_preview_empty);
            return;
        }
        String unit = (String) spinnerUnit.getSelectedItem();
        textTargetPreview.setText(getString(R.string.format_target_preview,
                getString(R.string.format_target, target, unit)));
    }

    private void updateStartDateButton() {
        buttonStartDate.setText(DateUtils.formatFullDate(startDate));
    }

    private void updateReminderTimeButton() {
        buttonReminderTime.setText(DateUtils.formatTime(this, reminderHour, reminderMinute));
    }

    // ---------------------------------------------------------------------
    // Boîtes de dialogue
    // ---------------------------------------------------------------------

    /** DatePickerDialog : choix de la date de début. */
    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(startDate);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar chosen = Calendar.getInstance();
            chosen.set(year, month, dayOfMonth);
            startDate = DateUtils.atMidnight(chosen).getTimeInMillis();
            updateStartDateButton();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** TimePickerDialog : choix de l'heure du rappel (format 24 h). */
    private void showTimePicker() {
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            reminderHour = hourOfDay;
            reminderMinute = minute;
            updateReminderTimeButton();
        }, reminderHour, reminderMinute, true).show();
    }

    /** AlertDialog : confirmation avant d'abandonner un formulaire commencé. */
    private void confirmDiscard() {
        if (!hasUserInput()) {
            cancelAndFinish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_discard_title)
                .setMessage(R.string.dialog_discard_message)
                .setPositiveButton(R.string.dialog_discard_confirm, (dialog, which) -> cancelAndFinish())
                .setNegativeButton(R.string.dialog_discard_keep, null)
                .show();
    }

    private boolean hasUserInput() {
        return editMode
                || !ValidationUtils.text(editName).isEmpty()
                || !ValidationUtils.text(editTarget).isEmpty()
                || !ValidationUtils.text(editStreakGoal).isEmpty();
    }

    private void cancelAndFinish() {
        setResult(RESULT_CANCELED);
        finish();
    }

    // ---------------------------------------------------------------------
    // Validation et enregistrement
    // ---------------------------------------------------------------------

    private void saveHabit() {
        String name = ValidationUtils.text(editName);
        int target = ValidationUtils.parsePositiveInt(ValidationUtils.text(editTarget));
        int streakGoal = ValidationUtils.parsePositiveInt(ValidationUtils.text(editStreakGoal));
        boolean[] days = new boolean[Habit.DAYS_IN_WEEK];
        boolean atLeastOneDay = false;
        for (int i = 0; i < dayChecks.length; i++) {
            days[i] = dayChecks[i].isChecked();
            atLeastOneDay |= days[i];
        }

        if (name.isEmpty()) {
            showError(editName, R.string.error_habit_name_required);
            return;
        }
        if (target <= 0) {
            showError(editTarget, R.string.error_target_invalid);
            return;
        }
        if (streakGoal <= 0) {
            showError(editStreakGoal, R.string.error_streak_goal_invalid);
            return;
        }
        if (isWeekly() && !atLeastOneDay) {
            Toast.makeText(this, R.string.error_days_required, Toast.LENGTH_LONG).show();
            return;
        }

        Habit habit = editMode ? editedHabit : new Habit();
        habit.setName(name);
        habit.setCategoryIndex(spinnerCategory.getSelectedItemPosition());
        habit.setTarget(target);
        habit.setUnitIndex(spinnerUnit.getSelectedItemPosition());
        habit.setStreakGoal(streakGoal);
        habit.setFrequency(isWeekly() ? Habit.FREQUENCY_WEEKLY : Habit.FREQUENCY_DAILY);
        habit.setDays(days);
        habit.setStartDate(startDate);
        habit.setReminderEnabled(switchReminder.isChecked());
        habit.setReminderHour(reminderHour);
        habit.setReminderMinute(reminderMinute);

        // Écriture en base : la valeur de retour indique le succès ou l'échec
        // TODO multithreading : exécuter hors du thread UI
        if (editMode) {
            int rows = db.modifierHabitude(userId, habit); // UPDATE : nombre de lignes modifiées
            if (rows <= 0) {
                Toast.makeText(this, R.string.error_db_write, Toast.LENGTH_LONG).show();
                return;
            }
        } else {
            long id = db.ajouterHabitude(userId, habit); // INSERT : nouvel id, ou -1
            if (id == -1) {
                Toast.makeText(this, R.string.error_db_write, Toast.LENGTH_LONG).show();
                return;
            }
            habit.setId(id);
        }

        // Résultat renvoyé à MainActivity : nom, catégorie, objectif, heure du rappel
        Intent result = new Intent();
        result.putExtra(Extras.HABIT_ID, habit.getId());
        result.putExtra(Extras.HABIT_NAME, habit.getName());
        result.putExtra(Extras.HABIT_CATEGORY, HabitUi.categoryLabel(this, habit));
        result.putExtra(Extras.HABIT_TARGET, habit.getTarget());
        result.putExtra(Extras.HABIT_REMINDER, habit.isReminderEnabled()
                ? DateUtils.formatTime(this, reminderHour, reminderMinute) : "");
        result.putExtra(Extras.MODE, editMode ? Extras.MODE_EDIT : Extras.MODE_ADD);
        setResult(RESULT_OK, result);
        finish();
    }

    private void showError(EditText field, int messageRes) {
        field.setError(getString(messageRes));
        field.requestFocus();
    }
}
