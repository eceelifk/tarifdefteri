package com.tarifdefteri.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.User;
import com.tarifdefteri.app.utils.StarterRecipesHelper;

/**
 * Yeni kullanıcı kayıt ekranı.
 * Kullanıcının girdiği bilgileri doğrulayıp veritabanına kaydeder ve giriş ekranına yönlendirir.
 */
public class RegisterActivity extends AppCompatActivity {

    private View rootView;
    private EditText etName, etEmail, etPassword, etPasswordConfirm;
    private Button btnRegister;
    private TextView tvGoToLogin;
    private ImageButton btnBack;

    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = AppDatabase.getInstance(this);

        rootView = findViewById(R.id.rootRegister);
        etName = findViewById(R.id.etRegisterName);
        etEmail = findViewById(R.id.etRegisterEmail);
        etPassword = findViewById(R.id.etRegisterPassword);
        etPasswordConfirm = findViewById(R.id.etRegisterPasswordConfirm);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
        btnBack = findViewById(R.id.btnRegisterBack);

        btnBack.setOnClickListener(v -> finish());
        tvGoToLogin.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> attemptRegister());
    }

    // Form alanlarını tek tek kontrol eder, e-posta daha önce alınmadıysa yeni kaydı oluşturur
    private void attemptRegister() {
        String fullName = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String passwordConfirm = etPasswordConfirm.getText().toString().trim();

        // Alan uzunluğu ve şifre eşleşme kontrolleri
        if (fullName.length() < 3) {
            etName.setError("Ad Soyad en az 3 karakter olmalıdır");
            etName.requestFocus();
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Geçerli bir e-posta adresi girin");
            etEmail.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Şifre en az 6 karakter olmalıdır");
            etPassword.requestFocus();
            return;
        }
        if (!password.equals(passwordConfirm)) {
            etPasswordConfirm.setError("Şifreler birbiriyle eşleşmiyor");
            etPasswordConfirm.requestFocus();
            return;
        }

        // Aynı e-posta ile ikinci kayıt açılmasını önlemek için önce veritabanında arıyoruz
        AppDatabase.databaseWriteExecutor.execute(() -> {
            User existing = db.userDao().findByEmail(email);
            if (existing != null) {
                runOnUiThread(() -> Snackbar.make(
                        rootView,
                        "Bu e-posta adresi zaten kayıtlı. Giriş yapmayı deneyin.",
                        Snackbar.LENGTH_LONG
                ).show());
                return;
            }

            long newUserId = db.userDao().insertUser(new User(fullName, email, password));
            // Yeni hesap boş başlamasın diye 3 örnek tarif ekliyoruz
            StarterRecipesHelper.seedForUser(db, (int) newUserId);

            runOnUiThread(() -> {
                Toast.makeText(this, "Kayıt başarılı! Şimdi giriş yapabilirsiniz.", Toast.LENGTH_LONG).show();
                // Giriş ekranına e-postayı göndererek tekrar yazma zahmetini azaltıyoruz
                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                intent.putExtra("prefill_email", email);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            });
        });
    }
}
