package com.tarifdefteri.app.activities;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.adapters.ApiRecipeAdapter;
import com.tarifdefteri.app.api.ApiClient;
import com.tarifdefteri.app.api.MealApiService;
import com.tarifdefteri.app.api.models.CategoryDto;
import com.tarifdefteri.app.api.models.CategoryResponse;
import com.tarifdefteri.app.api.models.MealDto;
import com.tarifdefteri.app.api.models.MealResponse;
import com.tarifdefteri.app.utils.SessionManager;
import com.tarifdefteri.app.utils.TurkishTranslator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Ana keşfet ekranı.
 * TheMealDB API üzerinden kategorileri ve tarifleri getirir, arama ve rastgele tarif
 * özelliklerini sunar. Ekran döndürüldüğünde mevcut listeyi tekrar API'ye gitmeden korur.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    // Ekran döndürme sırasında kaydedilecek verilerin anahtarları
    private static final String KEY_SELECTED_CATEGORY = "state_selected_category";
    private static final String KEY_SEARCH_QUERY = "state_search_query";
    private static final String KEY_MEALS_LIST = "state_meals_list";
    private static final String KEY_CATEGORIES_LIST = "state_categories_list";

    private View rootView;
    private TextView tvGreeting, tvEmpty;
    private EditText etSearch;
    private Button btnSearch, btnRandom;
    private Spinner spinnerCategory;
    private ProgressBar progressBar;
    private RecyclerView rvApiRecipes;
    private BottomNavigationView bottomNav;

    private SessionManager sessionManager;
    private MealApiService apiService;
    private ApiRecipeAdapter adapter;

    private final ArrayList<String> categoryNames = new ArrayList<>();
    private String currentCategory = "Dessert";
    // Ekran durumu geri yüklenirken gereksiz API çağrısını engellemek için bayrak
    private boolean isRestoringState = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate çalıştı");
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(this);
        apiService = ApiClient.getMealApiService();

        // Kullanıcı oturumu yoksa karşılama ekranına yönlendir
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
            return;
        }

        bindViews();
        setupRecyclerView();
        setupBottomNavigation();

        // Kullanıcı günlük hatırlatma bildirimine tıklayıp geldiyse mesaj göster
        if (getIntent().getBooleanExtra("from_notification", false)) {
            Toast.makeText(this, "Akşam yemeği için harika tarifler hazır!", Toast.LENGTH_SHORT).show();
        }

        // Ekran döndürüldüyse daha önce çekilen liste ve arama metnini geri yükle
        if (savedInstanceState != null) {
            isRestoringState = true;
            currentCategory = savedInstanceState.getString(KEY_SELECTED_CATEGORY, sessionManager.getDefaultCategory());
            String savedQuery = savedInstanceState.getString(KEY_SEARCH_QUERY, "");
            etSearch.setText(savedQuery);

            ArrayList<String> savedCategories = savedInstanceState.getStringArrayList(KEY_CATEGORIES_LIST);
            if (savedCategories != null && !savedCategories.isEmpty()) {
                categoryNames.clear();
                categoryNames.addAll(savedCategories);
                bindSpinnerCategories();
            } else {
                loadCategoriesFromApi();
            }

            @SuppressWarnings("unchecked")
            ArrayList<MealDto> savedMeals = (ArrayList<MealDto>) savedInstanceState.getSerializable(KEY_MEALS_LIST);
            if (savedMeals != null && !savedMeals.isEmpty()) {
                adapter.setMeals(savedMeals, currentCategory);
                tvEmpty.setVisibility(View.GONE);
            } else {
                loadMealsByCategory(currentCategory);
            }
            isRestoringState = false;
        } else {
            // Normal açılışta kullanıcının profilde seçtiği varsayılan kategoriyle başla
            currentCategory = sessionManager.getDefaultCategory();
            loadCategoriesFromApi();
        }
    }

    // Arayüz bileşenlerini bağlar ve buton tıklamalarını ayarlar
    private void bindViews() {
        rootView = findViewById(R.id.rootMain);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvEmpty = findViewById(R.id.tvEmptyMain);
        etSearch = findViewById(R.id.etSearchMeal);
        btnSearch = findViewById(R.id.btnSearchMeal);
        btnRandom = findViewById(R.id.btnRandomMeal);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        progressBar = findViewById(R.id.progressMain);
        rvApiRecipes = findViewById(R.id.rvApiRecipes);
        bottomNav = findViewById(R.id.bottomNavMain);

        // Sadece kullanıcının ilk adını alıp selamlama metnine yazıyoruz
        String firstName = sessionManager.getUserName().split(" ")[0];
        tvGreeting.setText("Merhaba, " + firstName);

        btnSearch.setOnClickListener(v -> performSearch());
        // Klavyedeki ara tuşuna basıldığında da aramayı tetikle
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        btnRandom.setOnClickListener(v -> fetchRandomMeal());
    }

    // Dikeyde 2, yatayda 3 sütun olacak şekilde RecyclerView'i kurar
    private void setupRecyclerView() {
        adapter = new ApiRecipeAdapter(this, meal -> {
            // Tıklanan tarifin ID'sini detay ekranına gönder
            Intent intent = new Intent(MainActivity.this, RecipeDetailActivity.class);
            intent.putExtra(RecipeDetailActivity.EXTRA_API_MEAL_ID, meal.idMeal);
            startActivity(intent);
        });
        int spanCount = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 3 : 2;
        rvApiRecipes.setLayoutManager(new GridLayoutManager(this, spanCount));
        rvApiRecipes.setAdapter(adapter);
    }

    // Alt menüdeki sekmeler arası geçişi yönetir
    private void setupBottomNavigation() {
        bottomNav.setSelectedItemId(R.id.nav_discover);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_discover) {
                return true;
            } else if (id == R.id.nav_my_recipes) {
                Intent intent = new Intent(this, MyRecipesActivity.class);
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

    /**
     * TheMealDB API'den yemek kategorilerini çeker ve Spinner'a doldurur.
     */
    private void loadCategoriesFromApi() {
        progressBar.setVisibility(View.VISIBLE);
        apiService.getCategories().enqueue(new Callback<CategoryResponse>() {
            @Override
            public void onResponse(@NonNull Call<CategoryResponse> call, @NonNull Response<CategoryResponse> response) {
                categoryNames.clear();
                if (response.isSuccessful() && response.body() != null && response.body().categories != null) {
                    for (CategoryDto dto : response.body().categories) {
                        if (dto.strCategory != null) {
                            categoryNames.add(dto.strCategory);
                        }
                    }
                }
                if (categoryNames.isEmpty()) {
                    categoryNames.addAll(Arrays.asList("Dessert", "Chicken", "Pasta", "Seafood", "Vegetarian", "Breakfast"));
                }
                bindSpinnerCategories();
                loadMealsByCategory(currentCategory);
            }

            @Override
            public void onFailure(@NonNull Call<CategoryResponse> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                categoryNames.clear();
                categoryNames.addAll(Arrays.asList("Dessert", "Chicken", "Pasta", "Seafood", "Vegetarian", "Breakfast"));
                bindSpinnerCategories();
                showNetworkErrorSnackbar(() -> loadCategoriesFromApi());
            }
        });
    }

    private void bindSpinnerCategories() {
        List<String> displayCategories = new ArrayList<>();
        for (String apiCat : categoryNames) {
            displayCategories.add(TurkishTranslator.categoryToTurkish(apiCat));
        }

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                displayCategories
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setOnItemSelectedListener(null);
        spinnerCategory.setAdapter(spinnerAdapter);

        int idx = categoryNames.indexOf(currentCategory);
        if (idx >= 0) {
            spinnerCategory.setSelection(idx, false);
        } else if (!categoryNames.isEmpty()) {
            currentCategory = categoryNames.get(0);
            spinnerCategory.setSelection(0, false);
        }

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isRestoringState) {
                    return;
                }
                String chosen = categoryNames.get(position);
                if (!chosen.equals(currentCategory)) {
                    currentCategory = chosen;
                    etSearch.setText("");
                    loadMealsByCategory(chosen);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /**
     * Seçilen kategoriye göre TheMealDB API'den tarifleri getirir.
     */
    private void loadMealsByCategory(String category) {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        apiService.getMealsByCategory(category).enqueue(new Callback<MealResponse>() {
            @Override
            public void onResponse(@NonNull Call<MealResponse> call, @NonNull Response<MealResponse> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().meals != null) {
                    adapter.setMeals(response.body().meals, category);
                    tvEmpty.setVisibility(response.body().meals.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    adapter.setMeals(new ArrayList<>(), category);
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<MealResponse> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                showNetworkErrorSnackbar(() -> loadMealsByCategory(category));
            }
        });
    }

    /**
     * Arama kutusundaki metne göre API'de tarif araması yapar.
     */
    private void performSearch() {
        String query = etSearch.getText().toString().trim();
        if (query.isEmpty()) {
            etSearch.setError("Aramak için bir kelime yazın (örn: Tavuk, Makarna, Kek)");
            return;
        }

        String apiQuery = TurkishTranslator.translateSearchQuery(query);
        sessionManager.setLastSearch(query);
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        apiService.searchMeals(apiQuery).enqueue(new Callback<MealResponse>() {
            @Override
            public void onResponse(@NonNull Call<MealResponse> call, @NonNull Response<MealResponse> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().meals != null) {
                    adapter.setMeals(response.body().meals, "Arama");
                    tvEmpty.setVisibility(View.GONE);
                    Toast.makeText(MainActivity.this,
                            response.body().meals.size() + " tarif bulundu",
                            Toast.LENGTH_SHORT).show();
                } else {
                    adapter.setMeals(new ArrayList<>(), "Arama");
                    tvEmpty.setVisibility(View.VISIBLE);
                    Snackbar.make(rootView, "'" + query + "' için sonuç bulunamadı.", Snackbar.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<MealResponse> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                showNetworkErrorSnackbar(() -> performSearch());
            }
        });
    }

    /**
     * TheMealDB random.php uç noktasından rastgele bir tarif çeker ve detay ekranında açar.
     */
    private void fetchRandomMeal() {
        progressBar.setVisibility(View.VISIBLE);
        apiService.getRandomMeal().enqueue(new Callback<MealResponse>() {
            @Override
            public void onResponse(@NonNull Call<MealResponse> call, @NonNull Response<MealResponse> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null
                        && response.body().meals != null && !response.body().meals.isEmpty()) {
                    MealDto randomMeal = response.body().meals.get(0);
                    Intent intent = new Intent(MainActivity.this, RecipeDetailActivity.class);
                    intent.putExtra(RecipeDetailActivity.EXTRA_API_MEAL_OBJ, randomMeal);
                    startActivity(intent);
                } else {
                    Toast.makeText(MainActivity.this, "Rastgele tarif alınamadı.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<MealResponse> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                showNetworkErrorSnackbar(() -> fetchRandomMeal());
            }
        });
    }

    private void showNetworkErrorSnackbar(Runnable retryAction) {
        Snackbar.make(rootView, "İnternet bağlantısı sağlanamadı.", Snackbar.LENGTH_LONG)
                .setAction("Tekrar Dene", v -> retryAction.run())
                .show();
    }

    // Ekran döndürme ve yaşam döngüsü metotları

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // Ekran çevrildiğinde veriler kaybolmasın diye seçili kategori ve listeyi Bundle'a kaydediyoruz
        outState.putString(KEY_SELECTED_CATEGORY, currentCategory);
        outState.putString(KEY_SEARCH_QUERY, etSearch.getText().toString());
        outState.putStringArrayList(KEY_CATEGORIES_LIST, categoryNames);
        outState.putSerializable(KEY_MEALS_LIST, adapter.getCurrentMeals());
        Log.d(TAG, "onSaveInstanceState: ekran durumu kaydedildi");
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.nav_discover);
        Log.d(TAG, "onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }
}
