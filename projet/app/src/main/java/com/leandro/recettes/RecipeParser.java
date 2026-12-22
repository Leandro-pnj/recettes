package com.leandro.recettes;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Transforme un texte en desordre en recette. Tout se fait dans l'appli. */
public final class RecipeParser {

    public static final class Result {
        public String title = "";
        public final List<String> ingredients = new ArrayList<String>();
        public final List<String> steps = new ArrayList<String>();
        public boolean found;
    }

    private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final int NONE = 0, ING = 1, STEP = 2;
    private static final char SEP = '\u0001';

    private static final Pattern URL = Pattern.compile("https?://\\S+", F);
    private static final Pattern TAGS = Pattern.compile("[#@][\\p{L}\\p{M}0-9_.\\-]+");
    private static final Pattern INLINE_HEAD = Pattern.compile(
            "(?<![\\p{L}])(?<!de )(ingr[\u00e9e]dients?|pr[\u00e9e]paration|[\u00e9e]tapes|instructions|r[\u00e9e]alisation|marche [\u00e0a] suivre)"
            + "(\\s+pour\\s+[^:\\n]{1,30}|\\s*\\([^)\\n]{1,30}\\))?\\s*:(?!\\s*\\d+\\s*(min|mn|h\\b))", F);
    private static final Pattern HEAD_THEN_QTY = Pattern.compile("^\\s*(ingr[\u00e9e]dients)\\s+(?=\\d)", F | Pattern.MULTILINE);
    private static final Pattern INLINE_ETAPE = Pattern.compile("\\s+(?=[\u00e9e]tape\\s*\\d)", F);
    private static final Pattern INLINE_NUM = Pattern.compile("[ \\t]+(?=\\d{1,2}\\s?[.)\\-\u2013]\\s+\\p{Lu})");
    private static final Pattern INLINE_DASH = Pattern.compile("(?<=[^\\d\\n])[ \\t]+[\\-\u2013\u2014][ \\t]+(?=[\\d\\p{Lu}\u00bd\u00bc\u00be])");
    private static final Pattern PREFIX = Pattern.compile(
            "^(?:([\u00e9e]tape)(?![\\p{L}])\\s*\\d{0,2}\\s*[:.)\\-\u2013]*\\s*|\\d{1,2}\\s*[.)]\\s*(?=\\p{L})|\\d{1,2}\\s*[\\-\u2013:]\\s+(?=\\p{L}))", F);
    private static final Pattern LEAD = Pattern.compile("^[\\s\\-\u2013\u2014*>\u00b7=+~_|:.,;!?\u00bb\u00ab\"]+");

    private static final Pattern N_ING_HEAD = Pattern.compile(
            "^(les |la liste des |liste des )?ingredients?( ?\\([^)]*\\)| pour [^:]{1,30})? ?:?$|^(il (vous|te) faut|ce qu'il (vous|te) faut|vous aurez besoin de|tu auras besoin de) ?:?$");
    private static final Pattern N_STEP_HEAD = Pattern.compile(
            "^(la |les )?(preparation|etapes|instructions|realisation|methode|marche a suivre|deroulement)( de la recette)? ?:?$");
    private static final Pattern N_NEUTRAL = Pattern.compile("^(la |ma )?recette ?:?$");
    private static final Pattern N_NOISE = Pattern.compile(
            "recette (complete )?(est )?(en|dans (la|les)) (bio|commentaires?|description)|^(abonne|likez?\\b|partage[zr]? (cette|la video|la recette|avec)|enregistre|suis[- ]moi|suivez|follow|bon(ne)? (appetit|degustation)|regalez|regale[- ]toi|a vos fourchettes|dites[- ]moi|dis[- ]moi|commente[zr]?\\b|lien en bio|pense[zr]? a (vous abonner|t'abonner|liker)|enjoy\\b|miam\\b)");
    private static final Pattern N_PREPTIME = Pattern.compile(
            "^(temps de )?(preparation|repos|temps total) ?:? ?\\d+ ?(min|mn|minutes?|h|heures?)\\b.{0,8}$");
    private static final Pattern N_SERVINGS = Pattern.compile("^(pour )?\\d+ (a \\d+ )?(personnes?|parts?|pers\\b).{0,6}$|^pour \\d+ .{0,25}$");
    private static final Pattern N_QTY = Pattern.compile(
            "^(environ )?(\\d|\u00bd|\u00bc|\u00be|\u2153|\u2154|(un|une|deux|trois|quatre|cinq|six|quelques|du|des) |de la |de l'|x ?\\d)");
    private static final Pattern N_UNIT = Pattern.compile(
            "(\\d|\u00bd|\u00bc|\u00be) ?(g|gr|grammes?|kg|mg|ml|cl|dl|l|litres?|cas|cac|cs|cc|c\\. ?a ?(soupe|cafe|s|c)|cuilleres?|cuill|sachets?|pincees?|tranches?|gousses?|feuilles?|boites?|briques?|pots?|verres?|tasses?|oeufs?)(?![a-z])");
    private static final Pattern N_STEP_START = Pattern.compile(
            "^(dans (un|une|le|la|une|votre|ta|ton)\\b|sur (un|une|le|la)\\b|pendant ce temps|une fois|apres\\b|quand\\b|lorsque\\b|au bout|en attendant|a feu\\b|au four\\b|pour finir|cuisson\\b|(tu|on|vous) [a-z']+)");

