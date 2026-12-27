/*
 * Projet : HabitFlow
 * Fichier : ProgressCalculator.java
 * Description : Calculs de progression d'une habitude à partir des dates de
 *               réalisation lues dans la table realisation : série actuelle,
 *               meilleure série, jours prévus / réalisés, taux
 * Responsable(s) :
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.util;

import com.emsi.habitflow.model.Habit;

import java.util.Calendar;
import java.util.Set;

/**
 * Logique pure (aucun accès à la base, aucune classe Android) : DatabaseHelper
 * lit les dates de réalisation ({@code yyyy-MM-dd}) puis délègue le calcul
 * à ces méthodes. On peut ainsi les tester avec des tests unitaires JVM en
 * leur passant une liste de dates et un « aujourd'hui » fixé.
 * <p>
 * Règles :
 * <ul>
 *   <li>seuls les jours prévus comptent (fréquence, jours cochés, date de début) ;</li>
 *   <li>un jour non prévu ne casse pas une série ;</li>
 *   <li>aujourd'hui non coché ne casse pas la série : la journée n'est pas finie.</li>
 * </ul>
 */
public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    /**
     * Série actuelle : nombre de jours prévus et réalisés consécutifs, en
     * remontant depuis aujourd'hui jusqu'au premier jour prévu manqué.
     */
    public static int calculerSerieActuelle(Habit habit, Set<String> datesFaites, Calendar aujourdHui) {
        Calendar jour = copyAtMidnight(aujourdHui);
        int serie = 0;
        boolean estAujourdHui = true;
        while (jour.getTimeInMillis() >= habit.getStartDate()) {
            if (habit.isScheduledOn(jour)) {
                if (datesFaites.contains(DateUtils.toDbDate(jour))) {
                    serie++;
                } else if (!estAujourdHui) {
                    break;
                }
            }
            estAujourdHui = false;
            jour.add(Calendar.DAY_OF_YEAR, -1);
        }
        return serie;
    }

    /** Meilleure série : plus longue suite de jours prévus réalisés depuis la date de début. */
    public static int calculerMeilleureSerie(Habit habit, Set<String> datesFaites, Calendar aujourdHui) {
        Calendar fin = copyAtMidnight(aujourdHui);
        Calendar jour = Calendar.getInstance();
        jour.setTimeInMillis(habit.getStartDate());
        DateUtils.atMidnight(jour);

        int meilleure = 0;
        int enCours = 0;
        while (!jour.after(fin)) {
            if (habit.isScheduledOn(jour)) {
                boolean estAujourdHui = jour.getTimeInMillis() == fin.getTimeInMillis();
                if (datesFaites.contains(DateUtils.toDbDate(jour))) {
                    enCours++;
                    meilleure = Math.max(meilleure, enCours);
                } else if (!estAujourdHui) {
                    enCours = 0;
                }
            }
            jour.add(Calendar.DAY_OF_YEAR, 1);
        }
        return meilleure;
    }

    /** Nombre de jours prévus sur les {@code nbJours} derniers jours (aujourd'hui inclus). */
    public static int compterJoursPrevus(Habit habit, Calendar aujourdHui, int nbJours) {
        Calendar jour = copyAtMidnight(aujourdHui);
        int prevus = 0;
        for (int i = 0; i < nbJours; i++) {
            if (habit.isScheduledOn(jour)) {
                prevus++;
            }
            jour.add(Calendar.DAY_OF_YEAR, -1);
        }
        return prevus;
    }

    /** Nombre de jours prévus ET réalisés sur les {@code nbJours} derniers jours. */
    public static int compterJoursFaits(Habit habit, Set<String> datesFaites, Calendar aujourdHui, int nbJours) {
        Calendar jour = copyAtMidnight(aujourdHui);
        int faits = 0;
        for (int i = 0; i < nbJours; i++) {
            if (habit.isScheduledOn(jour) && datesFaites.contains(DateUtils.toDbDate(jour))) {
                faits++;
            }
            jour.add(Calendar.DAY_OF_YEAR, -1);
        }
        return faits;
    }

    /** Taux de réalisation en pourcentage entier (0 si rien n'était prévu, 100 au maximum). */
    public static int calculerTaux(int faits, int prevus) {
        if (prevus <= 0) {
            return 0;
        }
        return Math.min(100, Math.round(faits * 100f / prevus));
    }

    private static Calendar copyAtMidnight(Calendar source) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(source.getTimeInMillis());
        return DateUtils.atMidnight(c);
    }
}
