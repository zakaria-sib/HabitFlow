/*
 * Projet : HabitFlow
 * Fichier : ProfileActivity.java
 * Description : Profil et paramètres (F9) : nom, e-mail, objectif, heure de
 *               rappel par défaut (TimePickerDialog) et déconnexion confirmée
 *               par AlertDialog
 * Responsable(s) :
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.ui;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.HabitRepository;
import com.emsi.habitflow.data.UserRepository;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.Extras;

/**
 * Reçoit le nom et l'e-mail de l'utilisateur (getStringExtra) depuis MainActivity.
 * La déconnexion renvoie au Login en vidant la pile d'activités.
 */
public class ProfileActivity extends BaseActivity {

    private Button buttonDefaultReminder;
    private int reminderHour = 8;
    private int reminderMinute = 0;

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

        User user = UserRepository.getInstance().getCurrentUser();
        TextView textGoal = findViewById(R.id.text_goal);
        if (user != null) {
            String goal = getResources().getStringArray(R.array.user_goals)[user.getGoal()];
            textGoal.setText(getString(R.string.format_profile_goal, goal));
            reminderHour = user.getDefaultReminderHour();
            reminderMinute = user.getDefaultReminderMinute();
        }

        HabitRepository habits = HabitRepository.getInstance();
        ((TextView) findViewById(R.id.text_activity)).setText(getString(
                R.string.format_profile_activity, habits.count(), habits.countDoneToday()));

        buttonDefaultReminder = findViewById(R.id.button_default_reminder);
        updateReminderButton();
        buttonDefaultReminder.setOnClickListener(v -> showReminderPicker());

        findViewById(R.id.button_logout).setOnClickListener(v -> confirmLogout());
    }

    private void updateReminderButton() {
        buttonDefaultReminder.setText(DateUtils.formatTime(this, reminderHour, reminderMinute));
    }

    /** TimePickerDialog : heure de rappel proposée par défaut aux nouvelles habitudes. */
    private void showReminderPicker() {
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            reminderHour = hourOfDay;
            reminderMinute = minute;
            User user = UserRepository.getInstance().getCurrentUser();
            if (user != null) {
                user.setDefaultReminder(hourOfDay, minute);
            }
            updateReminderButton();
            Toast.makeText(this, getString(R.string.toast_default_reminder_saved,
                    DateUtils.formatTime(this, hourOfDay, minute)), Toast.LENGTH_SHORT).show();
        }, reminderHour, reminderMinute, true).show();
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
        UserRepository.getInstance().logout();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
