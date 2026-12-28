package com.leandro.recettes;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Illustration d'une etape de recette. Les traces viennent des icones Lucide
 * (licence ISC, voir LICENSE-lucide.txt). Le dessin se fait sans bibliotheque
 * externe pour marcher des Android 4.4.
 */
final class StepIconView extends View {
    private static final int BG = 0xFFF6EBD7;
    private static final int INK = 0xFF3C2F23;

    private static final int PLUS = 0;
    private static final int DROPLET = 1;
    private static final int DROPLETS = 2;
    private static final int MILK = 3;
    private static final int EGG = 4;
    private static final int FLAME = 5;
    private static final int UTENSILS = 6;
    private static final int POT = 7;
    private static final int SALAD = 8;
    private static final int CARROT = 9;
    private static final int SCISSORS = 10;
    private static final int CLOCK = 11;
    private static final int HOURGLASS = 12;
    private static final int SNOWFLAKE = 13;
    private static final int FRIDGE = 14;
    private static final int SCALE = 15;
    private static final int SPARKLES = 16;
    private static final int HAND = 17;
    private static final int APPLE = 18;
    private static final int WHEAT = 19;
    private static final int CAKE = 20;
    private static final int COOKIE = 21;
    private static final int BEEF = 22;
    private static final int FISH = 23;
    private static final int COFFEE = 24;
    private static final int GLASS = 25;
    private static final int CROSSED = 26;
    private static final int SOUP = 27;
    private static final int CHEF_HAT = 28;
    private static final int DRUMSTICK = 29;
    private static final int MICROWAVE = 30;
    private static final int ICE_CREAM = 31;

