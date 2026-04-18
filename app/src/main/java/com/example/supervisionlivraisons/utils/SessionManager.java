package com.example.supervisionlivraisons.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "SupervisionPrefs";
    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token) {
        prefs.edit().putString("token", token).apply();
    }
    public String getToken() { return prefs.getString("token", null); }

    public void saveRole(String role) {
        prefs.edit().putString("role", role).apply();
    }
    public String getRole() { return prefs.getString("role", null); }

    public void saveUserId(int id) {
        prefs.edit().putInt("userId", id).apply();
    }
    public int getUserId() { return prefs.getInt("userId", -1); }

    public void saveNom(String nom) {
        prefs.edit().putString("nom", nom).apply();
    }
    public String getNom() { return prefs.getString("nom", null); }

    public boolean isLoggedIn() { return getToken() != null; }

    public void clearSession() { prefs.edit().clear().apply(); }
    // Ajouter ces méthodes dans SessionManager.java
    public void saveEmail(String email) {
        prefs.edit().putString("email", email).apply();
    }

    public String getEmail() {
        return prefs.getString("email", "");
    }
}
