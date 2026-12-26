package com.tarifdefteri.app.api.models;

import com.google.gson.annotations.SerializedName;

/**
 * TheMealDB yemek kategorisini temsil eden model.
 */
public class CategoryDto {

    @SerializedName("idCategory")
    public String idCategory;

    @SerializedName("strCategory")
    public String strCategory;

    @SerializedName("strCategoryThumb")
    public String strCategoryThumb;

    @SerializedName("strCategoryDescription")
    public String strCategoryDescription;
}
