package com.tarifdefteri.app.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * TheMealDB REST API'den gelen İngilizce kategori, mutfak, tarif adı, malzeme,
 * ölçü birimi ve yapılış adımlarını Türkçeye çeviren yardımcı sınıf.
 */
public class TurkishTranslator {

    public interface TranslationCallback {
        void onTranslated(String turkishText);
    }

    private static final Locale TR = new Locale("tr", "TR");

    private static final Map<String, String> CATEGORY_EN_TO_TR = new HashMap<>();
    private static final Map<String, String> CATEGORY_TR_TO_EN = new HashMap<>();
    private static final Map<String, String> AREA_EN_TO_TR = new HashMap<>();
    private static final Map<String, String> SEARCH_TR_TO_EN = new HashMap<>();
    private static final Map<String, String> EXACT_MEAL_TITLES = new HashMap<>();
    private static final Map<String, String> WORD_EN_TO_TR = new LinkedHashMap<>();
    private static final Map<String, String> INGREDIENT_PHRASES = new LinkedHashMap<>();
    private static final Map<String, String> MEASURE_PHRASES = new LinkedHashMap<>();

    static {
        // Kategori isimleri (İngilizce -> Türkçe)
        addCategory("Dessert", "Tatlılar");
        addCategory("Chicken", "Tavuk");
        addCategory("Pasta", "Makarna");
        addCategory("Beef", "Et Yemekleri");
        addCategory("Seafood", "Deniz Ürünleri");
        addCategory("Vegetarian", "Vejetaryen");
        addCategory("Vegan", "Vegan");
        addCategory("Breakfast", "Kahvaltı");
        addCategory("Starter", "Başlangıçlar");
        addCategory("Side", "Yan Lezzetler");
        addCategory("Lamb", "Kuzu");
        addCategory("Pork", "Domuz");
        addCategory("Goat", "Oğlak");
        addCategory("Miscellaneous", "Diğer");

        // Mutfak adları
        AREA_EN_TO_TR.put("turkish", "Türk");
        AREA_EN_TO_TR.put("italian", "İtalyan");
        AREA_EN_TO_TR.put("french", "Fransız");
        AREA_EN_TO_TR.put("american", "Amerikan");
        AREA_EN_TO_TR.put("british", "İngiliz");
        AREA_EN_TO_TR.put("greek", "Yunan");
        AREA_EN_TO_TR.put("mexican", "Meksika");
        AREA_EN_TO_TR.put("chinese", "Çin");
        AREA_EN_TO_TR.put("japanese", "Japon");
        AREA_EN_TO_TR.put("indian", "Hint");
        AREA_EN_TO_TR.put("spanish", "İspanyol");
        AREA_EN_TO_TR.put("norway", "Norveç");
        AREA_EN_TO_TR.put("norwegian", "Norveç");
        AREA_EN_TO_TR.put("egyptian", "Mısır");
        AREA_EN_TO_TR.put("moroccan", "Fas");
        AREA_EN_TO_TR.put("thai", "Tayland");
        AREA_EN_TO_TR.put("russian", "Rus");
        AREA_EN_TO_TR.put("polish", "Polonya");
        AREA_EN_TO_TR.put("portuguese", "Portekiz");
        AREA_EN_TO_TR.put("canadian", "Kanada");
        AREA_EN_TO_TR.put("dutch", "Hollanda");
        AREA_EN_TO_TR.put("irish", "İrlanda");
        AREA_EN_TO_TR.put("vietnamese", "Vietnam");
        AREA_EN_TO_TR.put("malaysian", "Malezya");
        AREA_EN_TO_TR.put("jamaican", "Jamaika");
        AREA_EN_TO_TR.put("tunisian", "Tunus");
        AREA_EN_TO_TR.put("croatian", "Hırvat");
        AREA_EN_TO_TR.put("filipino", "Filipin");
        AREA_EN_TO_TR.put("ukrainian", "Ukrayna");
        AREA_EN_TO_TR.put("syrian", "Suriye");
        AREA_EN_TO_TR.put("lebanese", "Lübnan");
        AREA_EN_TO_TR.put("argentinian", "Arjantin");
        AREA_EN_TO_TR.put("unknown", "Dünya");

        // Türkçe arama kelimelerini TheMealDB'nin anlayacağı İngilizce karşılıklarına çevirme
        SEARCH_TR_TO_EN.put("tavuk", "Chicken");
        SEARCH_TR_TO_EN.put("makarna", "Pasta");
        SEARCH_TR_TO_EN.put("kek", "Cake");
        SEARCH_TR_TO_EN.put("pasta", "Cake");
        SEARCH_TR_TO_EN.put("çorba", "Soup");
        SEARCH_TR_TO_EN.put("corba", "Soup");
        SEARCH_TR_TO_EN.put("salata", "Salad");
        SEARCH_TR_TO_EN.put("tatlı", "Cake");
        SEARCH_TR_TO_EN.put("tatli", "Cake");
        SEARCH_TR_TO_EN.put("balık", "Fish");
        SEARCH_TR_TO_EN.put("balik", "Fish");
        SEARCH_TR_TO_EN.put("pilav", "Rice");
        SEARCH_TR_TO_EN.put("et", "Beef");
        SEARCH_TR_TO_EN.put("kahvaltı", "Egg");
        SEARCH_TR_TO_EN.put("kahvalti", "Egg");
        SEARCH_TR_TO_EN.put("kurabiye", "Cookie");
        SEARCH_TR_TO_EN.put("pankek", "Pancake");
        SEARCH_TR_TO_EN.put("çikolata", "Chocolate");
        SEARCH_TR_TO_EN.put("cikolata", "Chocolate");
        SEARCH_TR_TO_EN.put("çilek", "Strawberry");
        SEARCH_TR_TO_EN.put("cilek", "Strawberry");
        SEARCH_TR_TO_EN.put("patates", "Potato");
        SEARCH_TR_TO_EN.put("börek", "Pie");
        SEARCH_TR_TO_EN.put("borek", "Pie");
        SEARCH_TR_TO_EN.put("köfte", "Meatball");
        SEARCH_TR_TO_EN.put("kofte", "Meatball");
        SEARCH_TR_TO_EN.put("somon", "Salmon");
        SEARCH_TR_TO_EN.put("mantar", "Mushroom");
        SEARCH_TR_TO_EN.put("elma", "Apple");

        // Sık çıkan tarif isimleri için birebir Türkçe karşılıklar
        // Tatlılar
        addTitle("Æbleskiver", "Puf Pankek Topları");
        addTitle("Alfajores", "Karamelli Dolgulu Kurabiye");
        addTitle("Anzac biscuits", "Yulaflı Çıtır Kurabiye");
        addTitle("Apam balik", "Fıstıklı Katlama Pankek");
        addTitle("Apple & Blackberry Crumble", "Elmalı Böğürtlenli Kıtır Tatlı");
        addTitle("Apple cake", "Elmalı Tarçınlı Kek");
        addTitle("Apple Frangipan Tart", "Bademli Elmalı Tart");
        addTitle("Apple Pie", "Klasik Elmalı Turta");
        addTitle("Apple pie pops", "Çubuklu Mini Elmalı Turta");
        addTitle("Apricot & Turkish delight mess", "Kayısılı Lokumlu Kremalı Tatlı");
        addTitle("Arnhemse meisjes", "Şekerli Milföy Kurabiye");
        addTitle("Arra të Mbushura me Fik Walnut Stuffed Figs (with Fig Syrup)", "Cevizli Şerbetli İncir Tatlısı");
        addTitle("Bakewell tart", "Bademli Reçelli Tart");
        addTitle("Banana Pancakes", "Muzlu Pankek");
        addTitle("Battenberg Cake", "Dama Desenli Bademli Kek");
        addTitle("BeaverTails", "Tarçınlı Çıtır Hamur Tatlısı");
        addTitle("Blackberry Fool", "Böğürtlenli Kremalı Kup");
        addTitle("Bread and Butter Pudding", "Fırında Ekmek Pudingi");
        addTitle("Budino Di Ricotta", "Ricotta Peynirli İtalyan Pudingi");
        addTitle("Canadian Butter Tarts", "Karamelli Tereyağlı Tart");
        addTitle("Carrot Cake", "Havuçlu Cevizli Kek");
        addTitle("Cashew Ghoriba Biscuits", "Kajulu Ağızda Dağılan Kurabiye");
        addTitle("Chelsea Buns", "Tarçınlı Rulo Çörek");
        addTitle("Chinon Apple Tarts", "Elmalı Milföy Tart");
        addTitle("Choc Chip Pecan Pie", "Damla Çikolatalı Cevizli Turta");
        addTitle("Chocolate Avocado Mousse", "Avokadolu Çikolatalı Mus");
        addTitle("Chocolate Caramel Crispy", "Karamelli Çıtır Çikolata");
        addTitle("Chocolate Gateau", "Kremalı Çikolatalı Pasta");
        addTitle("Chocolate Raspberry Brownies", "Ahududulu Çikolatalı Brownie");
        addTitle("Chocolate Souffle", "Akışkan Çikolatalı Sufle");
        addTitle("Christmas Cake", "Kuru Meyveli Baharatlı Kek");
        addTitle("Christmas Pudding Flapjack", "Yulaflı Meyveli Bar");
        addTitle("Classic Christmas pudding", "Klasik Meyveli Puding");
        addTitle("Dundee cake", "Bademli Üzümlü Kek");
        addTitle("Eccles Cakes", "Kuş Üzümlü Milföy Çörek");
        addTitle("Eton Mess", "Çilekli Merengli Kup");
        addTitle("Honey Yogurt Cheesecake", "Ballı Yoğurtlu Cheesecake");
        addTitle("Hot Chocolate Fudge", "Sıcak Çikolatalı Fudge");
        addTitle("Jam Roly-Poly", "Reçelli Rulo Tatlı");
        addTitle("Key Lime Pie", "Misket Limonlu Turta");
        addTitle("Krispy Kreme Donut", "Glazürlü Yumuşak Donut");
        addTitle("Madeira Cake", "Limonlu Klasik Kek");
        addTitle("Mince Pies", "Kuru Meyveli Mini Turta");
        addTitle("Nanaimo Bars", "Üç Katlı Çikolatalı Bar");
        addTitle("New York cheesecake", "Klasik New York Cheesecake");
        addTitle("Pancakes", "Klasik Yumuşak Pankek");
        addTitle("Parkin Cake", "Zencefilli Pekmezli Kek");
        addTitle("Peach & Blueberry Grunt", "Şeftalili Yaban Mersinli Tatlı");
        addTitle("Peanut Butter Cheesecake", "Fıstık Ezmeli Cheesecake");
        addTitle("Peanut Butter Cookies", "Fıstık Ezmeli Kurabiye");
        addTitle("Pear Tarte Tatin", "Karamelize Armutlu Tart");
        addTitle("Polskie Naleśniki (Polish Pancakes)", "Dolgulu Yumuşak Krep");
        addTitle("Portuguese custard tarts", "Portekiz Usulü Kremalı Tart");
        addTitle("Pumpkin Pie", "Balkabaklı Tarçınlı Turta");
        addTitle("Rock Cakes", "Üzümlü Kıtır Çörek");
        addTitle("Rocky Road Fudge", "Marshmallowlu Çikolatalı Bar");
        addTitle("Rogaliki (Polish Croissant Cookies)", "Reçelli Ay Çöreği Kurabiye");
        addTitle("Salted Caramel Cheescake", "Tuzlu Karamelli Cheesecake");
        addTitle("Seri muka kuih", "Hindistan Cevizli Katmanlı Tatlı");
        addTitle("Spotted Dick", "Üzümlü Buharda Puding");
        addTitle("Sticky Toffee Pudding", "Karamel Soslu Hurmalı Kek");
        addTitle("Strawberries Romanoff", "Kremalı Çilekli Kup");
        addTitle("Strawberry Rhubarb Pie", "Çilekli Turta");
        addTitle("Sugar Pie", "Karamelli Şekerli Turta");
        addTitle("Summer Pudding", "Orman Meyveli Yaz Pudingi");
        addTitle("Tarte Tatin", "Karamelize Elmalı Ters Tart");
        addTitle("Timbits", "Mini Lokma Donut Topları");
        addTitle("Treacle Tart", "Pekmezli Kıtır Tart");
        addTitle("Tunisian Orange Cake", "Portakallı Bademli Kek");
        addTitle("Walnut Roll Gužvara", "Cevizli Rulo Çörek");
        addTitle("White chocolate creme brulee", "Beyaz Çikolatalı Krem Brüle");

        // Tavuk
        addTitle("15-minute chicken & halloumi burgers", "15 Dakikada Hellimli Tavuk Burger");
        addTitle("Ayam Percik", "Baharatlı Hindistan Cevizli Tavuk");
        addTitle("Belgian Waterzooi Chicken", "Sebzeli Kremalı Tavuk Yemeği");
        addTitle("Bengali Chicken Curry with Potatoes", "Patatesli Körili Tavuk");
        addTitle("Brown Stew Chicken", "Özel Soslu Güveçte Tavuk");
        addTitle("Chick-Fil-A Sandwich", "Çıtır Tavuklu Sandviç");
        addTitle("Chicken & chorizo rice pot", "Sucuklu Tavuklu Sebzeli Pilav");
        addTitle("Chicken & mushroom Hotpot", "Mantarlı Fırında Tavuk Güveç");
        addTitle("Chicken Alfredo Primavera", "Sebzeli Kremalı Tavuklu Makarna");
        addTitle("Chicken and Potato Roti", "Patatesli Tavuklu Lavaş Dürüm");
        addTitle("Chicken Basquaise", "Biberli Domatesli Soslu Tavuk");
        addTitle("Chicken Congee", "Zencefilli Tavuklu Pirinç Çorbası");

        // Makarna
        addTitle("Chilli prawn linguine", "Acılı Karidesli Linguine Makarna");
        addTitle("Fettuccine Alfredo", "Kremalı Fettuccine Alfredo");
        addTitle("Fettucine alfredo", "Kremalı Fettuccine Alfredo");
        addTitle("Grilled Mac and Cheese Sandwich", "Kızarmış Peynirli Makarnalı Tost");
        addTitle("Lasagna Sandwiches", "Lazanya Soslu Sıcak Sandviç");
        addTitle("Lasagne", "Kıymalı Beşamel Soslu Lazanya");
        addTitle("Macaroni Pie", "Fırında Peynirli Makarna Böreği");
        addTitle("Macaroni Pudding", "Fırında Tatlı Makarna Pudingi");
        addTitle("Pilchard puttanesca", "Zeytinli Domatesli Balıklı Makarna");
        addTitle("Spaghetti alla Carbonara", "Kremalı Spagetti Carbonara");
        addTitle("Syrian Spaghetti", "Baharatlı Soslu Spagetti");
        addTitle("Venetian Duck Ragu", "Özel Soslu Venedik Makarnası");

        // Kahvaltı
        addTitle("Antiguan Breakfast (Chop Up and ‘Saltfish’)", "Sebzeli Geleneksel Kahvaltı Tabağı");
        addTitle("Bread omelette", "Ekmekli Pratik Omlet");
        addTitle("Breakfast Potatoes", "Baharatlı Kahvaltılık Patates");
        addTitle("Dutch poffertjes (mini pancakes)", "Hollanda Usulü Mini Pankek");
        addTitle("English Breakfast", "Klasik İngiliz Kahvaltısı");
        addTitle("Flija Layered Pancake / Crepe", "Kat Kat Fırın Krep Böreği");
        addTitle("Fruit and Cream Cheese Breakfast Pastries", "Meyveli Krem Peynirli Çörek");
        addTitle("Full English Breakfast", "Zengin İngiliz Kahvaltı Tabağı");
        addTitle("Grits", "Tereyağlı Mısır İrmiği Lapası");
        addTitle("Home-made Mandazi", "Ev Yapımı Yumuşak Pişi");
        addTitle("Jamaican Cornmeal Porridge", "Tarçınlı Mısır Unu Lapası");
        addTitle("Oatmeal pancakes", "Yulaflı Sağlıklı Pankek");

        // Deniz Ürünleri
        addTitle("Acaraje black-eyed pea fritters with shrimp filling", "Karides Dolgulu Börülce Mücveri");
        addTitle("Amok Trey – Cambodian Fish Curry", "Körili Hindistan Cevizli Balık");
        addTitle("Arroz con gambas y calamar", "Karidesli Kalamarlı Pilav");
        addTitle("Bahia-style Moqueca prawn stew", "Soslu Karides Güveç");
        addTitle("Baked salmon with fennel & tomatoes", "Domatesli Fırında Somon");
        addTitle("Balchi di Pisca", "Baharatlı Balık Köftesi");
        addTitle("Bang bang prawn salad", "Özel Soslu Karides Salatası");
        addTitle("Bangladeshi fish curry with daikon", "Sebzeli Körili Balık Yemeği");
        addTitle("Barramundi with Moroccan spices", "Fas Baharatlı Izgara Balık");
        addTitle("Cajun spiced fish tacos", "Cajun Baharatlı Balıklı Taco");
        addTitle("Camaro Grelhado Com Molho Cru (Grilled Prawns with Green Onion Sauce)", "Yeşil Soğan Soslu Izgara Karides");
        addTitle("Cayman-Style Lobster", "Tereyağlı Özel Istakoz");

        // Vejetaryen
        addTitle("Air fryer patatas bravas", "Acı Soslu Çıtır Patates");
        addTitle("Algerian Flafla (Bell Pepper Salad)", "Közlenmiş Biber Salatası");
        addTitle("Aubergine & hummus grills", "Humuslu Izgara Patlıcan");
        addTitle("Aubergine couscous salad", "Patlıcanlı Kuskus Salatası");
        addTitle("Avocado dip with new potatoes", "Avokado Soslu Taze Patates");
        addTitle("Baingan Bharta", "Baharatlı Köz Patlıcan Ezmesi");
        addTitle("Beetroot & red cabbage sauerkraut", "Pancarlı Kırmızı Lahana Turşusu");
        addTitle("Beetroot latkes", "Çıtır Pancar Mücveri");
        addTitle("Beetroot Soup (Borscht)", "Kırmızı Pancar Çorbası");
        addTitle("Black Beans Hotpot", "Siyah Fasulyeli Sebze Güveç");
        addTitle("Braised stuffed cabbage", "Zeytinyağlı Lahana Sarması");
        addTitle("Cabbage Soup (Shchi)", "Sebzeli Lahana Çorbası");

        // Et Yemekleri
        addTitle("Algerian Kefta (Meatballs)", "Baharatlı Soslu Köfte");
        addTitle("Arepa Pabellón", "Tiftik Etli Mısır Ekmeği");
        addTitle("Arepa pelua", "Peynirli Etli Mısır Ekmeği");
        addTitle("Asado", "Izgara Dana Eti");
        addTitle("Aussie Burgers", "Özel Soslu Ev Burgeri");
        addTitle("Barbados Pepperpot", "Baharatlı Et Güveç");
        addTitle("Beef and Broccoli Stir-Fry", "Brokolili Sote Dana Eti");
        addTitle("Beef and Mustard Pie", "Hardallı Etli Turta Börek");
        addTitle("Beef and Oyster pie", "Özel Soslu Etli Fırın Böreği");
        addTitle("Beef Asado", "Fırında Marine Dana Eti");
        addTitle("Beef Banh Mi Bowls with Sriracha Mayo, Carrot & Pickled Cucumber", "Sebzeli Soslu Et Kasesi");
        addTitle("Beef Bourguignon", "Fransız Usulü Et Yahni");

        // Başlangıçlar
        addTitle("Ajo blanco", "Bademli Soğuk Sarımsak Çorbası");
        addTitle("Baked brie with sorrel jam", "Reçelli Fırında Brie Peyniri");
        addTitle("Black Bean soup", "Siyah Fasulye Çorbası");
        addTitle("Broccoli & Stilton soup", "Brokolili Peynirli Çorba");
        addTitle("Clam chowder", "Kremalı Deniz Mahsullü Çorba");
        addTitle("Colombian Style Stuffed Potatoes", "İçli Çıtır Patates Topları");
        addTitle("Cream Cheese Tart", "Krem Peynirli Tuzlu Tart");
        addTitle("Creamy Tomato Soup", "Kremalı Domates Çorbası");
        addTitle("Dominican Bakes", "Sıcak Kızarmış Hamur Pişi");
        addTitle("Mantu Afghan Dumpling", "Baharatlı Buharda Mantı");
        addTitle("Oyster Mushroom Soup", "İstiridye Mantarı Çorbası");
        addTitle("Paracuca (Roasted Peanuts)", "Karamelize Kavrulmuş Fıstık");

        // Yukarıdaki listede olmayan tarif isimleri için kelime bazlı yedek sözlük
        WORD_EN_TO_TR.put("chicken", "Tavuk");
        WORD_EN_TO_TR.put("beef", "Dana Eti");
        WORD_EN_TO_TR.put("lamb", "Kuzu");
        WORD_EN_TO_TR.put("fish", "Balık");
        WORD_EN_TO_TR.put("salmon", "Somon");
        WORD_EN_TO_TR.put("prawn", "Karides");
        WORD_EN_TO_TR.put("prawns", "Karides");
        WORD_EN_TO_TR.put("shrimp", "Karides");
        WORD_EN_TO_TR.put("soup", "Çorbası");
        WORD_EN_TO_TR.put("salad", "Salatası");
        WORD_EN_TO_TR.put("cake", "Keki");
        WORD_EN_TO_TR.put("pie", "Turtası");
        WORD_EN_TO_TR.put("tart", "Tartı");
        WORD_EN_TO_TR.put("pudding", "Pudingi");
        WORD_EN_TO_TR.put("pancakes", "Pankek");
        WORD_EN_TO_TR.put("pancake", "Pankek");
        WORD_EN_TO_TR.put("cookies", "Kurabiye");
        WORD_EN_TO_TR.put("biscuits", "Kurabiye");
        WORD_EN_TO_TR.put("pasta", "Makarna");
        WORD_EN_TO_TR.put("spaghetti", "Spagetti");
        WORD_EN_TO_TR.put("rice", "Pilav");
        WORD_EN_TO_TR.put("stew", "Yahni");
        WORD_EN_TO_TR.put("curry", "Körili");
        WORD_EN_TO_TR.put("burger", "Burger");
        WORD_EN_TO_TR.put("burgers", "Burger");
        WORD_EN_TO_TR.put("sandwich", "Sandviç");
        WORD_EN_TO_TR.put("omelette", "Omlet");
        WORD_EN_TO_TR.put("bread", "Ekmek");
        WORD_EN_TO_TR.put("chocolate", "Çikolatalı");
        WORD_EN_TO_TR.put("strawberry", "Çilekli");
        WORD_EN_TO_TR.put("apple", "Elmalı");
        WORD_EN_TO_TR.put("banana", "Muzlu");
        WORD_EN_TO_TR.put("lemon", "Limonlu");
        WORD_EN_TO_TR.put("orange", "Portakallı");
        WORD_EN_TO_TR.put("honey", "Ballı");
        WORD_EN_TO_TR.put("creamy", "Kremalı");
        WORD_EN_TO_TR.put("cream", "Kremalı");
        WORD_EN_TO_TR.put("cheese", "Peynirli");
        WORD_EN_TO_TR.put("garlic", "Sarımsaklı");
        WORD_EN_TO_TR.put("mushroom", "Mantarlı");
        WORD_EN_TO_TR.put("potato", "Patatesli");
        WORD_EN_TO_TR.put("potatoes", "Patates");
        WORD_EN_TO_TR.put("tomato", "Domatesli");
        WORD_EN_TO_TR.put("spicy", "Acılı");
        WORD_EN_TO_TR.put("grilled", "Izgara");
        WORD_EN_TO_TR.put("baked", "Fırında");
        WORD_EN_TO_TR.put("fried", "Kızarmış");
        WORD_EN_TO_TR.put("roasted", "Fırınlanmış");
        WORD_EN_TO_TR.put("stuffed", "Dolgulu");
        WORD_EN_TO_TR.put("with", "ile");
        WORD_EN_TO_TR.put("and", "ve");

        // Malzeme ve ölçü birimi sözlüğü
        INGREDIENT_PHRASES.put("granulated sugar", "Toz Şeker");
        INGREDIENT_PHRASES.put("powdered sugar", "Pudra Şekeri");
        INGREDIENT_PHRASES.put("icing sugar", "Pudra Şekeri");
        INGREDIENT_PHRASES.put("caster sugar", "İnce Toz Şeker");
        INGREDIENT_PHRASES.put("brown sugar", "Esmer Şeker");
        INGREDIENT_PHRASES.put("baking powder", "Kabartma Tozu");
        INGREDIENT_PHRASES.put("baking soda", "Karbonat");
        INGREDIENT_PHRASES.put("bicarbonate of soda", "Karbonat");
        INGREDIENT_PHRASES.put("plain flour", "Un");
        INGREDIENT_PHRASES.put("all-purpose flour", "Un");
        INGREDIENT_PHRASES.put("self-raising flour", "Kendinden Kabaran Un");
        INGREDIENT_PHRASES.put("olive oil", "Zeytinyağı");
        INGREDIENT_PHRASES.put("vegetable oil", "Sıvı Yağ");
        INGREDIENT_PHRASES.put("sunflower oil", "Ayçiçek Yağı");
        INGREDIENT_PHRASES.put("vanilla extract", "Vanilya Özütü");
        INGREDIENT_PHRASES.put("raspberry jam", "Ahududu Reçeli");
        INGREDIENT_PHRASES.put("strawberry jam", "Çilek Reçeli");
        INGREDIENT_PHRASES.put("cream cheese", "Krem Peynir");
        INGREDIENT_PHRASES.put("heavy cream", "Sıvı Krema");
        INGREDIENT_PHRASES.put("double cream", "Krema");
        INGREDIENT_PHRASES.put("sour cream", "Ekşi Krema");
        INGREDIENT_PHRASES.put("peanut butter", "Fıstık Ezmesi");
        INGREDIENT_PHRASES.put("black pepper", "Karabiber");
        INGREDIENT_PHRASES.put("red pepper", "Kırmızı Biber");
        INGREDIENT_PHRASES.put("green onion", "Yeşil Soğan");
        INGREDIENT_PHRASES.put("spring onions", "Taze Soğan");
        INGREDIENT_PHRASES.put("garlic clove", "Sarımsak");
        INGREDIENT_PHRASES.put("chicken breast", "Tavuk Göğsü");
        INGREDIENT_PHRASES.put("chicken thighs", "Tavuk But");
        INGREDIENT_PHRASES.put("minced beef", "Dana Kıyma");
        INGREDIENT_PHRASES.put("coconut milk", "Hindistan Cevizi Sütü");
        INGREDIENT_PHRASES.put("soy sauce", "Soya Sosu");
        INGREDIENT_PHRASES.put("tomato puree", "Domates Salçası");
        INGREDIENT_PHRASES.put("buttermilk", "Ekşi Süt / Ayran");
        INGREDIENT_PHRASES.put("cardamom", "Kakule");
        INGREDIENT_PHRASES.put("cinnamon", "Tarçın");
        INGREDIENT_PHRASES.put("flour", "Un");
        INGREDIENT_PHRASES.put("salt", "Tuz");
        INGREDIENT_PHRASES.put("sugar", "Şeker");
        INGREDIENT_PHRASES.put("butter", "Tereyağı");
        INGREDIENT_PHRASES.put("eggs", "Yumurta");
        INGREDIENT_PHRASES.put("egg", "Yumurta");
        INGREDIENT_PHRASES.put("milk", "Süt");
        INGREDIENT_PHRASES.put("water", "Su");
        INGREDIENT_PHRASES.put("honey", "Bal");
        INGREDIENT_PHRASES.put("lemon", "Limon");
        INGREDIENT_PHRASES.put("orange", "Portakal");
        INGREDIENT_PHRASES.put("onion", "Soğan");
        INGREDIENT_PHRASES.put("onions", "Soğan");
        INGREDIENT_PHRASES.put("garlic", "Sarımsak");
        INGREDIENT_PHRASES.put("tomatoes", "Domates");
        INGREDIENT_PHRASES.put("tomato", "Domates");
        INGREDIENT_PHRASES.put("potatoes", "Patates");
        INGREDIENT_PHRASES.put("potato", "Patates");
        INGREDIENT_PHRASES.put("carrots", "Havuç");
        INGREDIENT_PHRASES.put("carrot", "Havuç");
        INGREDIENT_PHRASES.put("mushrooms", "Mantar");
        INGREDIENT_PHRASES.put("mushroom", "Mantar");
        INGREDIENT_PHRASES.put("cheese", "Peynir");
        INGREDIENT_PHRASES.put("cream", "Krema");
        INGREDIENT_PHRASES.put("yogurt", "Yoğurt");
        INGREDIENT_PHRASES.put("rice", "Pirinç");
        INGREDIENT_PHRASES.put("pasta", "Makarna");
        INGREDIENT_PHRASES.put("oats", "Yulaf");
        INGREDIENT_PHRASES.put("walnuts", "Ceviz");
        INGREDIENT_PHRASES.put("almonds", "Badem");
        INGREDIENT_PHRASES.put("apples", "Elma");
        INGREDIENT_PHRASES.put("apple", "Elma");
        INGREDIENT_PHRASES.put("bananas", "Muz");
        INGREDIENT_PHRASES.put("banana", "Muz");
        INGREDIENT_PHRASES.put("chocolate", "Çikolata");
        INGREDIENT_PHRASES.put("cocoa", "Kakao");
        INGREDIENT_PHRASES.put("parsley", "Maydanoz");
        INGREDIENT_PHRASES.put("mint", "Nane");
        INGREDIENT_PHRASES.put("oregano", "Kekik");
        INGREDIENT_PHRASES.put("thyme", "Kekik");
        INGREDIENT_PHRASES.put("basil", "Fesleğen");
        INGREDIENT_PHRASES.put("cumin", "Kimyon");
        INGREDIENT_PHRASES.put("paprika", "Kırmızı Toz Biber");
        INGREDIENT_PHRASES.put("pepper", "Karabiber");
        INGREDIENT_PHRASES.put("ginger", "Zencefil");
        INGREDIENT_PHRASES.put("spinach", "Ispanak");
        INGREDIENT_PHRASES.put("broccoli", "Brokoli");
        INGREDIENT_PHRASES.put("chicken", "Tavuk");
        INGREDIENT_PHRASES.put("beef", "Dana Eti");
        INGREDIENT_PHRASES.put("salmon", "Somon");
        INGREDIENT_PHRASES.put("prawns", "Karides");
        INGREDIENT_PHRASES.put("shrimp", "Karides");

        MEASURE_PHRASES.put("for greasing", "Yağlamak için");
        MEASURE_PHRASES.put("for frying", "Kızartmak için");
        MEASURE_PHRASES.put("to serve", "Servis için");
        MEASURE_PHRASES.put("to taste", "İsteğe göre");
        MEASURE_PHRASES.put("sprinkling", "Üzeri için");
        MEASURE_PHRASES.put("tablespoons", "yemek kaşığı");
        MEASURE_PHRASES.put("tablespoon", "yemek kaşığı");
        MEASURE_PHRASES.put("tblsp", "yemek kaşığı");
        MEASURE_PHRASES.put("tbsp", "yemek kaşığı");
        MEASURE_PHRASES.put("teaspoons", "çay kaşığı");
        MEASURE_PHRASES.put("teaspoon", "çay kaşığı");
        MEASURE_PHRASES.put("tsp", "çay kaşığı");
        MEASURE_PHRASES.put("cups", "su bardağı");
        MEASURE_PHRASES.put("cup", "su bardağı");
        MEASURE_PHRASES.put("scoop", "top");
        MEASURE_PHRASES.put("pinch", "tutam");
        MEASURE_PHRASES.put("cloves", "diş");
        MEASURE_PHRASES.put("clove", "diş");
        MEASURE_PHRASES.put("slices", "dilim");
        MEASURE_PHRASES.put("slice", "dilim");
        MEASURE_PHRASES.put("large", "büyük");
        MEASURE_PHRASES.put("medium", "orta boy");
        MEASURE_PHRASES.put("small", "küçük");
        MEASURE_PHRASES.put("chopped", "doğranmış");
        MEASURE_PHRASES.put("diced", "küp doğranmış");
        MEASURE_PHRASES.put("sliced", "dilimlenmiş");
        MEASURE_PHRASES.put("grated", "rendelenmiş");
        MEASURE_PHRASES.put("melted", "eritilmiş");
        MEASURE_PHRASES.put("finely", "ince");
        MEASURE_PHRASES.put("fresh", "taze");
    }

