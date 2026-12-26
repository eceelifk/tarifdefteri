package com.tarifdefteri.app.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.tarifdefteri.app.database.daos.RecipeDao;
import com.tarifdefteri.app.database.daos.UserDao;
import com.tarifdefteri.app.database.entities.Recipe;
import com.tarifdefteri.app.database.entities.User;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Uygulamanın tekil (Singleton) Room veritabanı sınıfı.
 * Veritabanı işlemleri ana iş parçacığını (UI Thread) kilitlememek için
 * databaseWriteExecutor havuzunda arka planda çalıştırılır.
 */
@Database(entities = {User.class, Recipe.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;

    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public abstract UserDao userDao();

    public abstract RecipeDao recipeDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "tarif_defteri_db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
