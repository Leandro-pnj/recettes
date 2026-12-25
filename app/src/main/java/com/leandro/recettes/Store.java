package com.leandro.recettes;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Les recettes sont gardees dans un fichier de la tablette. */
final class Store {
    private static final String FILE = "recipes.json";
    private static ArrayList<Recipe> cache;

    static synchronized ArrayList<Recipe> all(Context c) {
        if (cache == null) load(c);
        return new ArrayList<Recipe>(cache);
    }

    static synchronized Recipe get(Context c, String id) {
        for (Recipe r : all(c)) if (r.id.equals(id)) return Recipe.fromString(r.asString());
        return null;
    }

    static synchronized boolean save(Context c, Recipe recipe) {
        ArrayList<Recipe> list = all(c);
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(recipe.id)) {
                list.set(i, recipe);
                replaced = true;
            }
        }
        if (!replaced) list.add(recipe);
        return replaceAll(c, list);
    }

    static synchronized boolean delete(Context c, String id) {
        ArrayList<Recipe> list = all(c);
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).id.equals(id)) list.remove(i);
        return replaceAll(c, list);
    }

    /** Ajoute les recettes importees ; celles deja presentes sont remplacees. Rien n'est supprime. */
    static synchronized boolean merge(Context c, List<Recipe> incoming) {
        ArrayList<Recipe> list = new ArrayList<Recipe>(incoming);
        Set<String> ids = new HashSet<String>();
        for (Recipe r : incoming) ids.add(r.id);
        for (Recipe r : all(c)) if (!ids.contains(r.id)) list.add(r);
        return replaceAll(c, list);
    }

    /** Remplace toutes les recettes par celles du fichier importe. */
    static synchronized boolean restore(Context c, List<Recipe> incoming) {
        return replaceAll(c, new ArrayList<Recipe>(incoming));
    }

    static String toJsonText(List<Recipe> list) throws JSONException {
        JSONArray a = new JSONArray();
        for (Recipe r : list) a.put(r.toJson());
        JSONObject o = new JSONObject();
        o.put("version", 1);
        o.put("recipes", a);
        return o.toString();
    }

    static List<Recipe> fromJsonText(String s) throws JSONException {
        JSONArray a = new JSONObject(s).getJSONArray("recipes");
        List<Recipe> out = new ArrayList<Recipe>();
        for (int i = 0; i < a.length(); i++) out.add(Recipe.fromJson(a.getJSONObject(i)));
        return out;
    }

    private static void sort(List<Recipe> list) {
        Collections.sort(list, new Comparator<Recipe>() {
            public int compare(Recipe a, Recipe b) {
                return a.created > b.created ? -1 : (a.created < b.created ? 1 : 0);
            }
        });
    }

    private static boolean replaceAll(Context c, ArrayList<Recipe> list) {
        sort(list);
        if (!write(c, list)) return false;
        cache = list;
        return true;
    }

    private static boolean write(Context c, List<Recipe> list) {
        try {
            File tmp = new File(c.getFilesDir(), FILE + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                out.write(toJsonText(list).getBytes("UTF-8"));
                out.getFD().sync();
            } finally {
                out.close();
            }
            return tmp.renameTo(new File(c.getFilesDir(), FILE));
        } catch (Exception e) {
            return false;
        }
    }

    private static void load(Context c) {
        File f = new File(c.getFilesDir(), FILE);
        cache = new ArrayList<Recipe>();
        if (!f.exists()) {
            cache.addAll(samples());
            sort(cache);
            write(c, cache);
            return;
        }
        try {
            cache.addAll(fromJsonText(Io.text(f)));
            sort(cache);
        } catch (Exception e) {
            // On met le fichier abime de cote au lieu de l'ecraser.
            f.renameTo(new File(c.getFilesDir(), "recettes-abimees-" + System.currentTimeMillis() + ".json"));
        }
    }

    private static Recipe sample(String id, long order, String title, String[] ingredients, String[] steps) {
        Recipe r = new Recipe();
        r.id = id;
        r.title = title;
        r.created = order;
        Collections.addAll(r.ingredients, ingredients);
        Collections.addAll(r.steps, steps);
        return r;
    }

    private static List<Recipe> samples() {
        List<Recipe> list = new ArrayList<Recipe>();
        list.add(sample("exemple-crepes", 3, "Crêpes",
                new String[]{"250 g de farine", "4 œufs", "50 cl de lait", "1 pincée de sel", "1 c. à soupe d'huile"},
                new String[]{"Mettre la farine et le sel dans un saladier", "Ajouter les œufs au centre",
                        "Verser le lait petit à petit en fouettant", "Ajouter l'huile", "Laisser reposer 30 minutes",
                        "Cuire chaque crêpe 1 minute par face dans une poêle chaude"}));
        list.add(sample("exemple-yaourt", 2, "Gâteau au yaourt",
                new String[]{"1 pot de yaourt", "3 pots de farine", "2 pots de sucre", "1 pot d'huile (petit)",
                        "3 œufs", "1 sachet de levure"},
                new String[]{"Préchauffer le four à 180 °C", "Mélanger le yaourt, le sucre et les œufs",
                        "Ajouter la farine et la levure", "Ajouter l'huile", "Verser dans un moule beurré",
                        "Enfourner 35 minutes"}));
        list.add(sample("exemple-pates", 1, "Pâtes à l'ail",
                new String[]{"200 g de spaghetti", "3 gousses d'ail", "4 c. à soupe d'huile d'olive", "Persil",
                        "Sel, poivre"},
                new String[]{"Faire cuire les pâtes dans l'eau salée", "Émincer l'ail",
                        "Faire dorer l'ail à feu doux dans l'huile", "Égoutter les pâtes",
                        "Mélanger les pâtes avec l'ail et le persil"}));
        return list;
    }
}