    private static final Set<String> VERBS = new HashSet<String>();

    static {
        String er = "ajouter melanger verser couper prechauffer enfourner laisser fouetter incorporer chauffer saler poivrer "
                + "eplucher emincer hacher raper etaler garnir disposer deposer porter egoutter reserver former napper saupoudrer "
                + "parsemer dorer mijoter tamiser separer monter beurrer huiler remuer assaisonner demouler reposer badigeonner rouler "
                + "plier replier presser mixer peler laver rincer tailler ciseler ecraser casser deguster decorer repartir placer "
                + "poser rajouter terminer commencer preparer delayer travailler chemiser fariner griller snacker poeler sauter "
                + "deglacer mariner napper enrober paner fermer souder piquer creuser farcir retourner arroser emietter concasser "
                + "rechauffer sortir refrigerer congeler filmer diviser decouper trancher equeuter denoyauter zester lisser battre "
                + "dresser prelever renverser mouler cuisiner emulsionner infuser pocher griller caramelise caramelisler melanger";
        for (String v : er.split(" ")) {
            if (v.endsWith("er")) {
                VERBS.add(v);
                VERBS.add(v.substring(0, v.length() - 2) + "ez");
            }
        }
        VERBS.addAll(Arrays.asList(("faire faites cuire cuisez mettre mettez battre battez servir servez revenir reduire reduisez "
                + "fondre fondez couvrir couvrez recouvrir recouvrez garnir garnissez refroidir refroidissez rotir rotissez "
                + "blanchir blanchissez saisir saisissez remplir remplissez ouvrir ouvrez petrir petrissez attendre attendez "
                + "prendre prenez eteindre eteignez etendre etendez frire sortez appelez jeter jetez rappelez achetez").split(" ")));
    }

