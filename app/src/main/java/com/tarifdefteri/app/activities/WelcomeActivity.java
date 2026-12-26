package com.tarifdefteri.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.tarifdefteri.app.R;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.User;
import com.tarifdefteri.app.utils.NotificationHelper;
import com.tarifdefteri.app.utils.SessionManager;
import com.tarifdefteri.app.utils.StarterRecipesHelper;

/**
 * Uygulama açıldığında ilk gelen karşılama ekranı.
 * Kullanıcı daha önce "Beni Hatırla" ile giriş yaptıysa doğrudan ana ekrana geçer,
 * yapmadıysa hızlı demo başlangıcı, giriş veya kayıt seçeneklerini gösterir.
 */
public class WelcomeActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        // Bildirim kanalını uygulama ilk açıldığında hazır hale getiriyoruz
        NotificationHelper.createNotificationChannel(this);

        // Oturum açık ve beni hatırla seçiliyse karşılama ekranını atla
        if (sessionManager.isLoggedIn() && sessionManager.isRememberMe()) {
            openMainActivity();
            return;
        }

        setContentView(R.layout.activity_welcome);
        db = AppDatabase.getInstance(this);

        View hero = findViewById(R.id.layoutWelcomeHero);
        View featuresCard = findViewById(R.id.cardWelcomeFeatures);
        View actions = findViewById(R.id.layoutWelcomeActions);

        // Ekran elemanlarını sırayla fade-in animasyonuyla getir
        animateEntrance(hero, 0);
        animateEntrance(featuresCard, 120);
        animateEntrance(actions, 220);

        Button btnExplore = findViewById(R.id.btnWelcomeExplore);
        Button btnLogin = findViewById(R.id.btnWelcomeLogin);
        Button btnRegister = findViewById(R.id.btnWelcomeRegister);

        btnExplore.setOnClickListener(v -> quickStartWithDemoAccount());

        btnLogin.setOnClickListener(v ->
                startActivity(new Intent(WelcomeActivity.this, LoginActivity.class)));

        btnRegister.setOnClickListener(v ->
                startActivity(new Intent(WelcomeActivity.this, RegisterActivity.class)));
    }

    // View'i aşağıdan yukarı hafifçe kaydırarak görünür yapar
    private void animateEntrance(View view, long delayMs) {
        view.setAlpha(0f);
        view.setTranslationY(28f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(420)
                .start();
    }

    // Hemen denemek isteyen kullanıcı için örnek hesabı oluşturup oturum açar
    private void quickStartWithDemoAccount() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            User demoUser = db.userDao().findByEmail("demo@tarifdefteri.com");
            if (demoUser == null) {
                long newId = db.userDao().insertUser(
                        new User("Elif Şef", "demo@tarifdefteri.com", "123456")
                );
                StarterRecipesHelper.seedForUser(db, (int) newId);
                demoUser = db.userDao().findByEmail("demo@tarifdefteri.com");
            } else {
                StarterRecipesHelper.seedForUser(db, demoUser.getId());
            }

            final User readyUser = demoUser;
            runOnUiThread(() -> {
                if (readyUser != null) {
                    sessionManager.createLoginSession(
                            readyUser.getId(),
                            readyUser.getFullName(),
                            readyUser.getEmail(),
                            false
                    );
                    if (sessionManager.isNotificationsEnabled()) {
                        NotificationHelper.scheduleDailyDinnerReminder(this);
                    }
                    Toast.makeText(this, "Hoş geldin! Tarifler hazır 🍲", Toast.LENGTH_SHORT).show();
                    openMainActivity();
                }
            });
        });
    }

    private void openMainActivity() {
        Intent intent = new Intent(WelcomeActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