    private static void addCategory(String en, String tr) {
        CATEGORY_EN_TO_TR.put(en.toLowerCase(Locale.ROOT), tr);
        CATEGORY_TR_TO_EN.put(tr.toLowerCase(TR), en);
    }

    private static void addTitle(String en, String tr) {
        EXACT_MEAL_TITLES.put(en.trim().toLowerCase(Locale.ROOT), tr);
    }

    public static String categoryToTurkish(String apiCategory) {
        if (apiCategory == null || apiCategory.trim().isEmpty()) return "Genel";
        String mapped = CATEGORY_EN_TO_TR.get(apiCategory.trim().toLowerCase(Locale.ROOT));
        return mapped != null ? mapped : apiCategory;
    }

    public static String categoryToApi(String displayCategory) {
        if (displayCategory == null || displayCategory.trim().isEmpty()) return "Dessert";
        String mapped = CATEGORY_TR_TO_EN.get(displayCategory.trim().toLowerCase(TR));
        return mapped != null ? mapped : displayCategory;
    }

    public static String areaToTurkish(String apiArea) {
        if (apiArea == null || apiArea.trim().isEmpty()) return "Dünya Mutfağı";
        String mapped = AREA_EN_TO_TR.get(apiArea.trim().toLowerCase(Locale.ROOT));
        return (mapped != null ? mapped : apiArea) + " Mutfağı";
    }