    public static Result parse(String text) {
        Result r = new Result();
        if (text == null) return r;
        String title = "";
        List<String> leftovers = new ArrayList<String>();
        int mode = NONE;
        String pendingPrefix = "";

        for (String line : prepare(text).split("\n")) {
            String s = LEAD.matcher(line.trim()).replaceFirst("").trim();
            if (s.length() == 0 || !hasLetterOrDigit(s)) continue;

            boolean numbered = false, etape = false;
            Matcher p = PREFIX.matcher(s);
            if (p.find()) {
                numbered = true;
                etape = p.group(1) != null;
                s = LEAD.matcher(s.substring(p.end())).replaceFirst("").trim();
                if (s.length() == 0) {
                    if (etape) mode = STEP;
                    continue;
                }
            }
            String n = norm(s);

            if (N_ING_HEAD.matcher(n).find()) { mode = ING; continue; }
            if (N_STEP_HEAD.matcher(n).find()) { mode = STEP; continue; }
            if (N_NEUTRAL.matcher(n).find() || N_NOISE.matcher(n).find() || N_PREPTIME.matcher(n).find()) continue;

            boolean verb = isVerbStart(n);
            boolean servings = !numbered && N_SERVINGS.matcher(n).find();
            boolean subHeader = servings || (s.endsWith(":") && s.length() <= 40);
            if (subHeader) {
                String h = s.endsWith(":") ? s.substring(0, s.length() - 1).trim() : s;
                if (mode == STEP) {
                    if (!servings) pendingPrefix = cap(h) + " : ";
                } else {
                    r.ingredients.add(cap(h) + " :");
                    if (!servings) mode = ING;
                }
                continue;
            }

            boolean looksIng = !verb && s.length() <= 80 && !n.matches("^\\d+ ingredients.*")
                    && (N_UNIT.matcher(n).find() || (N_QTY.matcher(n).find() && !n.startsWith("une fois")));
            boolean longLine = s.length() > 70 || s.split("\\s+").length >= 11;

            int kind;
            if (etape) {
                kind = STEP;
                mode = STEP;
            } else if (numbered) {
                kind = (looksIng && mode != STEP) ? ING : STEP;
                if (kind == STEP) mode = STEP;
            } else if (mode == ING) {
                if (verb || (longLine && !looksIng && s.indexOf(',') < 0)) { kind = STEP; mode = STEP; }
                else if (!looksIng && (s.endsWith("!") || s.endsWith("?"))) continue;
                else kind = ING;
            } else if (mode == STEP) {
                kind = STEP;
            } else {
                if (looksIng) kind = ING;
                else if (verb || N_STEP_START.matcher(n).find()) kind = STEP;
                else if (r.ingredients.isEmpty() && r.steps.isEmpty()) {
                    if (title.length() == 0) title = s; else leftovers.add(s);
                    continue;
                } else if (longLine) kind = STEP;
                else if (r.steps.isEmpty() && s.length() <= 40 && !s.endsWith("!") && !s.endsWith("?")) kind = ING;
                else if (!r.steps.isEmpty() && s.split("\\s+").length >= 3) kind = STEP;
                else continue;
            }

            if (kind == ING) {
                splitIngredients(s, r.ingredients);
            } else {
                int before = r.steps.size();
                splitSteps(s, r.steps);
                if (pendingPrefix.length() > 0 && r.steps.size() > before) {
                    r.steps.set(before, pendingPrefix + r.steps.get(before));
                    pendingPrefix = "";
                }
            }
        }

        r.title = cleanTitle(title);
        r.found = r.ingredients.size() >= 2 || r.steps.size() >= 2
                || (!r.ingredients.isEmpty() && !r.steps.isEmpty());
        if (r.ingredients.isEmpty() && r.steps.isEmpty()) {
            for (String s : leftovers) splitSteps(s, r.steps);
        }
        return r;
    }

    /** Nettoyage : emojis, hashtags, numeros en emoji, retours a la ligne. */
    private static String prepare(String text) {
        StringBuilder a = new StringBuilder();
        String t = text.replace("\r", "\n").replace('\u2019', '\'').replace('\u00a0', ' ').replace('\u202f', ' ');
        t = t.replaceAll("([0-9])\\uFE0F?\\u20E3", "\n$1. ");
        for (int i = 0; i < t.length(); ) {
            int c = t.codePointAt(i);
            i += Character.charCount(c);
            if (c == 0xFE0F || c == 0xFE0E || c == 0x200D || c == 0x200B || c == 0x2060 || c == 0x20E3
                    || (c >= 0x1F3FB && c <= 0x1F3FF) || (c >= 0xE0000 && c <= 0xE007F)) continue;
            if ((c >= 0x1D400 && c <= 0x1D7FF) || (c >= 0xFF01 && c <= 0xFF5E)) {
                a.append(Normalizer.normalize(new String(Character.toChars(c)), Normalizer.Form.NFKC));
            } else if (c >= 0x2460 && c <= 0x2468) {
                a.append('\n').append(c - 0x245F).append(". ");
            } else if (c == 0x1F51F) {
                a.append("\n10. ");
            } else if (c == 0x2022 || c == 0x25CF || c == 0x25AA || c == 0x25AB || c == 0x25FE || c == 0x25FD
                    || c == 0x2023 || c == 0x25E6 || c == 0x25B6 || c == 0x25BA || c == 0x27A1 || c == 0x2192
                    || c == 0x2713 || c == 0x2714 || c == 0x2705 || c == 0x2611) {
                a.append('\n');
            } else if ((c >= 0x1F000 && c <= 0x1FAFF) || (c >= 0x2600 && c <= 0x27BF) || (c >= 0x2B00 && c <= 0x2BFF)
                    || (c >= 0x2300 && c <= 0x23FF) || (c >= 0x25A0 && c <= 0x25FF) || (c >= 0x2190 && c <= 0x21FF)) {
                a.append(SEP);
            } else {
                a.appendCodePoint(c);
            }
        }
        t = URL.matcher(a.toString()).replaceAll(" ");
        t = TAGS.matcher(t).replaceAll(" ");

        StringBuilder b = new StringBuilder();
        for (String line : t.split("\n")) {
            String[] parts = line.split(String.valueOf(SEP));
            int filled = 0;
            boolean allShort = true;
            for (String part : parts) {
                if (part.trim().length() == 0) continue;
                filled++;
                if (part.trim().length() >= 45) allShort = false;
            }
            boolean cutAll = filled >= 3 && allShort;
            boolean first = true;
            for (String part : parts) {
                String q = part.trim();
                if (q.length() == 0) continue;
                if (!first) {
                    int c = q.codePointAt(0);
                    boolean cut = cutAll || Character.isDigit(c) || Character.isUpperCase(c) || c == 0xBD || c == 0xBC;
                    b.append(cut ? '\n' : ' ');
                }
                b.append(q);
                first = false;
            }
            b.append('\n');
        }
        t = b.toString().replaceAll("[ \\t]+", " ");
        t = INLINE_HEAD.matcher(t).replaceAll("\n$0\n");
        t = HEAD_THEN_QTY.matcher(t).replaceAll("$1\n");
        t = INLINE_ETAPE.matcher(t).replaceAll("\n");
        t = INLINE_NUM.matcher(t).replaceAll("\n");
        t = INLINE_DASH.matcher(t).replaceAll("\n");
        return breakBeforeVerbs(t);
    }

