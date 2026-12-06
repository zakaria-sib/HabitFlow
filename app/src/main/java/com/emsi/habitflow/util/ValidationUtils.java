/*
 * Projet : HabitFlow
 * Fichier : ValidationUtils.java
 * Description : Règles de validation des saisies (e-mail, mot de passe, nombres)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.util;

import android.util.Patterns;
import android.widget.EditText;

public final class ValidationUtils {

    /** Longueur minimale d'un mot de passe. */
    public static final int MIN_PASSWORD_LENGTH = 6;

    private ValidationUtils() {
    }

    /** Texte saisi sans espaces superflus (jamais null). */
    public static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    public static boolean isValidEmail(String email) {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= MIN_PASSWORD_LENGTH;
    }

    /** Entier strictement positif, ou -1 si la saisie est vide / invalide / trop grande. */
    public static int parsePositiveInt(String value) {
        try {
            int n = Integer.parseInt(value);
            return n > 0 ? n : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
