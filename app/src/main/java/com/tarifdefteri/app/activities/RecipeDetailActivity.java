package com.tarifdefteri.app.activities;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.snackbar.Snackbar;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.api.ApiClient;
import com.tarifdefteri.app.api.models.MealDto;
import com.tarifdefteri.app.api.models.MealResponse;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.Recipe;
import com.tarifdefteri.app.utils.NotificationHelper;
import com.tarifdefteri.app.utils.SessionManager;
import com.tarifdefteri.app.utils.TurkishTranslator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Tarif detay ekranı.
 * Hem TheMealDB API'den gelen tarifleri hem de kullanıcının kendi eklediği yerel tarifleri gösterir.
 * Puanlama, pişirme sayacı, işaretlenebilir malzeme listesi, favori, paylaşım ve video açma özellikleri burada çalışır.
 */
public class RecipeDetailActivity extends AppCompatActivity {

    public static final String EXTRA_API_MEAL_ID = "extra_api_meal_id";
    public static final String EXTRA_API_MEAL_OBJ = "extra_api_meal_obj";
    public static final String EXTRA_LOCAL_RECIPE_ID = "extra_local_recipe_id";

    private static final String KEY_SAVED_API_MEAL = "state_saved_api_meal";
    private static final String KEY_CHECKED_INGREDIENTS = "state_checked_ingredients";
    private static final String KEY_TIMER_TOTAL_MS = "state_timer_total_ms";
    private static final String KEY_TIMER_REMAINING_MS = "state_timer_remaining_ms";
    private static final String KEY_TIMER_RUNNING = "state_timer_running";

    private View rootView;
    private ImageView ivImage;
    private ImageButton btnBack, btnFavorite;
    private ProgressBar progressBar, progressTimer;
    private TextView tvTitle, tvCategory, tvMeta, tvInstructions;
    private TextView tvRatingValue, tvTimerDisplay, tvIngredientsProgress;
    private RatingBar ratingBarDetail;
    private Button btnShare, btnYoutube, btnEdit, btnDelete, btnCopyIngredients;
    private Button btnPreset10Sec, btnPreset5Min, btnPreset15Min, btnPresetRecipeTime;
    private Button btnTimerStartPause, btnTimerReset;
    private LinearLayout layoutOwnerActions, layoutIngredientsChecklist;

    private AppDatabase db;
    private SessionManager sessionManager;

    private Recipe localRecipe;
    private MealDto apiMeal;
    private int localRecipeId = -1;
    private boolean isFavorite = false;
    private boolean suppressRatingCallback = false;

    // Malzeme kontrol listesi durumu
    private String rawIngredientsText = "";
    private final Set<Integer> checkedIngredientIndices = new HashSet<>();
    private final List<CheckBox> ingredientCheckBoxes = new ArrayList<>();

    // Pişirme zamanlayıcısı (CountDownTimer) durumu
    private CountDownTimer cookingTimer;
    private long timerTotalMillis = 15 * 60 * 1000L;
    private long timerRemainingMillis = 15 * 60 * 1000L;
    private boolean isTimerRunning = false;
    private int recipePrepMinutes = 15;

