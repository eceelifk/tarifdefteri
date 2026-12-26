package com.tarifdefteri.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.User;
import com.tarifdefteri.app.utils.NotificationHelper;
import com.tarifdefteri.app.utils.SessionManager;
import com.tarifdefteri.app.utils.StarterRecipesHelper;

/**
 * Kullanıcı giriş ekranı.
 * Girilen e-posta ve şifreyi kontrol eder, doğruysa oturumu kaydedip ana ekrana yönlendirir.
 */
public class LoginActivity extends AppCompatActivity {

    private View rootView;
    private EditText etEmail, etPassword;
    private CheckBox cbRememberMe;
    private Button btnLogin;
    private TextView tvGoToRegister;

    private AppDatabase db;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        NotificationHelper.createNotificationChannel(this);

        // Daha önce beni hatırla seçiliyse tekrar giriş sormadan devam et
        if (sessionManager.isLoggedIn() && sessionManager.isRememberMe()) {
            openMainActivity();
            return;
        }

        setContentView(R.layout.activity_login);

        db = AppDatabase.getInstance(this);
        seedDemoAccountIfNeeded();

        rootView = findViewById(R.id.rootLogin);
        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        btnLogin = findViewById(R.id.btnLogin);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);

        // Kayıt ekranından gelindiyse kullanıcı tekrar yazmasın diye e-postayı doldur
        String prefillEmail = getIntent().getStringExtra("prefill_email");
        if (prefillEmail != null && !prefillEmail.isEmpty()) {
            etEmail.setText(prefillEmail);
        }

        btnLogin.setOnClickListener(v -> attemptLogin());

        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    // İlk kurulumda demo hesabı yoksa örnek hesap ve başlangıç tariflerini veritabanına ekler
    private void seedDemoAccountIfNeeded() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            User existing = db.userDao().findByEmail("demo@tarifdefteri.com");
            if (existing == null) {
                long userId = db.userDao().insertUser(
                        new User("Elif Şef", "demo@tarifdefteri.com", "123456")
                );
                StarterRecipesHelper.seedForUser(db, (int) userId);
            }
        });
    }

    // Form alanlarını kontrol edip veritabanında kullanıcı eşleşmesine bakar
    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // Boş alan ve format kontrolleri
        if (email.isEmpty()) {
            etEmail.setError("E-posta adresi boş bırakılamaz");
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Geçerli bir e-posta adresi girin");
            etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Şifre boş bırakılamaz");
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Şifre en az 6 karakter olmalıdır");
            etPassword.requestFocus();
            return;
        }

        // Room sorgusunu ana thread'i dondurmamak için arka planda çalıştırıyoruz
        AppDatabase.databaseWriteExecutor.execute(() -> {
            User user = db.userDao().login(email, password);
            runOnUiThread(() -> {
                if (user != null) {
                    sessionManager.createLoginSession(
                            user.getId(),
                            user.getFullName(),
                            user.getEmail(),
                            cbRememberMe.isChecked()
                    );
                    if (sessionManager.isNotificationsEnabled()) {
                        NotificationHelper.scheduleDailyDinnerReminder(this);
                    }
                    Toast.makeText(this, "Hoş geldin, " + user.getFullName() + "!", Toast.LENGTH_SHORT).show();
                    openMainActivity();
                } else {
                    // Eşleşme yoksa kullanıcıya kayıt sayfasına geçebileceği bir uyarı göster
                    Snackbar.make(rootView,
                                    "E-posta veya şifre hatalı. Kayıtlı değilsen hesap oluşturabilirsin.",
                                    Snackbar.LENGTH_LONG)
                            .setAction("Kayıt Ol", v -> startActivity(new Intent(this, RegisterActivity.class)))
                            .show();
                }
            });
        });
    }

    // Giriş yapıldıktan sonra geri tuşuyla tekrar login ekranına dönülmesin diye stack'i temizliyoruz
    private void openMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
