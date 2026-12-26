package com.tarifdefteri.app.api.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * TheMealDB yemek listesi yanıt zarfı.
 */
public class MealResponse {

    @SerializedName("meals")
    public List<MealDto> meals;
}
