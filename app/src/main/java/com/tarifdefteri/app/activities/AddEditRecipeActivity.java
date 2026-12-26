package com.tarifdefteri.app.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import android.graphics.drawable.Drawable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.snackbar.Snackbar;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.Recipe;
import com.tarifdefteri.app.utils.SessionManager;

/**
 * Yeni tarif ekleme ve mevcut tarifi düzenleme ekranı.
 * Intent ile recipe ID geldiyse düzenleme modunda, gelmediyse yeni kayıt modunda açılır.
 * Galeriden veya URL'den görsel seçme, form kontrolleri ve ekran döndürmede taslak koruma içerir.
 */
public class AddEditRecipeActivity extends AppCompatActivity {

    public static final String EXTRA_RECIPE_ID = "extra_edit_recipe_id";

    private static final String[] CATEGORIES = {
            "Ana Yemek", "Tatlı", "Çorba", "Salata", "Kahvaltı", "Hamur İşi", "Atıştırmalık", "İçecek"
    };

    private View rootView;
    private ImageButton btnBack;
    private TextView tvScreenTitle;
    private ImageView ivPreview;
    private Button btnPickGallery, btnPreviewUrl, btnSave;
    private EditText etTitle, etPrepTime, etServings, etIngredients, etInstructions, etImageUrl;
    private Spinner spinnerCategory;
    private RatingBar ratingBar;
    private CheckBox cbFavorite;

    private AppDatabase db;
    private SessionManager sessionManager;
    private Recipe editingRecipe;
    private int editRecipeId = -1;

    // Galeriden görsel seçici (kalıcı okuma izni ile)
    private final ActivityResultLauncher<String[]> galleryPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (SecurityException ignored) {
                        // Bazı cihazlarda geçici URI izni yeterli olur
                    }
                    etImageUrl.setText(uri.toString());
                    updateImagePreview(uri.toString());
                    Toast.makeText(this, "Görsel galeriden seçildi!", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_recipe);

        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        bindViews();
        setupCategorySpinner();

        editRecipeId = getIntent().getIntExtra(EXTRA_RECIPE_ID, -1);