    private static final String[][] ICONS = {
            {"M5 12h14", "M12 5v14"},
            {"M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5S5 13 5 15a7 7 0 0 0 7 7"},
            {"M7 16.3c2.2 0 4-1.83 4-4.05 0-1.16-.57-2.26-1.71-3.19S7.29 6.75 7 5.3c-.29 1.45-1.14 2.84-2.29 3.76S3 11.1 3 12.25c0 2.22 1.8 4.05 4 4.05",
                    "M12.56 6.6A11 11 0 0 0 14 3.02c.5 2.5 2 4.9 4 6.5s3 3.5 3 5.5a6.98 6.98 0 0 1-11.91 4.97"},
            {"M8 2h8",
                    "M9 2v2.789a4 4 0 0 1-.672 2.219l-.656.984A4 4 0 0 0 7 10.212V20a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2v-9.789a4 4 0 0 0-.672-2.219l-.656-.984A4 4 0 0 1 15 4.788V2",
                    "M7 15a6.47 6.47 0 0 1 5 0 6.47 6.47 0 0 0 5 0"},
            {"M12 2C8 2 4 8 4 14a8 8 0 0 0 16 0c0-6-4-12-8-12"},
            {"M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4"},
            {"M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2", "M7 2v20", "M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2zm0 0v7"},
            {"M2 12h20", "M20 12v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-8", "m4 8 16-4",
                    "m8.86 6.78-.45-1.81a2 2 0 0 1 1.45-2.43l1.94-.48a2 2 0 0 1 2.43 1.46l.45 1.8"},
            {"M19.496 12a2.5 2.5 0 0 0 .399-2.214A2 2 0 0 0 20.32 6.5 2 2 0 0 0 19 3a2 2 0 0 0-1.5.68 2 2 0 0 0-3.287.424 2.5 2.5 0 0 0-3.189 2.06A3 3 0 0 0 12 12l4-4",
                    "M4 12a1 1 0 0 0-.99 1.133A9 9 0 0 0 12 21a9 9 0 0 0 8.99-7.867A1 1 0 0 0 20 12z",
                    "M7 21h10", "M9.85 6.907A3.5 3.5 0 0 0 5.05 12"},
            {"M15 16a1 1 0 0 0-7-7q-4 4-5.987 12.385a.5.5 0 0 0 .602.602Q11 20 15 16l-3-3",
                    "M15 9q4 4 7 0-3-4-7 0 4-4 0-7-4 3 0 7", "m8 15-2.58-2.58"},
            {circle(6, 6, 3), "M8.12 8.12 12 12", "M20 4 8.12 15.88", circle(6, 18, 3), "M14.8 14.8 20 20"},
            {circle(12, 12, 10), "M12 6v6l4 2"},
            {"M5 22h14", "M5 2h14",
                    "M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22",
                    "M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2"},
            {"m10 20-1.25-2.5L6 18", "M10 4 8.75 6.5 6 6", "m14 20 1.25-2.5L18 18", "m14 4 1.25 2.5L18 6",
                    "m17 21-3-6h-4", "m17 3-3 6 1.5 3", "M2 12h6.5L10 9", "m20 10-1.5 2 1.5 2",
                    "M22 12h-6.5L14 15", "m4 10 1.5 2L4 14", "m7 21 3-6-1.5-3", "m7 3 3 6h4"},
            {"M5 6a4 4 0 0 1 4-4h6a4 4 0 0 1 4 4v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z", "M5 10h14", "M15 7v6"},
            {"M12 3v18", "m19 8 3 8a5 5 0 0 1-6 0zV7", "M3 7h1a17 17 0 0 0 8-2 17 17 0 0 0 8 2h1",
                    "m5 8 3 8a5 5 0 0 1-6 0zV7", "M7 21h10"},
            {"M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z",
                    "M20 2v4", "M22 4h-4", circle(4, 20, 2)},
            {"M18 11V6a2 2 0 0 0-2-2 2 2 0 0 0-2 2", "M14 10V4a2 2 0 0 0-2-2 2 2 0 0 0-2 2v2",
                    "M10 10.5V6a2 2 0 0 0-2-2 2 2 0 0 0-2 2v8",
                    "M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15"},
            {"M12 6.528V3a1 1 0 0 1 1-1",
                    "M18.237 21A15 15 0 0 0 22 11a6 6 0 0 0-10-4.472A6 6 0 0 0 2 11a15.1 15.1 0 0 0 3.763 10 3 3 0 0 0 3.648.648 5.5 5.5 0 0 1 5.178 0A3 3 0 0 0 18.237 21"},
            {"M2 22 16 8",
                    "M3.47 12.53 5 11l1.53 1.53a3.5 3.5 0 0 1 0 4.94L5 19l-1.53-1.53a3.5 3.5 0 0 1 0-4.94",
                    "M7.47 8.53 9 7l1.53 1.53a3.5 3.5 0 0 1 0 4.94L9 15l-1.53-1.53a3.5 3.5 0 0 1 0-4.94",
                    "M11.47 4.53 13 3l1.53 1.53a3.5 3.5 0 0 1 0 4.94L13 11l-1.53-1.53a3.5 3.5 0 0 1 0-4.94",
                    "M20 2h2v2a4 4 0 0 1-4 4h-2V6a4 4 0 0 1 4-4",
                    "M11.47 17.47 13 19l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L5 19l1.53-1.53a3.5 3.5 0 0 1 4.94 0",
                    "M15.47 13.47 17 15l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L9 15l1.53-1.53a3.5 3.5 0 0 1 4.94 0",
                    "M19.47 9.47 21 11l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L13 11l1.53-1.53a3.5 3.5 0 0 1 4.94 0"},
            {"M16 13H3", "M16 17H3",
                    "m7.2 7.9-3.388 2.5A2 2 0 0 0 3 12.01V20a1 1 0 0 0 1 1h16a1 1 0 0 0 1-1v-8.654c0-2-2.44-6.026-6.44-8.026a1 1 0 0 0-1.082.057L10.4 5.6",
                    circle(9, 7, 2)},
            {"M11 17h.01",
                    "M11.496 2c.324-.016.558.292.529.615a4 4 0 0 0 4.235 4.368.713.713 0 0 1 .758.757 4 4 0 0 0 4.366 4.237c.323-.03.63.204.614.527a10 10 0 0 1-2.915 6.566A1 1 0 1 1 4.93 4.918 10 10 0 0 1 11.496 2",
                    "M12 12h.01", "M16 16h.01", "M16 3h.01", "M21 4h.01", "M21 8h.01", "M7 14h.01", "M9 8h.01"},
            {"M16.4 13.7A6.5 6.5 0 1 0 6.28 6.6c-1.1 3.13-.78 3.9-3.18 6.08A3 3 0 0 0 5 18c4 0 8.4-1.8 11.4-4.3",
                    "m18.5 6 1.754 3.5a6.48 6.48 0 0 1-1.854 8.2C15.4 20.2 11 22 7 22a3 3 0 0 1-2.68-1.66L2.4 16.5",
                    circle(12.5f, 8.5f, 2.5f)},
            {"M6.5 12c.94-3.46 4.94-6 8.5-6s6.06 2.54 7 6c-.94 3.47-3.44 6-7 6s-7.56-2.53-8.5-6", "M18 12v.5",
                    "M16 17.93a9.77 9.77 0 0 1 0-11.86",
                    "M7 10.67C7 8 5.58 5.97 2.73 5.5c-1 1.5-1 5 .23 6.5-1.24 1.5-1.24 5-.23 6.5C5.58 18.03 7 16 7 13.33",
                    "M10.46 7.26C10.2 5.88 9.17 4.24 8 3h5.8a2 2 0 0 1 1.98 1.67l.23 1.4",
                    "m16.01 17.93-.23 1.4A2 2 0 0 1 13.8 21H9.5a5.96 5.96 0 0 0 1.49-3.98"},
            {"M10 2v2", "M14 2v2",
                    "M16 8a1 1 0 0 1 1 1v8a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1h14a4 4 0 1 1 0 8h-1", "M6 2v2"},
            {"M5.116 4.104A1 1 0 0 1 6.11 3h11.78a1 1 0 0 1 .994 1.105L17.19 20.21A2 2 0 0 1 15.2 22H8.8a2 2 0 0 1-2-1.79z",
                    "M6 12a5 5 0 0 1 6 0 5 5 0 0 0 6 0"},
            {"m16 2-2.3 2.3a3 3 0 0 0 0 4.2l1.8 1.8a3 3 0 0 0 4.2 0L22 8",
                    "M15 15 3.3 3.3a4.2 4.2 0 0 0 0 6l7.3 7.3c.7.7 2 .7 2.8 0zm0 0 7 7", "m2.1 21.8 6.4-6.3", "m19 5-7 7"},
            {"M11.248 3c.273.1.808.53.747 1.36-.05.83-.938 1.2-.989 2.02-.06.78.333 1.24.727 1.62",
                    "M16.252 3c.268.1.794.53.745 1.36-.06.83-.923 1.2-.993 2.02-.05.78.338 1.24.725 1.62",
                    "M19.5 12 22 6",
                    "M4 12a1 1 0 0 0-.99 1.133A9 9 0 0 0 12 21a9 9 0 0 0 8.99-7.867A1 1 0 0 0 20 12z",
                    "M6.252 3c.268.1.794.53.745 1.36-.06.83-.923 1.2-.993 2.02-.05.78.338 1.24.735 1.62", "M7 21h10"},
            {"M10 11v5", "M14 11v5",
                    "M6 12.65c0-.457-.316-.844-.727-1.041A4 4 0 0 1 7.52 4.034a1.53 1.53 0 0 0 1.367-.547 4 4 0 0 1 6.225 0 1.53 1.53 0 0 0 1.367.547 4 4 0 0 1 2.248 7.575c-.411.197-.727.584-.727 1.04V19a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2z",
                    "M6 16h12"},
            {"M15.4 15.63a7.875 6 135 1 1 6.23-6.23 4.5 3.43 135 0 0-6.23 6.23",
                    "m8.29 12.71-2.6 2.6a2.5 2.5 0 1 0-1.65 4.65A2.5 2.5 0 1 0 8.7 18.3l2.59-2.59"},
            {rect(2, 4, 20, 15, 2), rect(6, 8, 8, 7, 1), "M18 8v7", "M6 19v2", "M18 19v2"},
            {"m7 11 4.08 10.35a1 1 0 0 0 1.84 0L17 11", "M17 7A5 5 0 0 0 7 7", "M17 7a2 2 0 0 1 0 4H7a2 2 0 0 1 0-4"}
    };

