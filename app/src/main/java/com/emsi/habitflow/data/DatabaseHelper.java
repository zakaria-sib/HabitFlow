/*
 * Projet : HabitFlow
 * Fichier : DatabaseHelper.java
 * Description : Accès à la base SQLite habitflow.db (approche directe du
 *               chapitre 3) : création du schéma et des données initiales,
 *               méthodes CRUD des utilisateurs, habitudes et réalisations,
 *               requêtes de statistiques
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - ELJAATI Yahya
 */
package com.emsi.habitflow.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.model.HabitStats;
import com.emsi.habitflow.model.User;
import com.emsi.habitflow.util.DateUtils;
import com.emsi.habitflow.util.PasswordUtils;
import com.emsi.habitflow.util.ProgressCalculator;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Point d'accès UNIQUE à la base de données : aucune activité n'écrit de SQL.
 * <p>
 * Règles suivies (chapitre 3 — Persistance des données) :
 * <ul>
 *   <li>écriture : getWritableDatabase() + ContentValues + insert() / update() / delete(),
 *       en renvoyant à l'appelant la valeur de retour (id ou -1, nombre de lignes) ;</li>
 *   <li>lecture : getReadableDatabase() + rawQuery() ou query() ;</li>
 *   <li>requêtes paramétrées uniquement ({@code WHERE x = ?} + selectionArgs) :
 *       aucune saisie de l'utilisateur n'est concaténée dans le SQL ;</li>
 *   <li>toute requête destinée à un SimpleCursorAdapter renvoie une colonne {@code _id} ;</li>
 *   <li>tout Cursor parcouru ici est fermé (close()) ; un Cursor renvoyé à une
 *       activité appartient à son adaptateur, qui le fermera (changeCursor()).</li>
 * </ul>
 * <p>
 * Singleton : plusieurs activités utilisent la base en même temps, elles
 * partagent donc une seule instance construite avec getApplicationContext()
 * (pas de fuite d'une activité). Contrairement à l'exemple du cours, on
 * n'appelle PAS close() sur ce helper dans le onDestroy() d'une activité :
 * l'instance étant partagée, la fermer couperait l'accès à la base pour les
 * autres activités encore ouvertes. Android la libère à la fin du processus.
 * <p>
 * TODO multithreading : exécuter hors du thread UI. Toutes les méthodes
 * publiques ci-dessous sont aujourd'hui appelées sur le thread principal ;
 * comme elles sont regroupées ici, il suffira de les appeler depuis un thread
 * secondaire (étape « multithreading » du cahier des charges).
 */
public final class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "habitflow.db";
    public static final int DB_VERSION = 1;

    // --- Table utilisateur -----------------------------------------------------
    public static final String TABLE_UTILISATEUR = "utilisateur";
    public static final String COL_ID = "id";
    public static final String COL_NOM_COMPLET = "nom_complet";
    public static final String COL_EMAIL = "email";
    public static final String COL_MOT_DE_PASSE_HASH = "mot_de_passe_hash";
    public static final String COL_SEL = "sel";
    public static final String COL_OBJECTIF_PRINCIPAL = "objectif_principal";
    public static final String COL_RAPPEL_DEFAUT = "rappel_defaut";
    public static final String COL_NOTIFICATIONS = "notifications";

    // --- Table habitude ----------------------------------------------------------
    public static final String TABLE_HABITUDE = "habitude";
    public static final String COL_UTILISATEUR_ID = "utilisateur_id";
    public static final String COL_NOM = "nom";
    public static final String COL_CATEGORIE = "categorie";
    public static final String COL_FREQUENCE = "frequence";
    public static final String COL_JOURS = "jours";
    public static final String COL_OBJECTIF_VALEUR = "objectif_valeur";
    public static final String COL_OBJECTIF_UNITE = "objectif_unite";
    public static final String COL_OBJECTIF_SERIE = "objectif_serie";
    public static final String COL_RAPPEL_ACTIF = "rappel_actif";
    public static final String COL_HEURE_RAPPEL = "heure_rappel";
    public static final String COL_DATE_DEBUT = "date_debut";

    // --- Table realisation ---------------------------------------------------------
    public static final String TABLE_REALISATION = "realisation";
    public static final String COL_HABITUDE_ID = "habitude_id";
    public static final String COL_DATE = "date";

    // --- Colonnes calculées par les requêtes --------------------------------------
    /** Identifiant exigé par SimpleCursorAdapter / CursorAdapter. */
    public static final String COL_ROW_ID = "_id";
    /** 1 si l'habitude a une réalisation à la date du jour, sinon 0. */
    public static final String COL_FAIT_AUJOURDHUI = "fait_aujourdhui";
    /** Nombre de réalisations d'une habitude sur la période (COUNT ... GROUP BY). */
    public static final String COL_NB_FAITS = "nb_faits";

    // --- Schéma ------------------------------------------------------------------------
    private static final String SQL_CREATE_UTILISATEUR =
            "CREATE TABLE " + TABLE_UTILISATEUR + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_NOM_COMPLET + " TEXT NOT NULL, "
                    + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                    + COL_MOT_DE_PASSE_HASH + " TEXT NOT NULL, "
                    + COL_SEL + " TEXT NOT NULL, "
                    + COL_OBJECTIF_PRINCIPAL + " TEXT NOT NULL, "
                    + COL_RAPPEL_DEFAUT + " TEXT NOT NULL DEFAULT '08:00', "
                    + COL_NOTIFICATIONS + " INTEGER NOT NULL DEFAULT 1)";

    private static final String SQL_CREATE_HABITUDE =
            "CREATE TABLE " + TABLE_HABITUDE + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_UTILISATEUR_ID + " INTEGER NOT NULL REFERENCES "
                    + TABLE_UTILISATEUR + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + COL_NOM + " TEXT NOT NULL, "
                    + COL_CATEGORIE + " TEXT NOT NULL, "
                    + COL_FREQUENCE + " TEXT NOT NULL, "                 // 'DAILY' ou 'WEEKLY'
                    + COL_JOURS + " TEXT NOT NULL, "                     // ex. '1010100' (lundi -> dimanche)
                    + COL_OBJECTIF_VALEUR + " INTEGER NOT NULL CHECK (" + COL_OBJECTIF_VALEUR + " > 0), "
                    + COL_OBJECTIF_UNITE + " TEXT NOT NULL, "
                    + COL_OBJECTIF_SERIE + " INTEGER NOT NULL CHECK (" + COL_OBJECTIF_SERIE + " > 0), "
                    + COL_RAPPEL_ACTIF + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_HEURE_RAPPEL + " TEXT, "                       // 'HH:mm'
                    + COL_DATE_DEBUT + " TEXT NOT NULL)";                // 'yyyy-MM-dd'

    private static final String SQL_CREATE_REALISATION =
            "CREATE TABLE " + TABLE_REALISATION + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_HABITUDE_ID + " INTEGER NOT NULL REFERENCES "
                    + TABLE_HABITUDE + "(" + COL_ID + ") ON DELETE CASCADE, "
                    + COL_DATE + " TEXT NOT NULL, "                      // 'yyyy-MM-dd'
                    + "UNIQUE (" + COL_HABITUDE_ID + ", " + COL_DATE + "))";

    /** Colonnes d'une habitude, avec id renommé en _id (alias h = table habitude). */
    private static final String SELECT_HABITUDE =
            "SELECT h." + COL_ID + " AS " + COL_ROW_ID + ", h." + COL_NOM + ", h." + COL_CATEGORIE
                    + ", h." + COL_FREQUENCE + ", h." + COL_JOURS + ", h." + COL_OBJECTIF_VALEUR
                    + ", h." + COL_OBJECTIF_UNITE + ", h." + COL_OBJECTIF_SERIE
                    + ", h." + COL_RAPPEL_ACTIF + ", h." + COL_HEURE_RAPPEL + ", h." + COL_DATE_DEBUT;

    /** Colonnes lues pour un utilisateur (jamais le hash ni le sel). */
    private static final String[] USER_COLUMNS = {
            COL_ID, COL_NOM_COMPLET, COL_EMAIL, COL_OBJECTIF_PRINCIPAL, COL_RAPPEL_DEFAUT, COL_NOTIFICATIONS
    };

    private static DatabaseHelper instance;

    /** Instance partagée par toutes les activités (contexte de l'application). */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // =================================================================================
    // Cycle de vie de la base
    // =================================================================================

    /** Appelée à chaque ouverture : SQLite n'applique les clés étrangères (ON DELETE CASCADE) que si on les active. */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    /** Appelée une seule fois, quand le fichier habitflow.db n'existe pas encore. */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_UTILISATEUR);
        db.execSQL(SQL_CREATE_HABITUDE);
        db.execSQL(SQL_CREATE_REALISATION);
        insererDonneesInitiales(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 : aucune migration nécessaire
    }

    /**
     * Données initiales : compte de démo, habitudes du TP1 et historique de
     * réalisations crédible, calculé par rapport à la date du jour.
     * On utilise le paramètre {@code db} (et non getWritableDatabase(), qui
     * rappellerait onCreate) ; SQLiteOpenHelper exécute déjà onCreate() dans
     * une transaction, toutes ces insertions sont donc validées d'un bloc.
     */
    private void insererDonneesInitiales(SQLiteDatabase db) {
        String sel = PasswordUtils.genererSel();
        ContentValues user = new ContentValues();
        user.put(COL_NOM_COMPLET, FakeData.DEMO_NAME);
        user.put(COL_EMAIL, FakeData.DEMO_EMAIL);
        user.put(COL_MOT_DE_PASSE_HASH, PasswordUtils.hacher(FakeData.DEMO_PASSWORD, sel));
        user.put(COL_SEL, sel);
        user.put(COL_OBJECTIF_PRINCIPAL, User.goalCode(FakeData.DEMO_GOAL));
        user.put(COL_RAPPEL_DEFAUT, FakeData.DEMO_REMINDER);
        user.put(COL_NOTIFICATIONS, 1);
        long demoId = db.insert(TABLE_UTILISATEUR, null, user);

        for (int i = 0; i < FakeData.habitCount(); i++) {
            Habit habit = FakeData.habit(i);
            long habitId = db.insert(TABLE_HABITUDE, null, toContentValues(demoId, habit));
            for (int daysAgo = FakeData.HISTORY_DAYS - 1; daysAgo >= 0; daysAgo--) {
                Calendar day = DateUtils.daysAgo(daysAgo);
                if (habit.isScheduledOn(day) && FakeData.isDone(i, daysAgo)) {
                    ContentValues done = new ContentValues();
                    done.put(COL_HABITUDE_ID, habitId);
                    done.put(COL_DATE, DateUtils.toDbDate(day));
                    db.insert(TABLE_REALISATION, null, done);
                }
            }
        }
    }

    // =================================================================================
    // Utilisateurs
    // =================================================================================

    /**
     * Inscription : INSERT d'un utilisateur. Le mot de passe est haché avec un
     * sel aléatoire ; seuls le sel et l'empreinte sont enregistrés.
     *
     * @return l'identifiant du compte, ou -1 en cas d'échec (notamment e-mail
     * déjà utilisé : la contrainte UNIQUE fait échouer insert())
     */
    public long ajouterUtilisateur(String nomComplet, String email, String motDePasse, int objectif) {
        SQLiteDatabase db = getWritableDatabase();
        String sel = PasswordUtils.genererSel();
        ContentValues values = new ContentValues();
        values.put(COL_NOM_COMPLET, nomComplet);
        values.put(COL_EMAIL, normaliserEmail(email));
        values.put(COL_MOT_DE_PASSE_HASH, PasswordUtils.hacher(motDePasse, sel));
        values.put(COL_SEL, sel);
        values.put(COL_OBJECTIF_PRINCIPAL, User.goalCode(objectif));
        // rappel_defaut et notifications : valeurs DEFAULT du schéma ('08:00', 1)
        return db.insert(TABLE_UTILISATEUR, null, values);
    }

    /** Recherche d'un compte par e-mail avec query() (null si aucun). */
    @Nullable
    public User trouverUtilisateur(String email) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_UTILISATEUR, USER_COLUMNS,
                COL_EMAIL + " = ?", new String[]{normaliserEmail(email)},
                null, null, null);
        try {
            return cursor.moveToFirst() ? lireUtilisateur(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    /** Lecture du compte connecté (identifiant mémorisé dans la session). */
    @Nullable
    public User trouverUtilisateurParId(long utilisateurId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " + TextUtils.join(", ", USER_COLUMNS) + " FROM " + TABLE_UTILISATEUR
                + " WHERE " + COL_ID + " = ?", new String[]{String.valueOf(utilisateurId)});
        try {
            return cursor.moveToFirst() ? lireUtilisateur(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    /**
     * Connexion : lit le sel et l'empreinte du compte (query()), recalcule
     * l'empreinte du mot de passe saisi et compare.
     *
     * @return l'utilisateur si les identifiants sont corrects, sinon null
     */
    @Nullable
    public User authentifier(String email, String motDePasse) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_UTILISATEUR,
                new String[]{COL_ID, COL_MOT_DE_PASSE_HASH, COL_SEL},
                COL_EMAIL + " = ?", new String[]{normaliserEmail(email)},
                null, null, null);
        long id = -1;
        try {
            if (cursor.moveToFirst()) {
                String hash = cursor.getString(cursor.getColumnIndexOrThrow(COL_MOT_DE_PASSE_HASH));
                String sel = cursor.getString(cursor.getColumnIndexOrThrow(COL_SEL));
                if (PasswordUtils.verifier(motDePasse, sel, hash)) {
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
                }
            }
        } finally {
            cursor.close();
        }
        return id == -1 ? null : trouverUtilisateurParId(id);
    }

    /**
     * Profil : UPDATE de l'heure de rappel par défaut et de l'option notifications.
     *
     * @return nombre de lignes modifiées (1 si succès)
     */
    public int modifierParametresUtilisateur(long utilisateurId, int heure, int minute, boolean notifications) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_RAPPEL_DEFAUT, DateUtils.toDbTime(heure, minute));
        values.put(COL_NOTIFICATIONS, notifications ? 1 : 0);
        return db.update(TABLE_UTILISATEUR, values, COL_ID + " = ?",
                new String[]{String.valueOf(utilisateurId)});
    }

    /** E-mail sans espaces et en minuscules : « Demo@EMSI.ma » et « demo@emsi.ma » sont le même compte. */
    private static String normaliserEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static User lireUtilisateur(Cursor c) {
        User user = new User(
                c.getLong(c.getColumnIndexOrThrow(COL_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_NOM_COMPLET)),
                c.getString(c.getColumnIndexOrThrow(COL_EMAIL)),
                User.goalIndex(c.getString(c.getColumnIndexOrThrow(COL_OBJECTIF_PRINCIPAL))));
        int[] time = DateUtils.fromDbTime(c.getString(c.getColumnIndexOrThrow(COL_RAPPEL_DEFAUT)), new int[]{8, 0});
        user.setDefaultReminder(time[0], time[1]);
        user.setNotificationsEnabled(c.getInt(c.getColumnIndexOrThrow(COL_NOTIFICATIONS)) == 1);
        return user;
    }

    // =================================================================================
    // Habitudes : CRUD
    // =================================================================================

    /**
     * INSERT d'une habitude appartenant à l'utilisateur connecté.
     *
     * @return l'identifiant de la nouvelle ligne, ou -1 en cas d'échec
     */
    public long ajouterHabitude(long utilisateurId, Habit habit) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(TABLE_HABITUDE, null, toContentValues(utilisateurId, habit));
    }

    /**
     * Liste des habitudes de l'utilisateur pour le SimpleCursorAdapter de
     * l'accueil, avec la colonne _id et la colonne calculée fait_aujourdhui.
     * Le Cursor renvoyé appartient à l'adaptateur : l'appelant ne le ferme pas.
     *
     * @param categorie code de catégorie (ex. « SANTE ») ou null pour toutes
     */
    public Cursor afficherHabitudes(long utilisateurId, @Nullable String categorie) {
        SQLiteDatabase db = getReadableDatabase();
        String sql = SELECT_HABITUDE + ", EXISTS (SELECT 1 FROM " + TABLE_REALISATION + " r"
                + " WHERE r." + COL_HABITUDE_ID + " = h." + COL_ID + " AND r." + COL_DATE + " = ?)"
                + " AS " + COL_FAIT_AUJOURDHUI
                + " FROM " + TABLE_HABITUDE + " h"
                + " WHERE h." + COL_UTILISATEUR_ID + " = ?";
        String today = DateUtils.todayDb();
        String userArg = String.valueOf(utilisateurId);
        if (categorie == null) {
            return db.rawQuery(sql + " ORDER BY h." + COL_NOM + " COLLATE NOCASE",
                    new String[]{today, userArg});
        }
        // Filtre du Spinner : la catégorie est passée en paramètre (?), jamais concaténée
        return db.rawQuery(sql + " AND h." + COL_CATEGORIE + " = ? ORDER BY h." + COL_NOM + " COLLATE NOCASE",
                new String[]{today, userArg, categorie});
    }

    /** Lecture d'une habitude par son identifiant (null si absente ou d'un autre utilisateur). */
    @Nullable
    public Habit trouverHabitude(long habitudeId, long utilisateurId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(SELECT_HABITUDE + " FROM " + TABLE_HABITUDE + " h"
                        + " WHERE h." + COL_ID + " = ? AND h." + COL_UTILISATEUR_ID + " = ?",
                new String[]{String.valueOf(habitudeId), String.valueOf(utilisateurId)});
        try {
            return cursor.moveToFirst() ? lireHabitude(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    /**
     * UPDATE d'une habitude (identifiée par habit.getId()) de l'utilisateur.
     *
     * @return nombre de lignes modifiées (1 si succès, 0 sinon)
     */
    public int modifierHabitude(long utilisateurId, Habit habit) {
        SQLiteDatabase db = getWritableDatabase();
        return db.update(TABLE_HABITUDE, toContentValues(utilisateurId, habit),
                COL_ID + " = ? AND " + COL_UTILISATEUR_ID + " = ?",
                new String[]{String.valueOf(habit.getId()), String.valueOf(utilisateurId)});
    }

    /**
     * DELETE d'une habitude. Ses réalisations sont supprimées automatiquement
     * par la clé étrangère ON DELETE CASCADE (activée dans onConfigure()).
     *
     * @return nombre de lignes supprimées (1 si succès, 0 sinon)
     */
    public int supprimerHabitude(long habitudeId, long utilisateurId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_HABITUDE, COL_ID + " = ? AND " + COL_UTILISATEUR_ID + " = ?",
                new String[]{String.valueOf(habitudeId), String.valueOf(utilisateurId)});
    }

    /** Nombre d'habitudes de l'utilisateur (COUNT). */
    public int compterHabitudes(long utilisateurId) {
        return countQuery("SELECT COUNT(*) FROM " + TABLE_HABITUDE + " WHERE " + COL_UTILISATEUR_ID + " = ?",
                String.valueOf(utilisateurId));
    }

    /** Nombre d'habitudes de l'utilisateur réalisées aujourd'hui (COUNT + jointure). */
    public int compterRealiseesAujourdhui(long utilisateurId) {
        return countQuery("SELECT COUNT(*) FROM " + TABLE_REALISATION + " r"
                        + " JOIN " + TABLE_HABITUDE + " h ON h." + COL_ID + " = r." + COL_HABITUDE_ID
                        + " WHERE h." + COL_UTILISATEUR_ID + " = ? AND r." + COL_DATE + " = ?",
                String.valueOf(utilisateurId), DateUtils.todayDb());
    }

    // =================================================================================
    // Réalisations (« fait aujourd'hui »)
    // =================================================================================

    /**
     * Coche une habitude pour une date : INSERT dans realisation.
     *
     * @return identifiant de la réalisation, ou -1 (ex. déjà cochée : contrainte UNIQUE)
     */
    public long ajouterRealisation(long habitudeId, String date) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_HABITUDE_ID, habitudeId);
        values.put(COL_DATE, date);
        return db.insert(TABLE_REALISATION, null, values);
    }

    /**
     * Décoche une habitude pour une date : DELETE dans realisation.
     *
     * @return nombre de lignes supprimées
     */
    public int supprimerRealisation(long habitudeId, String date) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_REALISATION, COL_HABITUDE_ID + " = ? AND " + COL_DATE + " = ?",
                new String[]{String.valueOf(habitudeId), date});
    }

    /**
     * Dates (yyyy-MM-dd) de toutes les réalisations d'une habitude.
     * Parcours manuel du Cursor (moveToNext + getColumnIndexOrThrow) puis close().
     */
    public Set<String> lireDatesRealisees(long habitudeId) {
        Set<String> dates = new HashSet<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " + COL_DATE + " FROM " + TABLE_REALISATION
                + " WHERE " + COL_HABITUDE_ID + " = ?", new String[]{String.valueOf(habitudeId)});
        try {
            int dateIndex = cursor.getColumnIndexOrThrow(COL_DATE);
            while (cursor.moveToNext()) {
                dates.add(cursor.getString(dateIndex));
            }
        } finally {
            cursor.close(); // Cursor parcouru ici : on le ferme nous-mêmes
        }
        return dates;
    }

    /** Série actuelle calculée à partir de la table realisation. */
    public int calculerSerieActuelle(Habit habit) {
        return ProgressCalculator.calculerSerieActuelle(habit, lireDatesRealisees(habit.getId()),
                Calendar.getInstance());
    }

    // =================================================================================
    // Statistiques
    // =================================================================================

    /**
     * Statistiques de chaque habitude de l'utilisateur sur les {@code nbJours}
     * derniers jours (aujourd'hui inclus) :
     * <ul>
     *   <li>jours réalisés : COUNT des réalisations de la période, regroupées
     *       par habitude (LEFT JOIN + GROUP BY : une habitude sans réalisation
     *       apparaît avec 0) ;</li>
     *   <li>jours prévus : déduits de la fréquence, des jours cochés et de la
     *       date de début (ProgressCalculator) ;</li>
     *   <li>série actuelle : calculée depuis la table realisation.</li>
     * </ul>
     */
    public List<HabitStats> calculerStatistiques(long utilisateurId, int nbJours) {
        Calendar today = Calendar.getInstance();
        String debutPeriode = DateUtils.toDbDate(DateUtils.daysAgo(nbJours - 1));
        String finPeriode = DateUtils.toDbDate(today);

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(SELECT_HABITUDE + ", COUNT(r." + COL_ID + ") AS " + COL_NB_FAITS
                        + " FROM " + TABLE_HABITUDE + " h"
                        + " LEFT JOIN " + TABLE_REALISATION + " r ON r." + COL_HABITUDE_ID + " = h." + COL_ID
                        + " AND r." + COL_DATE + " >= ? AND r." + COL_DATE + " <= ?"
                        + " AND r." + COL_DATE + " >= h." + COL_DATE_DEBUT
                        + " WHERE h." + COL_UTILISATEUR_ID + " = ?"
                        + " GROUP BY h." + COL_ID
                        + " ORDER BY h." + COL_NOM + " COLLATE NOCASE",
                new String[]{debutPeriode, finPeriode, String.valueOf(utilisateurId)});

        List<HabitStats> stats = new ArrayList<>();
        try {
            int nbFaitsIndex = cursor.getColumnIndexOrThrow(COL_NB_FAITS);
            while (cursor.moveToNext()) {
                Habit habit = lireHabitude(cursor);
                int prevus = ProgressCalculator.compterJoursPrevus(habit, today, nbJours);
                // Une case cochée un jour non prévu ne doit pas dépasser 100 %
                int faits = Math.min(cursor.getInt(nbFaitsIndex), prevus);
                stats.add(new HabitStats(habit.getId(), habit.getName(), faits, prevus,
                        ProgressCalculator.calculerTaux(faits, prevus), calculerSerieActuelle(habit)));
            }
        } finally {
            cursor.close();
        }
        return stats;
    }

    // =================================================================================
    // Conversions Cursor / ContentValues <-> modèle
    // =================================================================================

    /** Lit l'habitude de la ligne courante d'un Cursor produit par SELECT_HABITUDE. */
    public static Habit lireHabitude(Cursor c) {
        Habit h = new Habit();
        h.setId(c.getLong(c.getColumnIndexOrThrow(COL_ROW_ID)));
        h.setName(c.getString(c.getColumnIndexOrThrow(COL_NOM)));
        h.setCategoryIndex(Habit.indexOfCode(Habit.CATEGORY_CODES,
                c.getString(c.getColumnIndexOrThrow(COL_CATEGORIE)), Habit.CATEGORY_CODES.length - 1));
        h.setFrequency(Habit.indexOfCode(Habit.FREQUENCY_CODES,
                c.getString(c.getColumnIndexOrThrow(COL_FREQUENCE)), Habit.FREQUENCY_DAILY));
        h.setDaysMask(c.getString(c.getColumnIndexOrThrow(COL_JOURS)));
        h.setTarget(c.getInt(c.getColumnIndexOrThrow(COL_OBJECTIF_VALEUR)));
        h.setUnitIndex(Habit.indexOfCode(Habit.UNIT_CODES,
                c.getString(c.getColumnIndexOrThrow(COL_OBJECTIF_UNITE)), Habit.UNIT_CODES.length - 1));
        h.setStreakGoal(c.getInt(c.getColumnIndexOrThrow(COL_OBJECTIF_SERIE)));
        h.setReminderEnabled(c.getInt(c.getColumnIndexOrThrow(COL_RAPPEL_ACTIF)) == 1);
        int reminderIndex = c.getColumnIndexOrThrow(COL_HEURE_RAPPEL);
        int[] time = DateUtils.fromDbTime(c.isNull(reminderIndex) ? null : c.getString(reminderIndex),
                new int[]{8, 0});
        h.setReminderHour(time[0]);
        h.setReminderMinute(time[1]);
        h.setStartDate(DateUtils.fromDbDate(c.getString(c.getColumnIndexOrThrow(COL_DATE_DEBUT))));
        return h;
    }

    private static ContentValues toContentValues(long utilisateurId, Habit habit) {
        ContentValues values = new ContentValues();
        values.put(COL_UTILISATEUR_ID, utilisateurId);
        values.put(COL_NOM, habit.getName());
        values.put(COL_CATEGORIE, Habit.codeAt(Habit.CATEGORY_CODES, habit.getCategoryIndex()));
        values.put(COL_FREQUENCE, Habit.codeAt(Habit.FREQUENCY_CODES, habit.getFrequency()));
        values.put(COL_JOURS, habit.getDaysMask());
        values.put(COL_OBJECTIF_VALEUR, habit.getTarget());
        values.put(COL_OBJECTIF_UNITE, Habit.codeAt(Habit.UNIT_CODES, habit.getUnitIndex()));
        values.put(COL_OBJECTIF_SERIE, habit.getStreakGoal());
        values.put(COL_RAPPEL_ACTIF, habit.isReminderEnabled() ? 1 : 0);
        if (habit.isReminderEnabled()) {
            values.put(COL_HEURE_RAPPEL, DateUtils.toDbTime(habit.getReminderHour(), habit.getReminderMinute()));
        } else {
            values.putNull(COL_HEURE_RAPPEL);
        }
        values.put(COL_DATE_DEBUT, DateUtils.toDbDate(habit.getStartDate()));
        return values;
    }

    /** Exécute un SELECT COUNT(*) paramétré et renvoie le nombre (Cursor fermé). */
    private int countQuery(String sql, String... args) {
        Cursor cursor = getReadableDatabase().rawQuery(sql, args);
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }
}
