package com.tarifdefteri.app.adapters;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.tarifdefteri.app.R;
import com.tarifdefteri.app.database.entities.Recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Room veritabanında saklanan yerel tarifleri ve favorileri listeleyen RecyclerView Adapter sınıfı.
 */
public class LocalRecipeAdapter extends RecyclerView.Adapter<LocalRecipeAdapter.LocalViewHolder> {

    public interface OnLocalRecipeActionListener {
        void onRecipeClick(Recipe recipe);
        void onEditClick(Recipe recipe);
        void onDeleteClick(Recipe recipe);
    }

    private final Context context;
    private final List<Recipe> recipes = new ArrayList<>();
    private final OnLocalRecipeActionListener listener;

    public LocalRecipeAdapter(Context context, OnLocalRecipeActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setRecipes(List<Recipe> list) {
        recipes.clear();
        if (list != null) {
            recipes.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LocalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_local_recipe, parent, false);
        return new LocalViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LocalViewHolder holder, int position) {
        Recipe recipe = recipes.get(position);
        holder.tvTitle.setText(recipe.getTitle());
        holder.tvCategory.setText(recipe.getCategory());
        float ratingVal = recipe.getRating() > 0 ? recipe.getRating() : 4.0f;
        holder.tvRating.setText(String.format(Locale.getDefault(), "★ %.1f / 5", ratingVal));

        if (recipe.isUserCreated()) {
            holder.tvMeta.setText(recipe.getPrepTimeMinutes() + " dk • " + recipe.getServings() + " kişilik");
            holder.btnEdit.setVisibility(View.VISIBLE);
        } else {
            String area = (recipe.getArea() != null && !recipe.getArea().isEmpty())
                    ? recipe.getArea()
                    : "API Favori";
            holder.tvMeta.setText(area);
            // API'den kaydedilen favorilerde düzenleme yerine sadece inceleme ve silme gösterilir
            holder.btnEdit.setVisibility(View.GONE);
        }

        if (recipe.getImageUrl() != null && !recipe.getImageUrl().trim().isEmpty()) {
            String src = recipe.getImageUrl().trim();
            holder.ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(context)
                    .load(src.startsWith("content://") ? Uri.parse(src) : src)
                    .placeholder(R.drawable.placeholder_recipe)
                    .error(R.drawable.placeholder_recipe)
                    .centerCrop()
                    .into(holder.ivThumb);
        } else {
            holder.ivThumb.setImageResource(R.drawable.ic_recipe_book);
            holder.ivThumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        }

        holder.itemView.setOnClickListener(v -> listener.onRecipeClick(recipe));
        holder.btnEdit.setOnClickListener(v -> listener.onEditClick(recipe));
        holder.btnDelete.setOnClickListener(v -> listener.onDeleteClick(recipe));
    }

    @Override
    public int getItemCount() {
        return recipes.size();
    }

    static class LocalViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumb;
        TextView tvTitle, tvCategory, tvMeta, tvRating;
        ImageButton btnEdit, btnDelete;

        LocalViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivLocalThumb);
            tvTitle = itemView.findViewById(R.id.tvLocalTitle);
            tvCategory = itemView.findViewById(R.id.tvLocalCategory);
            tvMeta = itemView.findViewById(R.id.tvLocalMeta);
            tvRating = itemView.findViewById(R.id.tvLocalRating);
            btnEdit = itemView.findViewById(R.id.btnLocalEdit);
            btnDelete = itemView.findViewById(R.id.btnLocalDelete);
        }
    }
}