    public static String translateSearchQuery(String userQuery) {
        if (userQuery == null) return "";
        String trimmed = userQuery.trim();
        String mapped = SEARCH_TR_TO_EN.get(trimmed.toLowerCase(TR));
        return mapped != null ? mapped : trimmed;
    }

    /**
     * API'den gelen tarif adını önce birebir Türkçe karşılık tablosundan,
     * yoksa mutfak kelime sözlüğünden okunaklı Türkçeye çevirir.
     */
    public static String mealTitleToTurkish(String rawTitle) {
        if (rawTitle == null || rawTitle.trim().isEmpty()) return "İsimsiz Tarif";
        String trimmed = rawTitle.trim();
        String exact = EXACT_MEAL_TITLES.get(trimmed.toLowerCase(Locale.ROOT));
        if (exact != null) return exact;

        String[] words = trimmed.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            String cleanKey = w.replaceAll("[^a-zA-Z]", "").toLowerCase(Locale.ROOT);
            String translated = WORD_EN_TO_TR.get(cleanKey);
            if (i > 0) sb.append(" ");
            sb.append(translated != null ? translated : w);
        }
        return sb.toString();
    }

    /**
     * API'den gelen satır satır malzeme ve ölçü listesini Türkçeye çevirir.
     */
    public static String translateIngredients(String rawIngredients) {
        if (rawIngredients == null || rawIngredients.trim().isEmpty()) return "";
        String[] lines = rawIngredients.split("\\r?\\n");
        StringBuilder result = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            boolean hadBullet = trimmed.startsWith("•");
            String body = hadBullet ? trimmed.substring(1).trim() : trimmed;
            String[] parts = body.split("\\s*—\\s*", 2);

            String ingTr = translateIngredientName(parts[0].trim());
            String meaTr = parts.length > 1 ? translateMeasureText(parts[1].trim()) : "";

            if (result.length() > 0) result.append("\n");
            if (hadBullet) result.append("• ");
            result.append(ingTr);
            if (!meaTr.isEmpty()) {
                result.append(" — ").append(meaTr);
            }
        }
        return result.toString();
    }

    private static String translateIngredientName(String ing) {
        String lower = ing.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : INGREDIENT_PHRASES.entrySet()) {
            if (lower.equals(entry.getKey())) {
                return entry.getValue();
            }
        }
        String out = ing;
        for (Map.Entry<String, String> entry : INGREDIENT_PHRASES.entrySet()) {
            if (lower.contains(entry.getKey())) {
                out = out.replaceAll("(?i)\\b" + java.util.regex.Pattern.quote(entry.getKey()) + "\\b", entry.getValue());
                lower = out.toLowerCase(Locale.ROOT);
            }
        }
        return out;
    }

    private static String translateMeasureText(String measure) {
        String out = measure;
        for (Map.Entry<String, String> entry : MEASURE_PHRASES.entrySet()) {
            out = out.replaceAll("(?i)\\b" + java.util.regex.Pattern.quote(entry.getKey()) + "\\b", entry.getValue());
        }
        return out;
    }

    /**
     * Uzun yapılış adımlarını ücretsiz MyMemory REST API üzerinden arka planda Türkçeye çevirir.
     * Bağlantı yoksa veya limit aşılırsa mevcut metni güvenle korur.
     */
    public static void translateInstructionsAsync(String englishText, TranslationCallback callback) {
        if (englishText == null || englishText.trim().isEmpty()) {
            callback.onTranslated("");
            return;
        }
        com.tarifdefteri.app.database.AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String[] paragraphs = englishText.split("\\r?\\n");
                StringBuilder translatedAll = new StringBuilder();
                boolean anyTranslated = false;

                for (String para : paragraphs) {
                    String trimmed = para.trim();
                    if (trimmed.isEmpty()) continue;

                    String translatedPara = translateSingleChunk(trimmed);
                    if (translatedPara != null && !translatedPara.trim().isEmpty()) {
                        anyTranslated = true;
                        if (translatedAll.length() > 0) translatedAll.append("\n\n");
                        translatedAll.append(translatedPara.trim());
                    } else {
                        if (translatedAll.length() > 0) translatedAll.append("\n\n");
                        translatedAll.append(trimmed);
                    }
                }

                callback.onTranslated(anyTranslated ? translatedAll.toString() : englishText);
            } catch (Exception e) {
                callback.onTranslated(englishText);
            }
        });
    }

    private static String translateSingleChunk(String text) {
        // MyMemory tek istekte 500 karakter sınırına sahip
        if (text.length() > 450) {
            int splitAt = text.lastIndexOf('.', 440);
            if (splitAt <= 0) splitAt = text.lastIndexOf(' ', 440);
            if (splitAt <= 0) splitAt = 440;
            String first = translateSingleChunk(text.substring(0, splitAt + 1).trim());
            String second = translateSingleChunk(text.substring(splitAt + 1).trim());
            if (first != null && second != null) return first + " " + second;
            return first != null ? first : text;
        }

        HttpURLConnection conn = null;
        try {
            String encoded = URLEncoder.encode(text, "UTF-8");
            URL url = new URL("https://api.mymemory.translated.net/get?q=" + encoded + "&langpair=en|tr");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(4500);
            conn.setReadTimeout(4500);

            if (conn.getResponseCode() != 200) return null;

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            JsonObject root = JsonParser.parseString(response.toString()).getAsJsonObject();
            if (root.has("responseData") && root.get("responseData").isJsonObject()) {
                JsonObject data = root.getAsJsonObject("responseData");
                if (data.has("translatedText") && !data.get("translatedText").isJsonNull()) {
                    String result = data.get("translatedText").getAsString();
                    if (!result.toUpperCase(Locale.ROOT).contains("MYMEMORY WARNING")) {
                        return result;
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
}
