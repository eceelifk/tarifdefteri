package com.tarifdefteri.app.api.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * TheMealDB kategori listesi yanıt zarfı.
 */
public class CategoryResponse {

    @SerializedName("categories")
    public List<CategoryDto> categories;
}
