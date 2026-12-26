package com.tarifdefteri.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.api.models.MealDto;
import com.tarifdefteri.app.utils.TurkishTranslator;

import java.util.ArrayList;
import java.util.List;

/**
 * TheMealDB REST API'den gelen tarifleri RecyclerView üzerinde 2 sütunlu soft kartlar
 * halinde gösteren Adapter sınıfı.
 */
public class ApiRecipeAdapter extends RecyclerView.Adapter<ApiRecipeAdapter.MealViewHolder> {

    public interface OnMealClickListener {
        void onMealClick(MealDto meal);
    }

    private final Context context;
    private final List<MealDto> mealList = new ArrayList<>();
    private final OnMealClickListener listener;
    private String fallbackCategory = "Keşfet";

    public ApiRecipeAdapter(Context context, OnMealClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setMeals(List<MealDto> meals, String categoryLabel) {
        this.mealList.clear();
        if (meals != null) {
            this.mealList.addAll(meals);
        }
        if (categoryLabel != null && !categoryLabel.isEmpty()) {
            this.fallbackCategory = categoryLabel;
        }
        notifyDataSetChanged();
    }

    public ArrayList<MealDto> getCurrentMeals() {
        return new ArrayList<>(mealList);
    }

    @NonNull
    @Override
    public MealViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_api_recipe, parent, false);
        return new MealViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MealViewHolder holder, int position) {
        MealDto meal = mealList.get(position);
        holder.tvTitle.setText(TurkishTranslator.mealTitleToTurkish(meal.strMeal));

        String badge = (meal.strCategory != null && !meal.strCategory.isEmpty())
                ? meal.strCategory
                : fallbackCategory;
        holder.tvBadge.setText(TurkishTranslator.categoryToTurkish(badge));

        // Glide ile internetten hızlı önizleme (/preview) + tam görsel yedeğiyle yükleme
        String fullUrl = meal.strMealThumb != null ? meal.strMealThumb.trim() : "";
        if (!fullUrl.isEmpty()) {
            String thumbUrl = fullUrl.endsWith("/preview") ? fullUrl : fullUrl + "/preview";
            Glide.with(context)
                    .load(thumbUrl)
                    .error(Glide.with(context).load(fullUrl).centerCrop())
                    .placeholder(R.drawable.placeholder_recipe)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transition(DrawableTransitionOptions.withCrossFade(180))
                    .centerCrop()
                    .into(holder.ivThumb);
        } else {
            holder.ivThumb.setImageResource(R.drawable.placeholder_recipe);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMealClick(meal);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mealList.size();
    }

    static class MealViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumb;
        TextView tvTitle;
        TextView tvBadge;

        MealViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivApiMealThumb);
            tvTitle = itemView.findViewById(R.id.tvApiMealTitle);
            tvBadge = itemView.findViewById(R.id.tvApiMealBadge);
        }
    }
}
