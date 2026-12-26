package com.tarifdefteri.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.TarifDefteriApp;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.utils.NotificationHelper;
import com.tarifdefteri.app.utils.SessionManager;
import com.tarifdefteri.app.utils.TurkishTranslator;

/**
 * Profil ve ayarlar ekranı.
 * Kullanıcının tarif/favori sayılarını gösterir; bildirim, otomatik giriş, karanlık mod
 * ve açılış kategorisi tercihlerini yönetir.
 */
public class ProfileActivity extends AppCompatActivity {

    private static final String[] API_CATEGORIES = {
            "Dessert", "Chicken", "Pasta", "Beef", "Seafood", "Vegetarian", "Breakfast", "Starter"
    };

    private View rootView;
    private TextView tvInitials, tvName, tvEmail, tvStatMyRecipes, tvStatFavorites;
    private SwitchMaterial switchNotification, switchRememberMe, switchDarkMode;
    private Spinner spinnerDefaultCategory;
    private Button btnTestNotification, btnLogout;
    private BottomNavigationView bottomNav;

    private AppDatabase db;
    private SessionManager sessionManager;
    private boolean pendingTestNotification = false;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    if (pendingTestNotification) {
                        pendingTestNotification = false;
                        sendTestDinnerNotification();
                    } else {
                        NotificationHelper.scheduleDailyDinnerReminder(this);
                        Snackbar.make(rootView, "Günlük 18:00 yemek hatırlatıcısı açıldı.", Snackbar.LENGTH_SHORT)
                                .setAnchorView(bottomNav)
                                .show();
                    }
                } else {
                    pendingTestNotification = false;
                    Snackbar.make(rootView,
                            "Bildirim gösterebilmek için bildirim izni gereklidir.",
                            Snackbar.LENGTH_LONG)
                            .setAnchorView(bottomNav)
                            .show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        bindViews();
        populateProfileInfo();
        setupPreferences();
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.nav_profile);
        loadRecipeStats();
    }

    private void bindViews() {
        rootView = findViewById(R.id.rootProfile);
        tvInitials = findViewById(R.id.tvProfileInitials);
        tvName = findViewById(R.id.tvProfileName);
        tvEmail = findViewById(R.id.tvProfileEmail);
        tvStatMyRecipes = findViewById(R.id.tvStatMyRecipes);
        tvStatFavorites = findViewById(R.id.tvStatFavorites);
        switchNotification = findViewById(R.id.switchDailyNotification);
        switchRememberMe = findViewById(R.id.switchRememberMe);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        spinnerDefaultCategory = findViewById(R.id.spinnerDefaultCategory);
        btnTestNotification = findViewById(R.id.btnSendTestNotification);
        btnLogout = findViewById(R.id.btnLogout);
        bottomNav = findViewById(R.id.bottomNavProfile);
    }

    private void populateProfileInfo() {
        String name = sessionManager.getUserName();
        String email = sessionManager.getUserEmail();
        tvName.setText(name);
        tvEmail.setText(email);
        tvInitials.setText(name.isEmpty() ? "Ş" : String.valueOf(Character.toUpperCase(name.charAt(0))));
    }

    private void loadRecipeStats() {
        int userId = sessionManager.getUserId();
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int myCount = db.recipeDao().countUserCreatedRecipes(userId);
            int favCount = db.recipeDao().countFavoriteRecipes(userId);
            runOnUiThread(() -> {
                tvStatMyRecipes.setText(String.valueOf(myCount));
                tvStatFavorites.setText(String.valueOf(favCount));
            });
        });
    }

    // Kayıtlı tercihleri arayüze yükler ve değişiklik yapıldığında SharedPreferences'a kaydeder
    private void setupPreferences() {
        switchNotification.setChecked(sessionManager.isNotificationsEnabled());
        switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setNotificationsEnabled(isChecked);
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    pendingTestNotification = false;
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    NotificationHelper.scheduleDailyDinnerReminder(this);
                    Snackbar.make(rootView, "Günlük 18:00 yemek hatırlatıcısı açıldı.", Snackbar.LENGTH_SHORT)
                            .setAnchorView(bottomNav)
                            .show();
                }
            } else {
                NotificationHelper.cancelDailyDinnerReminder(this);
                Snackbar.make(rootView, "Günlük yemek hatırlatıcısı kapatıldı.", Snackbar.LENGTH_SHORT)
                        .setAnchorView(bottomNav)
                        .show();
            }
        });

        switchRememberMe.setChecked(sessionManager.isRememberMe());
        switchRememberMe.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setRememberMe(isChecked);
            Toast.makeText(this,
                    isChecked ? "Otomatik giriş etkinleştirildi" : "Otomatik giriş kapatıldı",
                    Toast.LENGTH_SHORT).show();
        });

        // Karanlık Mod (Dark Mode) tercihi - SharedPreferences + AppCompatDelegate
        switchDarkMode.setChecked(sessionManager.isDarkMode());
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked != sessionManager.isDarkMode()) {
                sessionManager.setDarkMode(isChecked);
                Toast.makeText(this,
                        isChecked ? "Karanlık mod açıldı 🌙" : "Aydınlık mod açıldı ☀️",
                        Toast.LENGTH_SHORT).show();
                TarifDefteriApp.applyTheme(isChecked);
            }
        });

        String[] turkishCategories = new String[API_CATEGORIES.length];
        for (int i = 0; i < API_CATEGORIES.length; i++) {
            turkishCategories[i] = TurkishTranslator.categoryToTurkish(API_CATEGORIES[i]);
        }

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                turkishCategories
        );
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDefaultCategory.setAdapter(catAdapter);

        String savedDefault = sessionManager.getDefaultCategory();
        for (int i = 0; i < API_CATEGORIES.length; i++) {
            if (API_CATEGORIES[i].equalsIgnoreCase(savedDefault)) {
                spinnerDefaultCategory.setSelection(i, false);
                break;
            }
        }

        spinnerDefaultCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String chosenApi = API_CATEGORIES[position];
                if (chosenApi.equalsIgnoreCase(sessionManager.getDefaultCategory())) {
                    return;
                }
                String chosenTr = turkishCategories[position];
                sessionManager.setDefaultCategory(chosenApi);
                Toast.makeText(ProfileActivity.this,
                        "Varsayılan açılış kategorisi: " + chosenTr,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnTestNotification.setOnClickListener(v -> checkPermissionAndSendNotification());

        btnLogout.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Çıkış Yap")
                .setMessage("Oturumunu kapatmak istediğine emin misin?")
                .setPositiveButton("Çıkış Yap", (dialog, which) -> {
                    sessionManager.logout();
                    Toast.makeText(this, "Oturum kapatıldı. Görüşmek üzere!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(ProfileActivity.this, WelcomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Vazgeç", null)
                .show());
    }

    private void checkPermissionAndSendNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                pendingTestNotification = true;
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        sendTestDinnerNotification();
    }

    private void sendTestDinnerNotification() {
        boolean sent = NotificationHelper.showDinnerNotification(
                this,
                "Akşam Yemeği Zamanı! 🍲",
                "Bugün ne pişirelim? Tarif Defteri'ni açıp yeni lezzetler keşfet!"
        );
        if (sent) {
            Snackbar.make(rootView, "Örnek yemek bildirimi gönderildi! Bildirim çubuğunu kontrol et.", Snackbar.LENGTH_SHORT)
                    .setAnchorView(bottomNav)
                    .show();
        }
    }

    private void setupBottomNavigation() {
        bottomNav.setSelectedItemId(R.id.nav_profile);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                return true;
            } else if (id == R.id.nav_discover) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_my_recipes) {
                Intent intent = new Intent(this, MyRecipesActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }
}
