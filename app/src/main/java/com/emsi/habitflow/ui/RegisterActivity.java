/*
 * Projet : HabitFlow
 * Fichier : RegisterActivity.java
 * Description : Interface d'inscription (F2) : création d'un compte dans la
 *               base SQLite (mot de passe haché et salé, e-mail unique) et choix
 *               de l'objectif principal ; renvoie l'e-mail saisi au Login
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.ValidationUtils;

/**
 * Navigation : RegisterActivity -> LoginActivity (setResult + finish()).
 * L'e-mail saisi est renvoyé au Login pour pré-remplir le champ, que
 * l'utilisateur clique sur « S'inscrire » ou sur la flèche retour.
 */
public class RegisterActivity extends BaseActivity {

    private EditText editName;
    private EditText editEmail;
    private EditText editPassword;
    private EditText editPasswordConfirm;
    private RadioGroup radioGroupGoal;
    private TextView textGoalDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setupToolbar(R.string.title_register, true);

        editName = findViewById(R.id.edit_name);
        editEmail = findViewById(R.id.edit_email);
        editPassword = findViewById(R.id.edit_password);
        editPasswordConfirm = findViewById(R.id.edit_password_confirm);
        radioGroupGoal = findViewById(R.id.radio_group_goal);
        textGoalDescription = findViewById(R.id.text_goal_description);
        Button buttonRegister = findViewById(R.id.button_register);
        TextView linkLogin = findViewById(R.id.link_login);

        // OnCheckedChangeListener : description de l'objectif choisi
        radioGroupGoal.setOnCheckedChangeListener((group, checkedId) -> updateGoalDescription(checkedId));

        buttonRegister.setOnClickListener(v -> attemptRegister());
        linkLogin.setOnClickListener(v -> returnToLogin(RESULT_CANCELED));

        // Bouton retour du téléphone (et flèche de la Toolbar via onSupportNavigateUp)
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                returnToLogin(RESULT_CANCELED);
            }
        });
    }

    private void updateGoalDescription(int checkedId) {
        int goal = goalFromRadioId(checkedId);
        if (goal < 0) {
            textGoalDescription.setText(R.string.goal_hint_none);
        } else {
            textGoalDescription.setText(getResources().getStringArray(R.array.goal_descriptions)[goal]);
        }
    }

    private int goalFromRadioId(int checkedId) {
        if (checkedId == R.id.radio_goal_health) {
            return User.GOAL_HEALTH;
        } else if (checkedId == R.id.radio_goal_productivity) {
            return User.GOAL_PRODUCTIVITY;
        } else if (checkedId == R.id.radio_goal_wellbeing) {
            return User.GOAL_WELLBEING;
        }
        return -1;
    }

    /** Valide le formulaire ; en cas de succès crée le compte et revient au Login. */
    private void attemptRegister() {
        String name = ValidationUtils.text(editName);
        String email = ValidationUtils.text(editEmail);
        String password = editPassword.getText().toString();
        String confirm = editPasswordConfirm.getText().toString();
        int goal = goalFromRadioId(radioGroupGoal.getCheckedRadioButtonId());

        if (name.isEmpty()) {
            showError(editName, R.string.error_name_required);
            return;
        }
        if (email.isEmpty()) {
            showError(editEmail, R.string.error_email_required);
            return;
        }
        if (!ValidationUtils.isValidEmail(email)) {
            showError(editEmail, R.string.error_email_invalid);
            return;
        }
        DatabaseHelper db = DatabaseHelper.getInstance(this);
        // TODO multithreading : exécuter hors du thread UI
        if (db.trouverUtilisateur(email) != null) {
            showError(editEmail, R.string.error_email_taken);
            return;
        }
        if (password.isEmpty()) {
            showError(editPassword, R.string.error_password_required);
            return;
        }
        if (!ValidationUtils.isValidPassword(password)) {
            showError(editPassword, R.string.error_password_short);
            return;
        }
        if (!password.equals(confirm)) {
            showError(editPasswordConfirm, R.string.error_password_mismatch);
            return;
        }
        if (goal < 0) {
            Toast.makeText(this, R.string.error_goal_required, Toast.LENGTH_SHORT).show();
            return;
        }

        // INSERT : -1 si l'insertion échoue (ex. e-mail déjà pris entre-temps -> contrainte UNIQUE)
        // TODO multithreading : exécuter hors du thread UI
        long id = db.ajouterUtilisateur(name, email, password, goal);
        if (id == -1) {
            showError(editEmail, R.string.error_email_taken);
            Toast.makeText(this, R.string.error_register_failed, Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, getString(R.string.toast_account_created, email), Toast.LENGTH_LONG).show();
        returnToLogin(RESULT_OK);
    }

    private void showError(EditText field, int messageRes) {
        field.setError(getString(messageRes));
        field.requestFocus();
    }

    /** Renvoie l'e-mail saisi (s'il y en a un) au Login puis ferme l'écran. */
    private void returnToLogin(int resultCode) {
        Intent data = new Intent();
        String email = ValidationUtils.text(editEmail);
        if (!TextUtils.isEmpty(email)) {
            data.putExtra(Extras.EMAIL, email);
        }
        setResult(resultCode, data);
        finish();
    }
}
