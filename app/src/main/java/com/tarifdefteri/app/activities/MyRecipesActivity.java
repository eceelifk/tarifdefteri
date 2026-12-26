package com.tarifdefteri.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.adapters.LocalRecipeAdapter;
import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.Recipe;
import com.tarifdefteri.app.utils.SessionManager;
import com.tarifdefteri.app.utils.StarterRecipesHelper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Kullanıcının kendi eklediği tarifleri ve favoriye aldığı tarifleri gösteren defter ekranı.
 * Kategoriye göre filtreleme, yeni tarif ekleme, düzenleme ve geri alınabilir silme işlemlerini yapar.
 */
public class MyRecipesActivity extends AppCompatActivity {

    private static final String KEY_SHOWING_FAVORITES = "state_showing_favorites";
    private static final String KEY_FILTER_CATEGORY = "state_filter_category";

    private View rootView;
    private Button btnTabMyRecipes, btnTabFavorites;
    private Spinner spinnerFilter;
    private TextView tvEmpty;
    private RecyclerView rvLocalRecipes;
    private FloatingActionButton fabAdd;
    private BottomNavigationView bottomNav;

    private AppDatabase db;
    private SessionManager sessionManager;
    private LocalRecipeAdapter adapter;

    private boolean showingFavorites = false;
    private String selectedCategory = "Tümü";
    private final List<String> filterOptions = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_recipes);

        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        if (savedInstanceState != null) {
            showingFavorites = savedInstanceState.getBoolean(KEY_SHOWING_FAVORITES, false);
            selectedCategory = savedInstanceState.getString(KEY_FILTER_CATEGORY, "Tümü");
        }

        bindViews();
        setupRecyclerView();
        setupBottomNavigation();
        updateTabAppearance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.nav_my_recipes);
        refreshRecipesAndCategories();
    }

    private void bindViews() {
        rootView = findViewById(R.id.rootMyRecipes);
        btnTabMyRecipes = findViewById(R.id.btnTabMyRecipes);
        btnTabFavorites = findViewById(R.id.btnTabFavorites);
        spinnerFilter = findViewById(R.id.spinnerLocalFilter);
        tvEmpty = findViewById(R.id.tvEmptyLocal);
        rvLocalRecipes = findViewById(R.id.rvLocalRecipes);
        fabAdd = findViewById(R.id.fabAddRecipe);
        bottomNav = findViewById(R.id.bottomNavMyRecipes);

        btnTabMyRecipes.setOnClickListener(v -> {
            if (showingFavorites) {
                showingFavorites = false;
                selectedCategory = "Tümü";
                updateTabAppearance();
                refreshRecipesAndCategories();
            }
        });

        btnTabFavorites.setOnClickListener(v -> {
            if (!showingFavorites) {
                showingFavorites = true;
                selectedCategory = "Tümü";
                updateTabAppearance();
                refreshRecipesAndCategories();
            }
        });

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MyRecipesActivity.this, AddEditRecipeActivity.class);
            startActivity(intent);
        });
    }

    private void setupRecyclerView() {
        adapter = new LocalRecipeAdapter(this, new LocalRecipeAdapter.OnLocalRecipeActionListener() {
            @Override
            public void onRecipeClick(Recipe recipe) {
                Intent intent = new Intent(MyRecipesActivity.this, RecipeDetailActivity.class);
                intent.putExtra(RecipeDetailActivity.EXTRA_LOCAL_RECIPE_ID, recipe.getId());
                startActivity(intent);
            }

            @Override
            public void onEditClick(Recipe recipe) {
                Intent intent = new Intent(MyRecipesActivity.this, AddEditRecipeActivity.class);
                intent.putExtra(AddEditRecipeActivity.EXTRA_RECIPE_ID, recipe.getId());
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(Recipe recipe) {
                deleteWithUndoSnackbar(recipe);
            }
        });
        rvLocalRecipes.setLayoutManager(new LinearLayoutManager(this));
        rvLocalRecipes.setAdapter(adapter);
    }

    private void setupBottomNavigation() {
        bottomNav.setSelectedItemId(R.id.nav_my_recipes);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_my_recipes) {
                return true;
            } else if (id == R.id.nav_discover) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_profile) {
                Intent intent = new Intent(this, ProfileActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    private void updateTabAppearance() {
        if (!showingFavorites) {
            btnTabMyRecipes.setBackgroundResource(R.drawable.bg_card_soft);
            btnTabMyRecipes.setTextColor(ContextCompat.getColor(this, R.color.primary_peach_dark));
            btnTabFavorites.setBackgroundResource(R.drawable.bg_btn_secondary);
            btnTabFavorites.setTextColor(ContextCompat.getColor(this, R.color.white));
        } else {
            btnTabFavorites.setBackgroundResource(R.drawable.bg_card_soft);
            btnTabFavorites.setTextColor(ContextCompat.getColor(this, R.color.primary_peach_dark));
            btnTabMyRecipes.setBackgroundResource(R.drawable.bg_btn_secondary);
            btnTabMyRecipes.setTextColor(ContextCompat.getColor(this, R.color.white));
        }
    }

    // Veritabanından aktif sekmeye ait tarifleri çekip kategori filtresini günceller
    private void refreshRecipesAndCategories() {
        int userId = sessionManager.getUserId();
        AppDatabase.databaseWriteExecutor.execute(() -> {
            StarterRecipesHelper.fixStarterImagesIfNeeded(db, userId);
            List<Recipe> allInTab = showingFavorites
                    ? db.recipeDao().getFavoriteRecipes(userId)
                    : db.recipeDao().getUserCreatedRecipes(userId);

            Set<String> categories = new LinkedHashSet<>();
            categories.add("Tümü");
            for (Recipe r : allInTab) {
                if (r.getCategory() != null && !r.getCategory().trim().isEmpty()) {
                    categories.add(r.getCategory());
                }
            }

            List<Recipe> filtered;
            if ("Tümü".equals(selectedCategory)) {
                filtered = allInTab;
            } else {
                filtered = showingFavorites
                        ? db.recipeDao().getFavoriteRecipesByCategory(userId, selectedCategory)
                        : db.recipeDao().getUserCreatedRecipesByCategory(userId, selectedCategory);
            }

            runOnUiThread(() -> {
                filterOptions.clear();
                filterOptions.addAll(categories);
                if (!filterOptions.contains(selectedCategory)) {
                    selectedCategory = "Tümü";
                }
                bindFilterSpinner();

                adapter.setRecipes(filtered);
                if (filtered.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText(showingFavorites
                            ? "Henüz favori tarifin yok.\nKeşfet ekranından beğendiğin tariflere kalp bırakabilirsin!"
                            : "Henüz kendi tarifini eklemedin.\nSağ alttaki + butonundan ilk tarifini ekleyebilirsin!");
                } else {
                    tvEmpty.setVisibility(View.GONE);
                }
            });
        });
    }

    private void bindFilterSpinner() {
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                filterOptions
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setOnItemSelectedListener(null);
        spinnerFilter.setAdapter(spinnerAdapter);
        int idx = filterOptions.indexOf(selectedCategory);
        if (idx >= 0) {
            spinnerFilter.setSelection(idx, false);
        }

        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String chosen = filterOptions.get(position);
                if (!chosen.equals(selectedCategory)) {
                    selectedCategory = chosen;
                    loadFilteredListOnly();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadFilteredListOnly() {
        int userId = sessionManager.getUserId();
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Recipe> list;
            if ("Tümü".equals(selectedCategory)) {
                list = showingFavorites
                        ? db.recipeDao().getFavoriteRecipes(userId)
                        : db.recipeDao().getUserCreatedRecipes(userId);
            } else {
                list = showingFavorites
                        ? db.recipeDao().getFavoriteRecipesByCategory(userId, selectedCategory)
                        : db.recipeDao().getUserCreatedRecipesByCategory(userId, selectedCategory);
            }
            runOnUiThread(() -> {
                adapter.setRecipes(list);
                tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    // Tarifi siler ve yanlışlıkla silindiyse tek tıkla geri getirmek için Snackbar gösterir
    private void deleteWithUndoSnackbar(Recipe target) {
        // Favoriler sekmesindeyken kendi tarifimizi tamamen silmek yerine sadece favoriden çıkarıyoruz
        final boolean onlyUnfavorite = showingFavorites && target.isUserCreated();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (onlyUnfavorite) {
                target.setFavorite(false);
                db.recipeDao().updateRecipe(target);
            } else {
                db.recipeDao().deleteRecipe(target);
            }

            runOnUiThread(() -> {
                refreshRecipesAndCategories();
                String message = onlyUnfavorite
                        ? "\"" + target.getTitle() + "\" favorilerden çıkarıldı."
                        : "\"" + target.getTitle() + "\" silindi.";

                Snackbar.make(rootView, message, Snackbar.LENGTH_LONG)
                        .setAnchorView(bottomNav)
                        .setAction("GERİ AL", v -> AppDatabase.databaseWriteExecutor.execute(() -> {
                            if (onlyUnfavorite) {
                                target.setFavorite(true);
                                db.recipeDao().updateRecipe(target);
                            } else {
                                target.setId(0); // Yeniden ekleme
                                db.recipeDao().insertRecipe(target);
                            }
                            runOnUiThread(() -> {
                                refreshRecipesAndCategories();
                                Toast.makeText(this, "Tarif geri yüklendi!", Toast.LENGTH_SHORT).show();
                            });
                        }))
                        .show();
            });
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_SHOWING_FAVORITES, showingFavorites);
        outState.putString(KEY_FILTER_CATEGORY, selectedCategory);
    }
}
