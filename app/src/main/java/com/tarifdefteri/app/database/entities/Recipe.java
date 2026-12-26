package com.tarifdefteri.app.database.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room veritabanında saklanan tarifleri temsil eden tablo (recipes).
 * Hem kullanıcının kendi oluşturduğu tarifleri (isUserCreated = true)
 * hem de TheMealDB API'den favoriye eklediği tarifleri (isFavorite = true) tutar.
 */
@Entity(tableName = "recipes")
public class Recipe {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int userId;
    private String apiId;          // API'den gelen tarifin kimliği (kullanıcı tarifinde boş)
    private String title;
    private String category;
    private String area;           // Mutfak türü (Türk, İtalyan vb.)
    private int prepTimeMinutes;   // Hazırlama süresi (dakika)
    private int servings;          // Kaç kişilik
    private String ingredients;    // Malzemeler (satır satır)
    private String instructions;   // Yapılış aşamaları
    private String imageUrl;       // Görsel bağlantısı
    private String youtubeUrl;     // İsteğe bağlı YouTube video linki
    private boolean isUserCreated; // Kullanıcının kendi eklediği tarif mi?
    private boolean isFavorite;    // Favorilere eklendi mi?
    private float rating;          // Kullanıcı değerlendirme puanı (0.0 - 5.0)
    private long createdAt;

    public Recipe(int userId, String apiId, String title, String category, String area,
                  int prepTimeMinutes, int servings, String ingredients, String instructions,
                  String imageUrl, String youtubeUrl, boolean isUserCreated, boolean isFavorite) {
        this.userId = userId;
        this.apiId = apiId;
        this.title = title;
        this.category = category;
        this.area = area;
        this.prepTimeMinutes = prepTimeMinutes;
        this.servings = servings;
        this.ingredients = ingredients;
        this.instructions = instructions;
        this.imageUrl = imageUrl;
        this.youtubeUrl = youtubeUrl;
        this.isUserCreated = isUserCreated;
        this.isFavorite = isFavorite;
        this.rating = 4.0f;
        this.createdAt = System.currentTimeMillis();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getApiId() {
        return apiId;
    }

    public void setApiId(String apiId) {
        this.apiId = apiId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public int getPrepTimeMinutes() {
        return prepTimeMinutes;
    }

    public void setPrepTimeMinutes(int prepTimeMinutes) {
        this.prepTimeMinutes = prepTimeMinutes;
    }

    public int getServings() {
        return servings;
    }

    public void setServings(int servings) {
        this.servings = servings;
    }

    public String getIngredients() {
        return ingredients;
    }

    public void setIngredients(String ingredients) {
        this.ingredients = ingredients;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public void setYoutubeUrl(String youtubeUrl) {
        this.youtubeUrl = youtubeUrl;
    }

    public boolean isUserCreated() {
        return isUserCreated;
    }

    public void setUserCreated(boolean userCreated) {
        isUserCreated = userCreated;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
