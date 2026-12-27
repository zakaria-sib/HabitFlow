/*
 * Projet : HabitFlow
 * Fichier : LoginActivity.java
 * Description : Interface de connexion (F1), activité de lancement :
 *               vérification des champs, authentification dans la base SQLite
 *               (mot de passe haché) et ouverture de la session
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.emsi.habitflow.R;
import com.emsi.habitflow.data.DatabaseHelper;
import com.emsi.habitflow.data.SessionManager;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.Extras;
import com.emsi.habitflow.util.ValidationUtils;

/**
 * Navigation :
 * <ul>
 *   <li>session déjà ouverte (SharedPreferences) -> MainActivity directement</li>
 *   <li>« Se connecter » (champs valides) -> MainActivity, avec putExtra("username")</li>
 *   <li>« Créer un compte » -> RegisterActivity, qui renvoie l'e-mail saisi</li>
 * </ul>
 */
public class LoginActivity extends BaseActivity {

    private EditText editEmail;
    private EditText editPassword;

    /**
     * Lance l'inscription et récupère son résultat (API moderne
     * registerForActivityResult, à la place de startActivityForResult dépréciée).
     */
    private final ActivityResultLauncher<Intent> registerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                String email = data != null ? data.getStringExtra(Extras.EMAIL) : null;
                if (!TextUtils.isEmpty(email)) {
                    // Pré-remplissage de l'e-mail saisi dans l'écran d'inscription
                    editEmail.setText(email);
                    editPassword.getText().clear();
                    editPassword.requestFocus();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Session mémorisée : l'utilisateur reste connecté après fermeture de l'application
        long sessionId = SessionManager.getUtilisateurId(this);
        if (sessionId != SessionManager.NO_USER) {
            // TODO multithreading : exécuter hors du thread UI
            User user = DatabaseHelper.getInstance(this).trouverUtilisateurParId(sessionId);
            if (user != null) {
                openMain(user);
                return;
            }
            SessionManager.fermerSession(this); // compte introuvable : session invalide
        }

        setContentView(R.layout.activity_login);
        applySystemBarInsets(findViewById(R.id.root), null);

        editEmail = findViewById(R.id.edit_email);
        editPassword = findViewById(R.id.edit_password);
        Button buttonLogin = findViewById(R.id.button_login);
        TextView linkRegister = findViewById(R.id.link_register);

        buttonLogin.setOnClickListener(v -> attemptLogin());

        // Touche « OK » du clavier sur le mot de passe = clic sur « Se connecter »
        editPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        linkRegister.setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));
    }

    /** Vérifie les champs (remplis, e-mail valide) puis les identifiants. */
    private void attemptLogin() {
        String email = ValidationUtils.text(editEmail);
        String password = editPassword.getText().toString();

        if (email.isEmpty()) {
            showError(editEmail, R.string.error_email_required);
            return;
        }
        if (!ValidationUtils.isValidEmail(email)) {
            showError(editEmail, R.string.error_email_invalid);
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

        // TODO multithreading : exécuter hors du thread UI
        User user = DatabaseHelper.getInstance(this).authentifier(email, password);
        if (user == null) {
            Toast.makeText(this, R.string.error_login_failed, Toast.LENGTH_SHORT).show();
            editPassword.getText().clear();
            editPassword.requestFocus();
            return;
        }

        SessionManager.ouvrirSession(this, user.getId());
        openMain(user);
    }

    /** Transmission du nom de l'utilisateur au tableau de bord. */
    private void openMain(User user) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(Extras.USERNAME, user.getName());
        startActivity(intent);
        finish(); // le retour depuis l'accueil ne revient pas sur l'écran de connexion
    }

    private void showError(EditText field, int messageRes) {
        field.setError(getString(messageRes));
        field.requestFocus();
    }
}