    private static final Path[] CACHE = new Path[ICONS.length];

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path path;

    StepIconView(Context c) {
        super(c);
        bgPaint.setColor(BG);
        paint.setColor(INK);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    void setStep(String step) {
        int index = forStep(step);
        if (CACHE[index] == null) CACHE[index] = parseAll(ICONS[index]);
        path = CACHE[index];
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = Math.min(getWidth(), getHeight());
        if (size <= 0) return;
        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, size / 2f, bgPaint);
        if (path == null) return;
        float scale = size * 0.58f / 24f;
        canvas.save();
        canvas.translate((getWidth() - 24f * scale) / 2f, (getHeight() - 24f * scale) / 2f);
        canvas.scale(scale, scale);
        canvas.drawPath(path, paint);
        canvas.restore();
    }

    static int forStep(String step) {
        String s = plain(step);
        if (has(s, "refrigera", "frigo", "au frais", "au froid", "conge", "glaciateur")) return FRIDGE;
        if (has(s, "laisser reposer", "reposer", "reposez", "repos", "attendre", "patienter", "reserver", "laissez")) {
            return HOURGLASS;
        }
        if (has(s, "melanger", "melangez", "remuer", "fouetter", "battre", "battre", "mixer", "emulsionner")) return SALAD;
        if (has(s, "couper", "coupez", "emincer", "hacher", "hachez", "trancher", "ciseler", "decouper", "tailler", "eplucher", "peler")) {
            return SCISSORS;
        }
        if (has(s, "micro onde", "microondes")) return MICROWAVE;
        if (has(s, "casserole", "marmite", "mijoter", "faire revenir", "faire dorer", "saisir")) return POT;
        if (has(s, "four", "enfourner", "cuire", "cuisez", "cuisson", "cuit", "chauffer", "rechauffer", "feu", "poele",
                "griller", "dorer", "bouillir", "frire", "rotir", "braiser", "carameliser", "fondre")) return FLAME;
        if (has(s, "servir", "servez", "dresser", "dressez", "presenter", "deguster", "dressage")) return UTENSILS;
        if (has(s, "peser", "pesez", "mesurer", "quantite", "balance")) return SCALE;
        if (has(s, "petrir", "malaxer", "travailler", "etaler", "etalez", "rouler", "abaisser", "faconner")) return HAND;
        if (has(s, "decorer", "garnir", "garnissez", "saupoudrer", "epice", "epices", "assaisonner", "poivrer", "saler",
                "vanille", "cannelle", "muscade", "herbes")) return SPARKLES;
        if (has(s, "oeuf", "oeufs")) return EGG;
        if (has(s, "lait", "creme", "yaourt", "yogourt", "fromage blanc", "ricotta", "mascarpone")) return MILK;
        if (has(s, "huile", "beurre", "margarine", "graisse", "saindoux")) return DROPLET;
        if (has(s, "pomme de terre")) return CARROT;
        if (has(s, "farine", "semoule", "riz", "levure", "maizena", "cacao", "sucre", "chapelure", "flocon",
                "avoine", "quinoa", "boulgour", "lentille", "haricot")) return WHEAT;
        if (has(s, "crepe", "gateau", "tarte", "muffin", "brioche", "clafouti", "flan", "mousse", "tiramisu",
                "pudding", "pain perdu")) return CAKE;
        if (has(s, "biscuit", "cookie", "sable")) return COOKIE;
        if (has(s, "glace", "sorbet", "glacier")) return ICE_CREAM;
        if (has(s, "pomme", "fruit", "banane", "fraise", "framboise", "myrtille", "citron", "orange", "poire",
                "peche", "abricot", "raisin", "mangue", "ananas", "cerise", "prune", "kiwi")) return APPLE;
        if (has(s, "carotte", "legume", "oignon", "ail", "tomate", "courgette", "aubergine", "salade",
                "champignon", "poireau", "epinard", "brocoli", "chou", "concombre", "poivron", "betterave",
                "navet", "celeri")) return CARROT;
        if (has(s, "poulet", "volaille", "dinde", "cuisse", "aile", "magret", "canard")) return DRUMSTICK;
        if (has(s, "viande", "boeuf", "steak", "porc", "agneau", "veau", "lardon", "jambon", "saucisse",
                "boulette", "hache")) return BEEF;
        if (has(s, "poisson", "saumon", "thon", "cabillaud", "colin", "crevette", "moule", "saint jacques")) return FISH;
        if (has(s, "soupe", "veloute", "potage", "gaspacho")) return SOUP;
        if (has(s, "cafe", "the", "infusion", "tisane")) return COFFEE;
        if (has(s, "eau", "bouillon", "vin", "jus", "sirop", "liquide")) return GLASS;
        if (has(s, "verser", "versez", "ajouter", "ajoutez", "mettre", "mettez", "incorporer", "incorporez",
                "deposer", "deposez")) {
            return has(s, "verser", "versez") ? DROPLETS : PLUS;
        }
        return CHEF_HAT;
    }

