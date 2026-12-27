/*
 * Projet : HabitFlow
 * Fichier : PasswordUtils.java
 * Description : Hachage des mots de passe (SHA-256 + sel aléatoire propre à
 *               chaque utilisateur) et vérification lors de la connexion
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 */
package com.emsi.habitflow.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Le mot de passe n'est JAMAIS stocké en clair : la base contient seulement
 * le sel (colonne {@code sel}) et l'empreinte SHA-256 de « sel + mot de passe »
 * (colonne {@code mot_de_passe_hash}).
 * <p>
 * Le sel, tiré au hasard pour chaque compte, garantit que deux utilisateurs
 * ayant le même mot de passe n'ont pas la même empreinte, et rend inutiles
 * les tables d'empreintes précalculées.
 * <p>
 * Remarque : un seul passage de SHA-256 est un minimum acceptable pour un TP.
 * En production, on utiliserait un algorithme volontairement lent et
 * paramétrable (PBKDF2, bcrypt ou Argon2) pour freiner les attaques par force brute.
 */
public final class PasswordUtils {

    /** Taille du sel en octets (128 bits). */
    public static final int SALT_BYTES = 16;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtils() {
    }

    /** Nouveau sel aléatoire (SecureRandom), encodé en hexadécimal (32 caractères). */
    public static String genererSel() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return toHex(salt);
    }

    /** Empreinte SHA-256 de « sel + mot de passe », en hexadécimal (64 caractères). */
    public static String hacher(String motDePasse, String sel) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(sel.getBytes(StandardCharsets.UTF_8));
            digest.update(motDePasse.getBytes(StandardCharsets.UTF_8));
            return toHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 est obligatoire sur toute plateforme Java / Android
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    /**
     * Vérifie un mot de passe saisi : on recalcule l'empreinte avec le sel
     * enregistré et on la compare à celle de la base (comparaison en temps
     * constant avec MessageDigest.isEqual).
     */
    public static boolean verifier(String motDePasse, String sel, String hashAttendu) {
        if (motDePasse == null || sel == null || hashAttendu == null) {
            return false;
        }
        byte[] calcule = hacher(motDePasse, sel).getBytes(StandardCharsets.UTF_8);
        byte[] attendu = hashAttendu.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(calcule, attendu);
    }

    private static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }
}