        if (savedInstanceState != null) {
            // Ekran döndürme sonrası kullanıcının yazdığı taslak verileri geri yükle
            etTitle.setText(savedInstanceState.getString("draft_title", ""));
            etPrepTime.setText(savedInstanceState.getString("draft_time", ""));
            etServings.setText(savedInstanceState.getString("draft_servings", ""));
            etIngredients.setText(savedInstanceState.getString("draft_ingredients", ""));
            etInstructions.setText(savedInstanceState.getString("draft_instructions", ""));
            String draftImg = savedInstanceState.getString("draft_image", "");
            etImageUrl.setText(draftImg);
            updateImagePreview(draftImg);
            spinnerCategory.setSelection(savedInstanceState.getInt("draft_category_pos", 0));
            ratingBar.setRating(savedInstanceState.getFloat("draft_rating", 4.0f));
            cbFavorite.setChecked(savedInstanceState.getBoolean("draft_fav", false));

            if (editRecipeId != -1) {
                tvScreenTitle.setText(R.string.title_edit_recipe);
                btnSave.setText(R.string.btn_update_recipe);
                loadEditingReferenceOnly(editRecipeId);
            }
        } else if (editRecipeId != -1) {
            tvScreenTitle.setText(R.string.title_edit_recipe);
            btnSave.setText(R.string.btn_update_recipe);
            loadExistingRecipe(editRecipeId);
        }
    }

    private void bindViews() {
        rootView = findViewById(R.id.rootAddEdit);
        btnBack = findViewById(R.id.btnAddEditBack);
        tvScreenTitle = findViewById(R.id.tvAddEditTitle);
        ivPreview = findViewById(R.id.ivRecipePreview);
        btnPickGallery = findViewById(R.id.btnPickGalleryImage);
        btnPreviewUrl = findViewById(R.id.btnPreviewUrl);
        etTitle = findViewById(R.id.etRecipeTitle);
        spinnerCategory = findViewById(R.id.spinnerRecipeCategory);
        etPrepTime = findViewById(R.id.etPrepTime);
        etServings = findViewById(R.id.etServings);
        etIngredients = findViewById(R.id.etIngredients);
        etInstructions = findViewById(R.id.etInstructions);
        etImageUrl = findViewById(R.id.etImageUrl);
        ratingBar = findViewById(R.id.ratingBarRecipe);
        cbFavorite = findViewById(R.id.cbMarkFavorite);
        btnSave = findViewById(R.id.btnSaveRecipe);

        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> validateAndSave());

        btnPickGallery.setOnClickListener(v ->
                galleryPickerLauncher.launch(new String[]{"image/*"}));

        btnPreviewUrl.setOnClickListener(v -> {
            String url = etImageUrl.getText().toString().trim();
            if (url.isEmpty()) {
                etImageUrl.setError("Önizlemek için bir görsel URL'si yapıştırın");
                return;
            }
            updateImagePreview(url, true);
        });
    }

    private void updateImagePreview(String imageSource) {
        updateImagePreview(imageSource, false);
    }

    // Seçilen galeri görselini veya URL'yi önizler; geçersiz/web sayfası linkiyse kullanıcıyı uyarır
    private void updateImagePreview(String imageSource, boolean notifyOnError) {
        if (imageSource != null && !imageSource.trim().isEmpty()) {
            ivPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(this)
                    .load(imageSource.startsWith("content://") ? Uri.parse(imageSource) : imageSource)
                    .placeholder(R.drawable.placeholder_recipe)
                    .error(R.drawable.placeholder_recipe)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                                    Target<Drawable> target, boolean isFirstResource) {
                            if (notifyOnError) {
                                Toast.makeText(AddEditRecipeActivity.this,
                                        "Bu bağlantı doğrudan görsel değil. .jpg/.png linki girin veya Galeriden seçin.",
                                        Toast.LENGTH_LONG).show();
                            }
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model,
                                                       Target<Drawable> target, DataSource dataSource,
                                                       boolean isFirstResource) {
                            return false;
                        }
                    })
                    .centerCrop()
                    .into(ivPreview);
        } else {
            ivPreview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            ivPreview.setImageResource(R.drawable.ic_recipe_book);
        }
    }

    private void setupCategorySpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                CATEGORIES
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void loadEditingReferenceOnly(int id) {
        AppDatabase.databaseWriteExecutor.execute(() -> editingRecipe = db.recipeDao().getRecipeById(id));
    }

    private void loadExistingRecipe(int id) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Recipe recipe = db.recipeDao().getRecipeById(id);
            runOnUiThread(() -> {
                if (recipe == null) {
                    finish();
                    return;
                }
                editingRecipe = recipe;
                etTitle.setText(recipe.getTitle());
                etPrepTime.setText(String.valueOf(recipe.getPrepTimeMinutes()));
                etServings.setText(String.valueOf(recipe.getServings()));
                etIngredients.setText(recipe.getIngredients());
                etInstructions.setText(recipe.getInstructions());
                etImageUrl.setText(recipe.getImageUrl());
                updateImagePreview(recipe.getImageUrl());
                ratingBar.setRating(recipe.getRating() > 0 ? recipe.getRating() : 4.0f);
                cbFavorite.setChecked(recipe.isFavorite());

                for (int i = 0; i < CATEGORIES.length; i++) {
                    if (CATEGORIES[i].equalsIgnoreCase(recipe.getCategory())) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }
            });
        });
    }

    // Formdaki tüm alanları kontrol eder, eksik veya hatalı bir değer yoksa veritabanına yazar
    private void validateAndSave() {
        String title = etTitle.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();
        String prepStr = etPrepTime.getText().toString().trim();
        String servingsStr = etServings.getText().toString().trim();
        String ingredients = etIngredients.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();
        float ratingValue = ratingBar.getRating() > 0 ? ratingBar.getRating() : 4.0f;
        boolean isFav = cbFavorite.isChecked();

        if (title.length() < 3) {
            etTitle.setError("Tarif adı en az 3 karakter olmalıdır");
            etTitle.requestFocus();
            showValidationSnackbar("Lütfen geçerli bir tarif adı girin.");
            return;
        }

        int prepMinutes;
        try {
            prepMinutes = Integer.parseInt(prepStr);
            if (prepMinutes <= 0 || prepMinutes > 600) {
                etPrepTime.setError("1 ile 600 dk arası değer girin");
                etPrepTime.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etPrepTime.setError("Geçerli bir dakika girin");
            etPrepTime.requestFocus();
            return;
        }

        int servings;
        try {
            servings = Integer.parseInt(servingsStr);
            if (servings <= 0 || servings > 50) {
                etServings.setError("1 ile 50 kişi arası değer girin");
                etServings.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etServings.setError("Geçerli bir kişi sayısı girin");
            etServings.requestFocus();
            return;
        }

        if (ingredients.length() < 5) {
            etIngredients.setError("Lütfen malzemeleri yazın");
            etIngredients.requestFocus();
            showValidationSnackbar("Malzeme listesi boş bırakılamaz.");
            return;
        }

        if (instructions.length() < 10) {
            etInstructions.setError("Hazırlanış adımları en az 10 karakter olmalıdır");
            etInstructions.requestFocus();
            showValidationSnackbar("Hazırlanış adımlarını biraz daha detaylandırın.");
            return;
        }

        if (!imageUrl.isEmpty()
                && !imageUrl.startsWith("http://")
                && !imageUrl.startsWith("https://")
                && !imageUrl.startsWith("content://")) {
            etImageUrl.setError("Geçerli bir görsel URL'si (https://...) girin veya galeriden seçin");
            etImageUrl.requestFocus();
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (editingRecipe != null) {
                // Mevcut tarifi yeni bilgilerle güncelle
                editingRecipe.setTitle(title);
                editingRecipe.setCategory(category);
                editingRecipe.setPrepTimeMinutes(prepMinutes);
                editingRecipe.setServings(servings);
                editingRecipe.setIngredients(ingredients);
                editingRecipe.setInstructions(instructions);
                editingRecipe.setImageUrl(imageUrl);
                editingRecipe.setFavorite(isFav);
                editingRecipe.setRating(ratingValue);
                db.recipeDao().updateRecipe(editingRecipe);

                runOnUiThread(() -> {
                    Toast.makeText(this, "Tarif başarıyla güncellendi!", Toast.LENGTH_SHORT).show();
                    finish();
                });
            } else {
                // Yeni tarif nesnesi oluşturup veritabanına ekle
                Recipe newRecipe = new Recipe(
                        sessionManager.getUserId(),
                        "",
                        title,
                        category,
                        "Kendi Tarifim",
                        prepMinutes,
                        servings,
                        ingredients,
                        instructions,
                        imageUrl,
                        "",
                        true,
                        isFav
                );
                newRecipe.setRating(ratingValue);
                db.recipeDao().insertRecipe(newRecipe);

                runOnUiThread(() -> {
                    Toast.makeText(this, "Yeni tarif defterine kaydedildi!", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        });
    }

    private void showValidationSnackbar(String message) {
        Snackbar.make(rootView, message, Snackbar.LENGTH_SHORT).show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("draft_title", etTitle.getText().toString());
        outState.putString("draft_time", etPrepTime.getText().toString());
        outState.putString("draft_servings", etServings.getText().toString());
        outState.putString("draft_ingredients", etIngredients.getText().toString());
        outState.putString("draft_instructions", etInstructions.getText().toString());
        outState.putString("draft_image", etImageUrl.getText().toString());
        outState.putInt("draft_category_pos", spinnerCategory.getSelectedItemPosition());
        outState.putFloat("draft_rating", ratingBar.getRating());
        outState.putBoolean("draft_fav", cbFavorite.isChecked());
    }
}