    private static boolean has(String text, String... words) {
        for (int i = 0; i < words.length; i++) {
            if (text.indexOf(words[i]) >= 0) return true;
        }
        return false;
    }

    private static String plain(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (Character.getType(ch) != Character.NON_SPACING_MARK) out.append(ch);
        }
        return out.toString().toLowerCase(Locale.FRENCH).replace('\'', ' ');
    }

    private static String circle(float cx, float cy, float r) {
        float k = r * 0.55228475f;
        return "M" + (cx - r) + " " + cy
                + " C" + (cx - r) + " " + (cy - k) + " " + (cx - k) + " " + (cy - r) + " " + cx + " " + (cy - r)
                + " C" + (cx + k) + " " + (cy - r) + " " + (cx + r) + " " + (cy - k) + " " + (cx + r) + " " + cy
                + " C" + (cx + r) + " " + (cy + k) + " " + (cx + k) + " " + (cy + r) + " " + cx + " " + (cy + r)
                + " C" + (cx - k) + " " + (cy + r) + " " + (cx - r) + " " + (cy + k) + " " + (cx - r) + " " + cy + " Z";
    }

    private static String rect(float x, float y, float w, float h, float r) {
        float k = r * 0.55228475f;
        return "M" + (x + r) + " " + y
                + " H" + (x + w - r)
                + " C" + (x + w - r + k) + " " + y + " " + (x + w) + " " + (y + r - k) + " " + (x + w) + " " + (y + r)
                + " V" + (y + h - r)
                + " C" + (x + w) + " " + (y + h - r + k) + " " + (x + w - r + k) + " " + (y + h) + " " + (x + w - r) + " " + (y + h)
                + " H" + (x + r)
                + " C" + (x + r - k) + " " + (y + h) + " " + x + " " + (y + h - r + k) + " " + x + " " + (y + h - r)
                + " V" + (y + r)
                + " C" + x + " " + (y + r - k) + " " + (x + r - k) + " " + y + " " + (x + r) + " " + y + " Z";
    }

    private static Path parseAll(String[] parts) {
        Path p = new Path();
        for (int i = 0; i < parts.length; i++) parsePath(parts[i], p);
        return p;
    }

    private static final class Reader {
        final String s;
        int i;

        Reader(String s) {
            this.s = s;
        }

        void skip() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == ',' || c == '\n' || c == '\r' || c == '\t') i++;
                else break;
            }
        }

        boolean has() {
            skip();
            return i < s.length();
        }

        char peek() {
            skip();
            return i < s.length() ? s.charAt(i) : 0;
        }

        float number() {
            skip();
            int start = i;
            if (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
            boolean dot = false;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') i++;
                else if (c == '.' && !dot) {
                    dot = true;
                    i++;
                } else break;
            }
            if (i == start) {
                i++;
                return 0;
            }
            try {
                return Float.parseFloat(s.substring(start, i));
            } catch (Exception e) {
                return 0;
            }
        }
    }

    private static void parsePath(String d, Path path) {
        Reader r = new Reader(d);
        char cmd = 0;
        float cx = 0, cy = 0, sx = 0, sy = 0;
        float lastCtrlX = 0, lastCtrlY = 0;
        char lastCmd = 0;
        while (r.has()) {
            if (Character.isLetter(r.peek())) {
                cmd = r.peek();
                r.i++;
            } else if (cmd == 0) {
                r.i++;
                continue;
            }
            boolean rel = Character.isLowerCase(cmd);
            char u = Character.toUpperCase(cmd);
            if (u == 'Z') {
                path.close();
                cx = sx;
                cy = sy;
                lastCmd = 'Z';
                cmd = 0;
                continue;
            }
            if (u == 'M') {
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                path.moveTo(x, y);
                cx = sx = x;
                cy = sy = y;
                lastCmd = 'M';
                cmd = rel ? 'l' : 'L';
            } else if (u == 'L') {
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                path.lineTo(x, y);
                cx = x;
                cy = y;
                lastCmd = 'L';
            } else if (u == 'H') {
                float x = r.number();
                if (rel) x += cx;
                path.lineTo(x, cy);
                cx = x;
                lastCmd = 'H';
            } else if (u == 'V') {
                float y = r.number();
                if (rel) y += cy;
                path.lineTo(cx, y);
                cy = y;
                lastCmd = 'V';
            } else if (u == 'C') {
                float x1 = r.number(), y1 = r.number(), x2 = r.number(), y2 = r.number(), x = r.number(), y = r.number();
                if (rel) {
                    x1 += cx;
                    y1 += cy;
                    x2 += cx;
                    y2 += cy;
                    x += cx;
                    y += cy;
                }
                path.cubicTo(x1, y1, x2, y2, x, y);
                lastCtrlX = x2;
                lastCtrlY = y2;
                cx = x;
                cy = y;
                lastCmd = 'C';
            } else if (u == 'S') {
                float x2 = r.number(), y2 = r.number(), x = r.number(), y = r.number();
                if (rel) {
                    x2 += cx;
                    y2 += cy;
                    x += cx;
                    y += cy;
                }
                float x1, y1;
                if (lastCmd == 'C' || lastCmd == 'S') {
                    x1 = 2 * cx - lastCtrlX;
                    y1 = 2 * cy - lastCtrlY;
                } else {
                    x1 = cx;
                    y1 = cy;
                }
                path.cubicTo(x1, y1, x2, y2, x, y);
                lastCtrlX = x2;
                lastCtrlY = y2;
                cx = x;
                cy = y;
                lastCmd = 'S';
            } else if (u == 'Q') {
                float x1 = r.number(), y1 = r.number(), x = r.number(), y = r.number();
                if (rel) {
                    x1 += cx;
                    y1 += cy;
                    x += cx;
                    y += cy;
                }
                path.quadTo(x1, y1, x, y);
                lastCtrlX = x1;
                lastCtrlY = y1;
                cx = x;
                cy = y;
                lastCmd = 'Q';
            } else if (u == 'T') {
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                float x1, y1;
                if (lastCmd == 'Q' || lastCmd == 'T') {
                    x1 = 2 * cx - lastCtrlX;
                    y1 = 2 * cy - lastCtrlY;
                } else {
                    x1 = cx;
                    y1 = cy;
                }
                path.quadTo(x1, y1, x, y);
                lastCtrlX = x1;
                lastCtrlY = y1;
                cx = x;
                cy = y;
                lastCmd = 'T';
            } else if (u == 'A') {
                float rx = r.number(), ry = r.number(), rot = r.number();
                float large = r.number(), sweep = r.number();
                float x = r.number(), y = r.number();
                if (rel) {
                    x += cx;
                    y += cy;
                }
                arcTo(path, cx, cy, rx, ry, rot, large != 0, sweep != 0, x, y);
                cx = x;
                cy = y;
                lastCmd = 'A';
            } else {
                r.i++;
            }
        }
    }

    private static void arcTo(Path path, float x0, float y0, float rx, float ry, float rotation,
                              boolean largeArc, boolean sweep, float x1, float y1) {
        if (rx == 0 || ry == 0 || (x0 == x1 && y0 == y1)) {
            path.lineTo(x1, y1);
            return;
        }
        double rxAbs = Math.abs(rx), ryAbs = Math.abs(ry);
        double phi = Math.toRadians(rotation % 360.0);
        double sinPhi = Math.sin(phi), cosPhi = Math.cos(phi);
        double dx = (x0 - x1) / 2.0, dy = (y0 - y1) / 2.0;
        double xp = cosPhi * dx + sinPhi * dy;
        double yp = -sinPhi * dx + cosPhi * dy;
        double rx2 = rxAbs * rxAbs, ry2 = ryAbs * ryAbs;
        double lambda = xp * xp / rx2 + yp * yp / ry2;
        if (lambda > 1) {
            double scale = Math.sqrt(lambda);
            rxAbs *= scale;
            ryAbs *= scale;
            rx2 = rxAbs * rxAbs;
            ry2 = ryAbs * ryAbs;
        }
        double num = rx2 * ry2 - rx2 * yp * yp - ry2 * xp * xp;
        double den = rx2 * yp * yp + ry2 * xp * xp;
        double factor = den == 0 ? 0 : Math.sqrt(Math.max(0, num / den));
        if (largeArc == sweep) factor = -factor;
        double cxp = factor * (rxAbs * yp / ryAbs);
        double cyp = -factor * (ryAbs * xp / rxAbs);
        double cx = cosPhi * cxp - sinPhi * cyp + (x0 + x1) / 2.0;
        double cy = sinPhi * cxp + cosPhi * cyp + (y0 + y1) / 2.0;
        double ux = (xp - cxp) / rxAbs, uy = (yp - cyp) / ryAbs;
        double vx = (-xp - cxp) / rxAbs, vy = (-yp - cyp) / ryAbs;
        double start = Math.atan2(uy, ux);
        double delta = Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy);
        if (!sweep && delta > 0) delta -= 2 * Math.PI;
        else if (sweep && delta < 0) delta += 2 * Math.PI;
        int segments = (int) Math.ceil(Math.abs(delta) / (Math.PI / 2));
        if (segments < 1) segments = 1;
        double step = delta / segments;
        double alpha = Math.sin(step) * (Math.sqrt(4 + 3 * Math.tan(step / 2) * Math.tan(step / 2)) - 1) / 3;
        double t = start;
        for (int s = 0; s < segments; s++) {
            double t2 = t + step;
            double c1 = Math.cos(t), s1 = Math.sin(t);
            double c2 = Math.cos(t2), s2 = Math.sin(t2);
            double px1 = c1 - alpha * s1, py1 = s1 + alpha * c1;
            double px2 = c2 + alpha * s2, py2 = s2 - alpha * c2;
            path.cubicTo(
                    (float) (cx + cosPhi * rxAbs * px1 - sinPhi * ryAbs * py1),
                    (float) (cy + sinPhi * rxAbs * px1 + cosPhi * ryAbs * py1),
                    (float) (cx + cosPhi * rxAbs * px2 - sinPhi * ryAbs * py2),
                    (float) (cy + sinPhi * rxAbs * px2 + cosPhi * ryAbs * py2),
                    (float) (cx + cosPhi * rxAbs * c2 - sinPhi * ryAbs * s2),
                    (float) (cy + sinPhi * rxAbs * c2 + cosPhi * ryAbs * s2));
            t = t2;
        }
    }
}
