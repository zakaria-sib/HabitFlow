/*
 * Projet : HabitFlow
 * Fichier : UserRepository.java
 * Description : Gestion des comptes en mémoire (authentification, inscription,
 *               utilisateur connecté)
 * Responsable(s) :
 * - SIBOUSSE Zakaria
 * - CHAFIQ Oussama
 * - ELJAATI Yahya
 * - LOUFRANI Youness
 */
package com.emsi.habitflow.data;

import androidx.annotation.Nullable;

import com.emsi.habitflow.model.User;

import java.util.List;

/**
 * Dépôt des comptes utilisateurs (Singleton, stockage en mémoire pour le TP1).
 */
public final class UserRepository {

    private static UserRepository instance;

    private final List<User> users;
    @Nullable
    private User currentUser;

    private UserRepository() {
        users = FakeData.createUsers();
    }

    public static synchronized UserRepository getInstance() {
        if (instance == null) {
            instance = new UserRepository();
        }
        return instance;
    }

    /** Vérifie les identifiants ; en cas de succès l'utilisateur devient l'utilisateur connecté. */
    @Nullable
    public User login(String email, String password) {
        User user = findByEmail(email);
        if (user != null && user.getPassword().equals(password)) {
            currentUser = user;
            return user;
        }
        return null;
    }

    public void logout() {
        currentUser = null;
    }

    @Nullable
    public User getCurrentUser() {
        return currentUser;
    }

    public boolean emailExists(String email) {
        return findByEmail(email) != null;
    }

    public void register(User user) {
        users.add(user);
    }

    @Nullable
    private User findByEmail(String email) {
        for (User u : users) {
            if (u.getEmail().equalsIgnoreCase(email)) {
                return u;
            }
        }
        return null;
    }
}
