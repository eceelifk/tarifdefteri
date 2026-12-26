package com.tarifdefteri.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * SharedPreferences kullanarak kullanıcı oturum bilgilerini ve uygulama tercihlerini
 * cihazda kalıcı olarak yöneten yardımcı sınıf.
 */
public class SessionManager {

    private static final String PREF_NAME = "TarifDefteriPrefs";

    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_REMEMBER_ME = "remember_me";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_DEFAULT_CATEGORY = "default_category";
    private static final String KEY_LAST_SEARCH = "last_search";
    private static final String KEY_DARK_MODE = "dark_mode_enabled";

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    /**
     * Başarılı giriş sonrasında oturum bilgilerini SharedPreferences'a kaydeder.
     */
    public void createLoginSession(int userId, String fullName, String email, boolean rememberMe) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putBoolean(KEY_REMEMBER_ME, rememberMe);
        editor.putInt(KEY_USER_ID, userId);
        editor.putString(KEY_USER_NAME, fullName);
        editor.putString(KEY_USER_EMAIL, email);
        editor.apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public boolean isRememberMe() {
        return prefs.getBoolean(KEY_REMEMBER_ME, true);
    }

    public void setRememberMe(boolean rememberMe) {
        editor.putBoolean(KEY_REMEMBER_ME, rememberMe);
        editor.apply();
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "Şef");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        editor.putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled);
        editor.apply();
    }

    public String getDefaultCategory() {
        return prefs.getString(KEY_DEFAULT_CATEGORY, "Dessert");
    }

    public void setDefaultCategory(String category) {
        editor.putString(KEY_DEFAULT_CATEGORY, category);
        editor.apply();
    }

    public String getLastSearch() {
        return prefs.getString(KEY_LAST_SEARCH, "");
    }

    public void setLastSearch(String query) {
        editor.putString(KEY_LAST_SEARCH, query);
        editor.apply();
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        editor.putBoolean(KEY_DARK_MODE, enabled);
        editor.apply();
    }

    /**
     * Kullanıcı çıkış yaptığında oturum bilgilerini temizler (uygulama tercihleri korunur).
     */
    public void logout() {
        editor.putBoolean(KEY_IS_LOGGED_IN, false);
        editor.putBoolean(KEY_REMEMBER_ME, false);
        editor.remove(KEY_USER_ID);
        editor.remove(KEY_USER_NAME);
        editor.remove(KEY_USER_EMAIL);
        editor.apply();
    }
}