    private static final Pattern CAP_WORD = Pattern.compile("(?<=[\\p{Ll}0-9).!?]) (?=(\\p{Lu}[\\p{Ll}]+))");

    /** "... 1 pincee de sel Melanger le tout" : on coupe avant le verbe. */
    private static String breakBeforeVerbs(String t) {
        Matcher m = CAP_WORD.matcher(t);
        StringBuilder b = new StringBuilder();
        int start = 0;
        while (m.find()) {
            String before = t.substring(Math.max(0, m.start() - 5), m.start());
            if (before.matches("(?s)(.*\\s)?\\d{1,2}[.)]") || before.endsWith("\n")) continue;
            if (VERBS.contains(norm(m.group(1)))) {
                b.append(t, start, m.start()).append('\n');
                start = m.end();
            }
        }
        b.append(t.substring(start));
        return b.toString();
    }

    static String norm(String s) {
        String d = Normalizer.normalize(s.toLowerCase(Locale.FRANCE).replace("\u0153", "oe"), Normalizer.Form.NFD);
        return d.replaceAll("\\p{Mn}+", "").trim();
    }

    private static boolean isVerbStart(String n) {
        String x = n.replaceFirst("^(puis|ensuite|enfin|alors|et|apres cela)[ ,]+", "");
        x = x.replaceFirst("^(bien |delicatement |ensuite |puis )", "");
        Matcher m = Pattern.compile("^[a-z]+").matcher(x);
        return m.find() && VERBS.contains(m.group());
    }

    private static boolean hasLetterOrDigit(String s) {
        for (int i = 0; i < s.length(); i++) if (Character.isLetterOrDigit(s.charAt(i))) return true;
        return false;
    }

    private static void splitIngredients(String line, List<String> out) {
        for (String chunk : line.split("\\s*;\\s*|\\s+\\|\\s+")) {
            List<String> parts = splitCommas(chunk);
            boolean allQty = parts.size() > 1;
            boolean allShort = parts.size() >= 3;
            for (int i = 0; i < parts.size(); i++) {
                String n = norm(parts.get(i));
                if (i > 0 && !(N_QTY.matcher(n).find() || N_UNIT.matcher(n).find())) allQty = false;
                if (parts.get(i).length() > 40) allShort = false;
            }
            if (!allQty && !allShort) {
                parts = new ArrayList<String>();
                parts.add(chunk);
            }
            for (String part : parts) {
                for (String q : splitQuantities(part)) {
                    String c = LEAD.matcher(q.trim()).replaceFirst("")
                            .replaceAll("[\\s.,;:!]+$", "").replaceAll(" et$", "");
                    if (c.length() > 0 && hasLetterOrDigit(c)) out.add(cap(c));
                }
            }
        }
    }

