package com.tarifdefteri.app.api;

import com.tarifdefteri.app.api.models.CategoryResponse;
import com.tarifdefteri.app.api.models.MealResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * TheMealDB ücretsiz REST API uç noktaları (API anahtarı gerektirmez).
 */
public interface MealApiService {

    // Tüm yemek kategorilerini getirir (Spinner doldurmak için)
    @GET("categories.php")
    Call<CategoryResponse> getCategories();

    // Seçilen kategoriye göre tarifleri listeler
    @GET("filter.php")
    Call<MealResponse> getMealsByCategory(@Query("c") String category);

    // Tarif adına göre arama yapar
    @GET("search.php")
    Call<MealResponse> searchMeals(@Query("s") String query);

    // ID'ye göre tarifin tüm detaylarını (malzeme, yapılış, YouTube) getirir
    @GET("lookup.php")
    Call<MealResponse> getMealById(@Query("i") String mealId);

    // Günün rastgele tarifini getirir
    @GET("random.php")
    Call<MealResponse> getRandomMeal();
}
