/*
 * Projet : HabitFlow
 * Fichier : SessionManager.java
 * Description : Session de l'utilisateur connecté, mémorisée dans les
 *               SharedPreferences (identifiant de l'utilisateur)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Les SharedPreferences conviennent aux petites préférences clé / valeur :
 * ici l'identifiant (colonne utilisateur.id) de l'utilisateur connecté.
 * Il survit à la fermeture de l'application : l'utilisateur reste connecté
 * jusqu'à ce qu'il se déconnecte depuis son profil.
 */
public final class SessionManager {

    private static final String PREFS_NAME = "habitflow_session";
    private static final String KEY_UTILISATEUR_ID = "utilisateur_id";
    /** Valeur renvoyée quand personne n'est connecté. */
    public static final long NO_USER = -1;

    private SessionManager() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Connexion réussie : on mémorise l'identifiant de l'utilisateur. */
    public static void ouvrirSession(Context context, long utilisateurId) {
        prefs(context).edit().putLong(KEY_UTILISATEUR_ID, utilisateurId).apply();
    }

    /** Identifiant de l'utilisateur connecté, ou {@link #NO_USER}. */
    public static long getUtilisateurId(Context context) {
        return prefs(context).getLong(KEY_UTILISATEUR_ID, NO_USER);
    }

    public static boolean estConnecte(Context context) {
        return getUtilisateurId(context) != NO_USER;
    }

    /** Déconnexion : on efface l'identifiant mémorisé. */
    public static void fermerSession(Context context) {
        prefs(context).edit().remove(KEY_UTILISATEUR_ID).apply();
    }
}