    private static List<String> splitCommas(String s) {
        List<String> out = new ArrayList<String>();
        int depth = 0, start = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth <= 0 && i + 1 < s.length() && s.charAt(i + 1) == ' ') {
                out.add(s.substring(start, i).trim());
                start = i + 1;
            }
        }
        out.add(s.substring(start).trim());
        return out;
    }

    private static final Pattern QTY_UNIT = Pattern.compile(
            "(?<![\\p{L}0-9.,/(])\\d+(?:[.,/]\\d+)?\\s*(?:g|gr|kg|ml|cl|l|c\\.|cuill\\p{L}*|c\u00e0s|c\u00e0c|cas|cac|sachets?|pinc\u00e9es?|oeufs?|\u0153ufs?|jaunes?|gousses?)(?![\\p{L}])", F);

    private static List<String> splitQuantities(String s) {
        List<Integer> cuts = new ArrayList<Integer>();
        Matcher m = QTY_UNIT.matcher(s);
        int count = 0;
        while (m.find()) {
            count++;
            int i = m.start();
            if (i < 2 || s.charAt(i - 1) != ' ') continue;
            String before = s.substring(0, i - 1);
            if (!Character.isLetter(before.charAt(before.length() - 1))) continue;
            String last = norm(before.substring(before.lastIndexOf(' ') + 1));
            if (last.equals("de") || last.equals("a") || last.equals("environ") || last.equals("soit")
                    || last.equals("ou") || last.equals("x") || last.equals("sur") || last.equals("pour")) continue;
            cuts.add(i);
        }
        List<String> out = new ArrayList<String>();
        if (count < 2) {
            out.add(s);
            return out;
        }
        int start = 0;
        for (int c : cuts) {
            out.add(s.substring(start, c).trim());
            start = c;
        }
        out.add(s.substring(start).trim());
        return out;
    }

    private static final Pattern SENTENCE = Pattern.compile("(?<=[.!?;])\\s+(?=\\p{Lu})|\\s*;\\s*");
    private static final Pattern THEN = Pattern.compile("[,.]?\\s+(?:et )?(puis|ensuite)[ ,]+", F);

    private static void splitSteps(String line, List<String> out) {
        for (String sentence : SENTENCE.split(line)) {
            Matcher m = THEN.matcher(sentence);
            int start = 0;
            while (m.find()) {
                if (m.start() <= start) continue;
                String after = norm(sentence.substring(m.end()))
                        .replaceFirst("^(le |la |les |l'|y |en )", "");
                if (isVerbStart(after)) {
                    addStep(sentence.substring(start, m.start()), out);
                    start = m.end();
                }
            }
            addStep(sentence.substring(start), out);
        }
    }

    private static void addStep(String s, List<String> out) {
        String c = LEAD.matcher(s.trim()).replaceFirst("")
                .replaceFirst("^(?i)(puis|ensuite|enfin|et|alors)[ ,]+", "")
                .replaceAll("[\\s.,;:]+$", "");
        if (c.length() < 2 || !hasLetterOrDigit(c)) return;
        String n = norm(c);
        if (N_NOISE.matcher(n).find()) return;
        out.add(cap(c));
    }

    static String cap(String s) {
        if (s.length() == 0) return s;
        return s.substring(0, 1).toUpperCase(Locale.FRANCE) + s.substring(1);
    }

    static String cleanTitle(String s) {
        if (s == null) return "";
        String t = s.trim().replaceFirst("(?i)^(voici )?(la |ma |une )?recette( facile| rapide| express)?( des | de la | de l'| du | de | d'| aux | au | pour |\\s*:\\s*| )", "");
        String[] parts = t.split("[.!?|\n]+(\\s|$)|[!?|]| : | - ");
        t = parts.length > 0 ? parts[0].trim() : "";
        if (t.length() > 60) {
            int cut = t.lastIndexOf(' ', 60);
            t = t.substring(0, cut > 20 ? cut : 60).trim();
        }
        t = t.replaceAll("[\\s.,;:\\-\u2013]+$", "");
        return cap(t);
    }
}