    private final ActivityResultLauncher<String> timerNotificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                startCookingTimer();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);

        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        bindViews();
        setupTimerControls();
        setupRatingBar();

        boolean resumeTimerAfterRotation = false;
        MealDto restoredMeal = null;

        if (savedInstanceState != null) {
            restoredMeal = (MealDto) savedInstanceState.getSerializable(KEY_SAVED_API_MEAL);
            ArrayList<Integer> savedChecked = savedInstanceState.getIntegerArrayList(KEY_CHECKED_INGREDIENTS);
            if (savedChecked != null) {
                checkedIngredientIndices.addAll(savedChecked);
            }
            timerTotalMillis = savedInstanceState.getLong(KEY_TIMER_TOTAL_MS, 15 * 60 * 1000L);
            timerRemainingMillis = savedInstanceState.getLong(KEY_TIMER_REMAINING_MS, timerTotalMillis);
            resumeTimerAfterRotation = savedInstanceState.getBoolean(KEY_TIMER_RUNNING, false);
        }
        updateTimerUi();

        localRecipeId = getIntent().getIntExtra(EXTRA_LOCAL_RECIPE_ID, -1);
        MealDto passedMeal = (MealDto) getIntent().getSerializableExtra(EXTRA_API_MEAL_OBJ);
        String apiMealId = getIntent().getStringExtra(EXTRA_API_MEAL_ID);

        if (localRecipeId != -1) {
            loadLocalRecipe(localRecipeId);
        } else if (restoredMeal != null) {
            displayApiMeal(restoredMeal);
        } else if (passedMeal != null) {
            displayApiMeal(passedMeal);
        } else if (apiMealId != null && !apiMealId.isEmpty()) {
            fetchApiMealDetail(apiMealId);
        } else {
            Toast.makeText(this, "Tarif bilgisi bulunamadı.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (resumeTimerAfterRotation && timerRemainingMillis > 0) {
            startCookingTimer();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (localRecipeId != -1) {
            loadLocalRecipe(localRecipeId);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cookingTimer != null) {
            cookingTimer.cancel();
        }
    }

    private void bindViews() {
        rootView = findViewById(R.id.rootDetail);
        ivImage = findViewById(R.id.ivDetailImage);
        btnBack = findViewById(R.id.btnDetailBack);
        btnFavorite = findViewById(R.id.btnDetailFavorite);
        progressBar = findViewById(R.id.progressDetail);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvCategory = findViewById(R.id.tvDetailCategory);
        tvMeta = findViewById(R.id.tvDetailMeta);
        tvInstructions = findViewById(R.id.tvDetailInstructions);
        btnShare = findViewById(R.id.btnShareRecipe);
        btnYoutube = findViewById(R.id.btnWatchYoutube);
        btnEdit = findViewById(R.id.btnDetailEdit);
        btnDelete = findViewById(R.id.btnDetailDelete);
        layoutOwnerActions = findViewById(R.id.layoutOwnerActions);

        // Puanlama
        ratingBarDetail = findViewById(R.id.ratingBarDetail);
        tvRatingValue = findViewById(R.id.tvDetailRatingValue);

        // Zamanlayıcı
        tvTimerDisplay = findViewById(R.id.tvTimerDisplay);
        progressTimer = findViewById(R.id.progressTimer);
        btnPreset10Sec = findViewById(R.id.btnPreset10Sec);
        btnPreset5Min = findViewById(R.id.btnPreset5Min);
        btnPreset15Min = findViewById(R.id.btnPreset15Min);
        btnPresetRecipeTime = findViewById(R.id.btnPresetRecipeTime);
        btnTimerStartPause = findViewById(R.id.btnTimerStartPause);
        btnTimerReset = findViewById(R.id.btnTimerReset);

        // Malzeme Kontrol Listesi & Kopyala
        tvIngredientsProgress = findViewById(R.id.tvIngredientsProgress);
        btnCopyIngredients = findViewById(R.id.btnCopyIngredients);
        layoutIngredientsChecklist = findViewById(R.id.layoutIngredientsChecklist);

        btnBack.setOnClickListener(v -> finish());
        btnFavorite.setOnClickListener(v -> toggleFavorite());
        btnShare.setOnClickListener(v -> shareCurrentRecipe());
        btnCopyIngredients.setOnClickListener(v -> copyIngredientsToClipboard());
    }

    // Tarif puanlama (RatingBar) olayını dinler ve seçilen puanı veritabanına yazar
    private void setupRatingBar() {
        ratingBarDetail.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            if (!fromUser || suppressRatingCallback) return;

            updateRatingLabel(rating);
            if (localRecipe != null) {
                localRecipe.setRating(rating);
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    db.recipeDao().updateRecipe(localRecipe);
                    runOnUiThread(() -> Toast.makeText(this,
                            String.format(Locale.getDefault(), "Tarif puanı kaydedildi: ★ %.1f", rating),
                            Toast.LENGTH_SHORT).show());
                });
            } else if (apiMeal != null) {
                // Henüz favoride olmayan API tarifine puan verilirse favoriye kaydedip puanını sakla
                saveApiMealToFavoritesWithRating(rating);
            }
        });
    }

    private void updateRatingLabel(float rating) {
        if (rating > 0f) {
            tvRatingValue.setText(String.format(Locale.getDefault(), "★ %.1f / 5.0", rating));
        } else {
            tvRatingValue.setText("Henüz puanlanmadı");
        }
    }

    private void setRatingSilently(float rating) {
        suppressRatingCallback = true;
        ratingBarDetail.setRating(rating);
        updateRatingLabel(rating);
        suppressRatingCallback = false;
    }

    // Pişirme zamanlayıcısı butonlarını ve süre kısayollarını ayarlar
    private void setupTimerControls() {
        btnPreset10Sec.setOnClickListener(v -> setTimerDuration(10 * 1000L));
        btnPreset5Min.setOnClickListener(v -> setTimerDuration(5 * 60 * 1000L));
        btnPreset15Min.setOnClickListener(v -> setTimerDuration(15 * 60 * 1000L));
        btnPresetRecipeTime.setOnClickListener(v -> {
            int mins = Math.max(1, recipePrepMinutes);
            setTimerDuration(mins * 60 * 1000L);
        });

        btnTimerStartPause.setOnClickListener(v -> {
            if (isTimerRunning) {
                pauseCookingTimer();
            } else {
                if (timerRemainingMillis <= 0) {
                    timerRemainingMillis = timerTotalMillis;
                }
                // Android 13+ cihazlarda bitiş bildirimi gösterebilmek için izin kontrolü
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    timerNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    startCookingTimer();
                }
            }
        });

        btnTimerReset.setOnClickListener(v -> resetCookingTimer());
    }

    private void setTimerDuration(long durationMillis) {
        pauseCookingTimer();
        timerTotalMillis = durationMillis;
        timerRemainingMillis = durationMillis;
        updateTimerUi();
    }

    private void startCookingTimer() {
        if (cookingTimer != null) {
            cookingTimer.cancel();
        }
        isTimerRunning = true;
        btnTimerStartPause.setText(R.string.btn_timer_pause);

        cookingTimer = new CountDownTimer(timerRemainingMillis, 250) {
            @Override
            public void onTick(long millisUntilFinished) {
                timerRemainingMillis = millisUntilFinished;
                updateTimerUi();
            }

            @Override
            public void onFinish() {
                isTimerRunning = false;
                timerRemainingMillis = 0;
                updateTimerUi();
                btnTimerStartPause.setText(R.string.btn_timer_start);

                String recipeName = tvTitle.getText().toString();
                NotificationHelper.showTimerFinishedNotification(RecipeDetailActivity.this, recipeName);
                Snackbar.make(rootView, "⏱ Süre doldu! \"" + recipeName + "\" hazır! Afiyet olsun 🍲", Snackbar.LENGTH_LONG).show();
            }
        }.start();
    }

    private void pauseCookingTimer() {
        if (cookingTimer != null) {
            cookingTimer.cancel();
            cookingTimer = null;
        }
        isTimerRunning = false;
        btnTimerStartPause.setText(R.string.btn_timer_start);
    }

    private void resetCookingTimer() {
        pauseCookingTimer();
        timerRemainingMillis = timerTotalMillis;
        updateTimerUi();
    }

    private void updateTimerUi() {
        long totalSeconds = (timerRemainingMillis + 999) / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        tvTimerDisplay.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));

        if (timerTotalMillis > 0) {
            int progress = (int) ((timerRemainingMillis * 100L) / timerTotalMillis);
            progressTimer.setProgress(Math.max(0, Math.min(100, progress)));
        }
    }

    // Malzemeleri satır satır CheckBox olarak oluşturur; işaretlenenlerin üstünü çizer
    private void populateIngredientsChecklist(String ingredientsText) {
        rawIngredientsText = ingredientsText != null ? ingredientsText.trim() : "";
        layoutIngredientsChecklist.removeAllViews();
        ingredientCheckBoxes.clear();

        if (rawIngredientsText.isEmpty()) {
            tvIngredientsProgress.setText("");
            return;
        }

        String[] lines = rawIngredientsText.split("\\r?\\n");
        int index = 0;
        ColorStateList tint = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.primary_peach));

        for (String rawLine : lines) {
            String clean = rawLine.trim();
            if (clean.isEmpty()) continue;
            if (clean.startsWith("•") || clean.startsWith("-")) {
                clean = clean.substring(1).trim();
            }

            final int currentIndex = index;
            CheckBox cb = new CheckBox(this);
            cb.setText(clean);
            cb.setTextSize(14f);
            cb.setButtonTintList(tint);
            cb.setPadding(8, 10, 8, 10);

            boolean isChecked = checkedIngredientIndices.contains(currentIndex);
            cb.setChecked(isChecked);
            applyIngredientStrikeStyle(cb, isChecked);

            cb.setOnCheckedChangeListener((buttonView, checked) -> {
                if (checked) {
                    checkedIngredientIndices.add(currentIndex);
                } else {
                    checkedIngredientIndices.remove(currentIndex);
                }
                applyIngredientStrikeStyle(cb, checked);
                updateIngredientsProgressText();
            });

            layoutIngredientsChecklist.addView(cb);
            ingredientCheckBoxes.add(cb);
            index++;
        }

        updateIngredientsProgressText();
    }

    private void applyIngredientStrikeStyle(CheckBox cb, boolean checked) {
        if (checked) {
            cb.setPaintFlags(cb.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            cb.setTextColor(ContextCompat.getColor(this, R.color.text_hint));
        } else {
            cb.setPaintFlags(cb.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            cb.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        }
    }

    private void updateIngredientsProgressText() {
        int total = ingredientCheckBoxes.size();
        if (total == 0) {
            tvIngredientsProgress.setText("");
            return;
        }
        int done = 0;
        for (CheckBox cb : ingredientCheckBoxes) {
            if (cb.isChecked()) done++;
        }
        tvIngredientsProgress.setText(done + " / " + total + " hazır");
    }

    /**
     * ClipboardManager ile malzeme listesini tek tıkla panoya kopyalar.
     */
    private void copyIngredientsToClipboard() {
        if (rawIngredientsText.isEmpty()) {
            Toast.makeText(this, "Kopyalanacak malzeme bulunamadı.", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            String clipText = tvTitle.getText().toString() + " — Malzemeler:\n" + rawIngredientsText;
            ClipData clip = ClipData.newPlainText("Tarif Malzemeleri", clipText);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Malzemeler panoya kopyalandı! 📋", Toast.LENGTH_SHORT).show();
        }
    }

    // Yerel veritabanındaki tarifi ID'ye göre okuyup ekrana basar
    private void loadLocalRecipe(int recipeId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Recipe recipe = db.recipeDao().getRecipeById(recipeId);
            runOnUiThread(() -> {
                if (recipe == null) {
                    finish();
                    return;
                }
                localRecipe = recipe;
                isFavorite = recipe.isFavorite();
                updateFavoriteIcon();
                setRatingSilently(recipe.getRating());

                recipePrepMinutes = recipe.getPrepTimeMinutes() > 0 ? recipe.getPrepTimeMinutes() : 15;
                btnPresetRecipeTime.setText(recipePrepMinutes + " dk");
                if (!isTimerRunning && timerRemainingMillis == timerTotalMillis) {
                    setTimerDuration(recipePrepMinutes * 60 * 1000L);
                }

                tvTitle.setText(recipe.getTitle());
                tvCategory.setText(recipe.getCategory());
                if (recipe.isUserCreated()) {
                    tvMeta.setText(recipe.getPrepTimeMinutes() + " dk • " + recipe.getServings() + " kişilik");
                    layoutOwnerActions.setVisibility(View.VISIBLE);
                    btnEdit.setOnClickListener(v -> {
                        Intent intent = new Intent(this, AddEditRecipeActivity.class);
                        intent.putExtra(AddEditRecipeActivity.EXTRA_RECIPE_ID, recipe.getId());
                        startActivity(intent);
                    });
                    btnDelete.setOnClickListener(v -> confirmDeleteLocalRecipe());
                } else {
                    tvMeta.setText(recipe.getArea() != null && !recipe.getArea().isEmpty()
                            ? recipe.getArea() : "API Tarif");
                    layoutOwnerActions.setVisibility(View.GONE);
                }

                populateIngredientsChecklist(recipe.getIngredients());
                tvInstructions.setText(recipe.getInstructions());

                loadRecipeImage(recipe.getImageUrl());
                setupYoutubeButton(recipe.getYoutubeUrl());
            });
        });
    }

    private void fetchApiMealDetail(String mealId) {
        progressBar.setVisibility(View.VISIBLE);
        ApiClient.getMealApiService().getMealById(mealId).enqueue(new Callback<MealResponse>() {
            @Override
            public void onResponse(@NonNull Call<MealResponse> call, @NonNull Response<MealResponse> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null
                        && response.body().meals != null && !response.body().meals.isEmpty()) {
                    displayApiMeal(response.body().meals.get(0));
                } else {
                    Snackbar.make(rootView, "Tarif detayı alınamadı.", Snackbar.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<MealResponse> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Snackbar.make(rootView, "Bağlantı hatası oluştu.", Snackbar.LENGTH_LONG)
                        .setAction("Tekrar Dene", v -> fetchApiMealDetail(mealId))
                        .show();
            }
        });
    }

    private void displayApiMeal(MealDto meal) {
        this.apiMeal = meal;
        tvTitle.setText(TurkishTranslator.mealTitleToTurkish(meal.strMeal));
        tvCategory.setText(TurkishTranslator.categoryToTurkish(meal.strCategory));
        tvMeta.setText(TurkishTranslator.areaToTurkish(meal.strArea));
        populateIngredientsChecklist(TurkishTranslator.translateIngredients(meal.getFormattedIngredients()));
        String cleanInstructions = meal.strInstructions != null
                ? meal.strInstructions.replace("\u25A2", "").replace("▢", "").replaceAll("(?m)^\\s*$\\r?\\n", "\n").trim()
                : "";
        tvInstructions.setText(cleanInstructions);
        // Yapılış adımlarını arka planda Türkçeye çevir
        TurkishTranslator.translateInstructionsAsync(cleanInstructions, turkishSteps ->
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        tvInstructions.setText(turkishSteps);
                    }
                }));
        layoutOwnerActions.setVisibility(View.GONE);

        recipePrepMinutes = 30;
        btnPresetRecipeTime.setText("30 dk");

        loadRecipeImage(meal.strMealThumb);
        setupYoutubeButton(meal.strYoutube);

        // API tarifi Room DB'de zaten favori mi kontrol et
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Recipe existing = db.recipeDao().findByApiId(sessionManager.getUserId(), meal.idMeal);
            runOnUiThread(() -> {
                localRecipe = existing;
                isFavorite = existing != null && existing.isFavorite();
                updateFavoriteIcon();
                setRatingSilently(existing != null ? existing.getRating() : 0f);
            });
        });
    }

    private void loadRecipeImage(String url) {
        if (url != null && !url.trim().isEmpty()) {
            String src = url.trim();
            ivImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(this)
                    .load(src.startsWith("content://") ? Uri.parse(src) : src)
                    .placeholder(R.drawable.placeholder_recipe)
                    .error(R.drawable.placeholder_recipe)
                    .centerCrop()
                    .into(ivImage);
        } else {
            ivImage.setImageResource(R.drawable.ic_recipe_book);
            ivImage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        }
    }

    // Tarifin YouTube videosu varsa cihazdaki uygun uygulamada (YouTube veya tarayıcı) açar
    private void setupYoutubeButton(String youtubeUrl) {
        if (youtubeUrl != null && !youtubeUrl.trim().isEmpty()) {
            btnYoutube.setVisibility(View.VISIBLE);
            btnYoutube.setOnClickListener(v -> {
                Intent viewIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(youtubeUrl));
                try {
                    startActivity(viewIntent);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(this, "Video bağlantısını açacak uygulama bulunamadı.", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            btnYoutube.setVisibility(View.GONE);
        }
    }

    // Favori durumunu değiştirir; API tarifi ilk kez beğeniliyorsa yerel veritabanına kaydeder
    private void toggleFavorite() {
        if (localRecipe != null) {
            AppDatabase.databaseWriteExecutor.execute(() -> {
                if (localRecipe.isUserCreated()) {
                    localRecipe.setFavorite(!localRecipe.isFavorite());
                    db.recipeDao().updateRecipe(localRecipe);
                    isFavorite = localRecipe.isFavorite();
                } else {
                    db.recipeDao().deleteRecipe(localRecipe);
                    localRecipe = null;
                    isFavorite = false;
                }
                runOnUiThread(() -> {
                    updateFavoriteIcon();
                    String msg = isFavorite ? "Favorilere eklendi ❤️" : "Favorilerden çıkarıldı";
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                });
            });
        } else if (apiMeal != null) {
            float currentRating = ratingBarDetail.getRating() > 0 ? ratingBarDetail.getRating() : 4.0f;
            saveApiMealToFavoritesWithRating(currentRating);
        }
    }

    private void saveApiMealToFavoritesWithRating(float rating) {
        if (apiMeal == null) return;
        int userId = sessionManager.getUserId();
        Recipe newFav = new Recipe(
                userId,
                apiMeal.idMeal,
                TurkishTranslator.mealTitleToTurkish(apiMeal.strMeal),
                TurkishTranslator.categoryToTurkish(apiMeal.strCategory),
                TurkishTranslator.areaToTurkish(apiMeal.strArea),
                30,
                2,
                rawIngredientsText,
                tvInstructions.getText().toString(),
                apiMeal.strMealThumb != null ? apiMeal.strMealThumb : "",
                apiMeal.strYoutube != null ? apiMeal.strYoutube : "",
                false,
                true
        );
        newFav.setRating(rating);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            long insertedId = db.recipeDao().insertRecipe(newFav);
            newFav.setId((int) insertedId);
            localRecipe = newFav;
            isFavorite = true;
            runOnUiThread(() -> {
                updateFavoriteIcon();
                setRatingSilently(rating);
                Snackbar.make(rootView,
                        String.format(Locale.getDefault(), "Tarif favorilerime kaydedildi (★ %.1f) ❤️", rating),
                        Snackbar.LENGTH_SHORT).show();
            });
        });
    }

    private void updateFavoriteIcon() {
        btnFavorite.setImageResource(isFavorite ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
    }

    // Tarifi düz metin olarak WhatsApp, e-posta veya diğer uygulamalarda paylaşmak için chooser açar
    private void shareCurrentRecipe() {
        String title = tvTitle.getText().toString();
        String instructions = tvInstructions.getText().toString();

        String shareBody = "🍲 " + title + "\n\n"
                + "Malzemeler:\n" + rawIngredientsText + "\n\n"
                + "Hazırlanışı:\n" + instructions + "\n\n"
                + "— Tarif Defteri uygulamasından paylaşıldı";

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
        startActivity(Intent.createChooser(shareIntent, "Tarifi Paylaş"));
    }

    private void confirmDeleteLocalRecipe() {
        if (localRecipe == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Tarifi Sil")
                .setMessage("\"" + localRecipe.getTitle() + "\" tarifini defterinden silmek istediğine emin misin?")
                .setPositiveButton("Sil", (dialog, which) ->
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            db.recipeDao().deleteRecipe(localRecipe);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Tarif silindi.", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        }))
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (apiMeal != null) {
            outState.putSerializable(KEY_SAVED_API_MEAL, apiMeal);
        }
        outState.putIntegerArrayList(KEY_CHECKED_INGREDIENTS, new ArrayList<>(checkedIngredientIndices));
        outState.putLong(KEY_TIMER_TOTAL_MS, timerTotalMillis);
        outState.putLong(KEY_TIMER_REMAINING_MS, timerRemainingMillis);
        outState.putBoolean(KEY_TIMER_RUNNING, isTimerRunning);
    }
}
