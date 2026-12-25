package com.leandro.recettes;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.UUID;

public class Recipe {
    public String id = UUID.randomUUID().toString();
    public String title = "";
    public String creator = "";
    public String photo = "";
    public String link = "";
    public String note = "";
    public boolean openDirect = false;
    public boolean favorite = false;
    public int servings = 0;
    public int prepMinutes = 0;
    public int cookMinutes = 0;
    public String category = "";
    public long created = System.currentTimeMillis();
    public long updated = 0;
    public final ArrayList<String> ingredients = new ArrayList<String>();
    public final ArrayList<String> steps = new ArrayList<String>();

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("title", title);
        o.put("creator", creator);
        o.put("photo", photo);
        o.put("link", link);
        o.put("note", note);
        o.put("openDirect", openDirect);
        o.put("favorite", favorite);
        o.put("servings", servings);
        o.put("prepMinutes", prepMinutes);
        o.put("cookMinutes", cookMinutes);
        o.put("category", category);
        o.put("created", created);
        o.put("updated", updated);
        o.put("ingredients", new JSONArray(ingredients));
        o.put("steps", new JSONArray(steps));
        return o;
    }

    public static Recipe fromJson(JSONObject o) {
        Recipe r = new Recipe();
        r.id = o.optString("id", r.id);
        r.title = o.optString("title", "");
        r.creator = o.optString("creator", "");
        r.photo = o.optString("photo", "");
        r.link = o.optString("link", "");
        r.note = o.optString("note", "");
        r.openDirect = o.optBoolean("openDirect", false);
        r.favorite = o.optBoolean("favorite", false);
        r.servings = o.optInt("servings", 0);
        r.prepMinutes = o.optInt("prepMinutes", 0);
        r.cookMinutes = o.optInt("cookMinutes", 0);
        r.category = o.optString("category", "");
        r.created = o.optLong("created", r.created);
        r.updated = o.optLong("updated", 0);
        read(o.optJSONArray("ingredients"), r.ingredients);
        read(o.optJSONArray("steps"), r.steps);
        return r;
    }

    private static void read(JSONArray a, ArrayList<String> out) {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) out.add(a.optString(i, ""));
    }

    public String asString() {
        try {
            return toJson().toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    public static Recipe fromString(String s) {
        try {
            return fromJson(new JSONObject(s));
        } catch (Exception e) {
            return new Recipe();
        }
    }
}
