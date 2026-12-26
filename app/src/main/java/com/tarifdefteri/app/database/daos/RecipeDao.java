package com.tarifdefteri.app.database.daos;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.tarifdefteri.app.database.entities.Recipe;

import java.util.List;

/**
 * Tarif tablosu üzerindeki ekleme, güncelleme, silme ve listeleme sorgularını içeren DAO.
 */
@Dao
public interface RecipeDao {

    // Yeni tarif veya favori kaydı ekler
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertRecipe(Recipe recipe);

    // Mevcut tarifi günceller
    @Update
    void updateRecipe(Recipe recipe);

    // Tarifi veritabanından siler
    @Delete
    void deleteRecipe(Recipe recipe);

    // Kullanıcının kendi eklediği tüm tarifleri en yeniden eskiye sıralar
    @Query("SELECT * FROM recipes WHERE userId = :userId AND isUserCreated = 1 ORDER BY createdAt DESC")
    List<Recipe> getUserCreatedRecipes(int userId);

    // Kullanıcının kendi tariflerini seçilen kategoriye göre filtreler
    @Query("SELECT * FROM recipes WHERE userId = :userId AND isUserCreated = 1 AND category = :category ORDER BY createdAt DESC")
    List<Recipe> getUserCreatedRecipesByCategory(int userId, String category);

    // Kullanıcının favori tariflerini getirir
    @Query("SELECT * FROM recipes WHERE userId = :userId AND isFavorite = 1 ORDER BY createdAt DESC")
    List<Recipe> getFavoriteRecipes(int userId);

    // Kullanıcının favori tariflerini kategoriye göre filtreler
    @Query("SELECT * FROM recipes WHERE userId = :userId AND isFavorite = 1 AND category = :category ORDER BY createdAt DESC")
    List<Recipe> getFavoriteRecipesByCategory(int userId, String category);

    // ID'ye göre tek bir tarifi bulur
    @Query("SELECT * FROM recipes WHERE id = :recipeId LIMIT 1")
    Recipe getRecipeById(int recipeId);

    // API'den gelen bir tarifin zaten favorilerde olup olmadığını kontrol eder
    @Query("SELECT * FROM recipes WHERE userId = :userId AND apiId = :apiId LIMIT 1")
    Recipe findByApiId(int userId, String apiId);

    // Profil ekranındaki toplam sayılar için sorgular
    @Query("SELECT COUNT(*) FROM recipes WHERE userId = :userId AND isUserCreated = 1")
    int countUserCreatedRecipes(int userId);

    @Query("SELECT COUNT(*) FROM recipes WHERE userId = :userId AND isFavorite = 1")
    int countFavoriteRecipes(int userId);
}
