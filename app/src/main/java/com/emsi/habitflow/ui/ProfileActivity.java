/*
 * Projet : HabitFlow
 * Fichier : ProfileActivity.java
 * Description : Profil et paramètres (F9) : nom, e-mail, objectif, heure de
 *               rappel par défaut (TimePickerDialog) et option notifications
 *               enregistrées en base (update), déconnexion confirmée par
 *               AlertDialog (fermeture de la session)
 * Responsable(s) :
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.ui;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;

/**
 * Reçoit le nom et l'e-mail de l'utilisateur (getStringExtra) depuis MainActivity.
 * La déconnexion renvoie au Login en vidant la pile d'activités.
 */
public class ProfileActivity extends BaseActivity {

    private DatabaseHelper db;
    private long userId;
    private Button buttonDefaultReminder;
    private SwitchCompat switchNotifications;
    private int reminderHour = 8;
    private int reminderMinute = 0;

    /** Interrupteur « Notifications » : enregistrement immédiat en base. */
    private final CompoundButton.OnCheckedChangeListener notificationsListener = (button, isChecked) -> {
        if (saveSettings()) {
            Toast.makeText(this, isChecked ? R.string.toast_notifications_on : R.string.toast_notifications_off,
                    Toast.LENGTH_SHORT).show();
        } else {
            // Échec : on remet l'état précédent, en retirant l'écouteur avant setChecked()
            button.setOnCheckedChangeListener(null);
            button.setChecked(!isChecked);
            button.setOnCheckedChangeListener(this.notificationsListener);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        setupToolbar(R.string.title_profile, true);

        // Données reçues de MainActivity
        String name = getIntent().getStringExtra(Extras.USERNAME);
        String email = getIntent().getStringExtra(Extras.EMAIL);
        ((TextView) findViewById(R.id.text_name)).setText(name);
        ((TextView) findViewById(R.id.text_email)).setText(email);

        // Paramètres lus dans la table utilisateur (compte de la session)
        // TODO multithreading : exécuter hors du thread UI
        db = DatabaseHelper.getInstance(this);
        userId = SessionManager.getUtilisateurId(this);
        User user = db.trouverUtilisateurParId(userId);
        boolean notifications = true;
        TextView textGoal = findViewById(R.id.text_goal);
        if (user != null) {
            String goal = getResources().getStringArray(R.array.user_goals)[user.getGoal()];
            textGoal.setText(getString(R.string.format_profile_goal, goal));
            reminderHour = user.getDefaultReminderHour();
            reminderMinute = user.getDefaultReminderMinute();
            notifications = user.isNotificationsEnabled();
        }

        // Activité du jour : COUNT en SQL
        ((TextView) findViewById(R.id.text_activity)).setText(getString(R.string.format_profile_activity,
                db.compterHabitudes(userId), db.compterRealiseesAujourdhui(userId)));

        buttonDefaultReminder = findViewById(R.id.button_default_reminder);
        updateReminderButton();
        buttonDefaultReminder.setOnClickListener(v -> showReminderPicker());

        // État initial posé AVANT d'attacher l'écouteur : pas d'enregistrement parasite
        switchNotifications = findViewById(R.id.switch_notifications);
        switchNotifications.setChecked(notifications);
        switchNotifications.setOnCheckedChangeListener(notificationsListener);

        findViewById(R.id.button_logout).setOnClickListener(v -> confirmLogout());
    }

    private void updateReminderButton() {
        buttonDefaultReminder.setText(DateUtils.formatTime(this, reminderHour, reminderMinute));
    }

    /** TimePickerDialog : heure de rappel proposée par défaut aux nouvelles habitudes. */
    private void showReminderPicker() {
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            int previousHour = reminderHour;
            int previousMinute = reminderMinute;
            reminderHour = hourOfDay;
            reminderMinute = minute;
            if (saveSettings()) {
                updateReminderButton();
                Toast.makeText(this, getString(R.string.toast_default_reminder_saved,
                        DateUtils.formatTime(this, hourOfDay, minute)), Toast.LENGTH_SHORT).show();
            } else {
                reminderHour = previousHour;
                reminderMinute = previousMinute;
            }
        }, reminderHour, reminderMinute, true).show();
    }

    /**
     * UPDATE de la table utilisateur (heure de rappel par défaut + notifications).
     * La valeur de retour (nombre de lignes modifiées) décide du message affiché.
     */
    private boolean saveSettings() {
        // TODO multithreading : exécuter hors du thread UI
        int rows = db.modifierParametresUtilisateur(userId, reminderHour, reminderMinute,
                switchNotifications.isChecked());
        if (rows <= 0) {
            Toast.makeText(this, R.string.error_db_write, Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    /** AlertDialog : confirmation de la déconnexion. */
    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_logout_title)
                .setMessage(R.string.dialog_logout_message)
                .setPositiveButton(R.string.action_logout, (dialog, which) -> logout())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Retour au Login en vidant la pile : le bouton retour ne ramène plus dans l'application. */
    private void logout() {
        SessionManager.fermerSession(this); // efface l'identifiant mémorisé
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
