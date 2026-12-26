package com.tarifdefteri.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.tarifdefteri.app.utils.SessionManager;

/**
 * Uygulama başlatıldığında SharedPreferences üzerindeki Karanlık Mod (Dark Mode)
 * tercihini tüm Activity'ler açılmadan önce uygulayan Application sınıfı.
 */
public class TarifDefteriApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SessionManager sessionManager = new SessionManager(this);
        applyTheme(sessionManager.isDarkMode());
    }

    public static void applyTheme(boolean isDarkMode) {
        AppCompatDelegate.setDefaultNightMode(
                isDarkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );
    }
}
