package com.tarifdefteri.app.utils;

import com.tarifdefteri.app.database.AppDatabase;
import com.tarifdefteri.app.database.entities.Recipe;

import java.util.List;

/**
 * Yeni kayıt olan kullanıcı ilk girdiğinde defteri boş kalmasın diye
 * 3 tane hazır Türkçe örnek tarif ekleyen yardımcı sınıf.
 */
public class StarterRecipesHelper {

    private static final String OLD_SUTLAC_URL = "https://www.themealdb.com/images/media/meals/ytpstt1511814614.jpg";
    private static final String OLD_MAKARNA_URL = "https://www.themealdb.com/images/media/meals/ustsqw1468250014.jpg";

    private static final String NEW_SUTLAC_URL = "https://www.themealdb.com/images/media/meals/uryqru1511798039.jpg";
    private static final String CORBA_URL = "https://www.themealdb.com/images/media/meals/58oia61564916529.jpg";
    private static final String NEW_MAKARNA_URL = "https://www.themealdb.com/images/media/meals/uquqtu1511178042.jpg";

    public static void seedForUser(AppDatabase db, int userId) {
        if (db.recipeDao().countUserCreatedRecipes(userId) > 0) {
            fixStarterImagesIfNeeded(db, userId);
            return;
        }

        // 1. Tatlı - Fırında Kremalı Sütlaç
        Recipe sutlac = new Recipe(
                userId,
                "",
                "Fırında Kremalı Sütlaç",
                "Tatlı",
                "Türk Mutfağı",
                40,
                6,
                "• 1 litre süt\n• 1 su bardağı toz şeker\n• Yarım su bardağı pirinç\n• 2 yemek kaşığı buğday nişastası\n• 1 paket vanilin\n• 2 su bardağı su",
                "1. Pirinci 2 su bardağı su ile suyunu çekene kadar haşlayın.\n2. Süt ve şekeri ekleyip orta ateşte kaynamaya bırakın.\n3. Nişastayı yarım çay bardağı süt ile açıp tencereye yavaşça ilave edin.\n4. Kıvam alınca vanilini ekleyin ve ısıya dayanıklı kaselere paylaştırın.\n5. Tepsiye biraz su koyup 200°C fırının üst rafında üzeri kızarana kadar 15 dakika pişirin.",
                NEW_SUTLAC_URL,
                "",
                true,
                true
        );
        sutlac.setRating(5.0f);
        db.recipeDao().insertRecipe(sutlac);

        // 2. Çorba - Süzme Mercimek Çorbası
        Recipe corba = new Recipe(
                userId,
                "",
                "Süzme Mercimek Çorbası",
                "Çorba",
                "Türk Mutfağı",
                30,
                4,
                "• 1,5 su bardağı kırmızı mercimek\n• 1 adet orta boy soğan\n• 1 adet havuç\n• 1 adet patates\n• 2 yemek kaşığı tereyağı\n• 6 su bardağı sıcak su\n• Tuz, karabiber, kimyon",
                "1. Doğranmış soğanı tereyağında hafifçe kavurun.\n2. Küp doğranmış havuç, patates ve yıkanmış mercimeği tencereye alın.\n3. Sıcak suyu ekleyip sebzeler yumuşayana kadar 20 dakika pişirin.\n4. Blenderdan pürüzsüz olana kadar geçirin ve baharatlarını ekleyin.\n5. Üzerine naneli tereyağı gezdirerek sıcak servis yapın.",
                CORBA_URL,
                "",
                true,
                false
        );
        corba.setRating(4.5f);
        db.recipeDao().insertRecipe(corba);

        // 3. Ana Yemek - Kremalı Mantarlı Makarna
        Recipe makarna = new Recipe(
                userId,
                "",
                "Kremalı Mantarlı Makarna",
                "Ana Yemek",
                "İtalyan Mutfağı",
                25,
                3,
                "• 1 paket makarna (penne veya fettuccine)\n• 300 g kültür mantarı\n• 1 kutu sıvı krema (200 ml)\n• 2 diş sarımsak\n• 2 yemek kaşığı zeytinyağı\n• Rendelenmiş kaşar veya parmesan\n• Tuz, karabiber, kekik",
                "1. Makarnayı bol tuzlu kaynar suda paket süresine göre haşlayın.\n2. Geniş bir tavada zeytinyağı ile dilimlenmiş mantarları suyunu salıp çekene kadar soteleyin.\n3. Ezilmiş sarımsak ve kremayı ekleyip kısık ateşte 3-4 dakika kaynatın.\n4. Haşlanan makarnayı sosun içine alın, yarım kepçe makarna suyu ve peynirle harmanlayın.\n5. Kekik ve karabiber serperek sıcak servis edin.",
                NEW_MAKARNA_URL,
                "",
                true,
                true
        );
        makarna.setRating(4.5f);
        db.recipeDao().insertRecipe(makarna);
    }

    // Önceki sürümde yanlış görsel URL'siyle kaydedilmiş başlangıç tariflerini otomatik düzeltir
    public static void fixStarterImagesIfNeeded(AppDatabase db, int userId) {
        List<Recipe> existing = db.recipeDao().getUserCreatedRecipes(userId);
        for (Recipe r : existing) {
            String url = r.getImageUrl() != null ? r.getImageUrl().trim() : "";
            if ("Fırında Kremalı Sütlaç".equals(r.getTitle())
                    && (OLD_SUTLAC_URL.equals(url) || url.contains("share.google"))) {
                r.setImageUrl(NEW_SUTLAC_URL);
                db.recipeDao().updateRecipe(r);
            } else if ("Kremalı Mantarlı Makarna".equals(r.getTitle()) && OLD_MAKARNA_URL.equals(url)) {
                r.setImageUrl(NEW_MAKARNA_URL);
                db.recipeDao().updateRecipe(r);
            }
        }
    }
}
