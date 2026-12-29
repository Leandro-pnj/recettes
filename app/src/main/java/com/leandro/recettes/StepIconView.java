package com.leandro.recettes;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.text.Normalizer;

/**
 * Illustration d'une etape de recette. Les traces viennent des icones de
 * Tabler Icons, Phosphor Icons, Material Symbols et Game Icons
 * (voir LICENSE-icones.txt). Le dessin se fait sans bibliotheque externe
 * pour marcher des Android 4.4.
 */
final class StepIconView extends View {
    private static final int BG = 0xFFF6EBD7;
    private static final int INK = 0xFF3C2F23;
    private static final String FALLBACK = "tabler:chef-hat";

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private IconStore.Icon icon;

    StepIconView(Context c) {
        super(c);
        bgPaint.setColor(BG);
        bgPaint.setStyle(Paint.Style.FILL);
        strokePaint.setColor(INK);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        fillPaint.setColor(INK);
        fillPaint.setStyle(Paint.Style.FILL);
    }

    void setStep(String step) {
        IconStore.Icon next = IconStore.get(getContext(), forStep(step));
        if (next == null) next = IconStore.get(getContext(), FALLBACK);
        icon = next;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = Math.min(getWidth(), getHeight());
        if (size <= 0) return;
        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, size / 2f, bgPaint);
        if (icon == null || icon.layers.length == 0) return;
        float box = Math.max(icon.width, icon.height);
        if (box <= 0) return;
        float scale = size * 0.62f / box;
        canvas.save();
        canvas.translate((getWidth() - icon.width * scale) / 2f, (getHeight() - icon.height * scale) / 2f);
        canvas.scale(scale, scale);
        for (int i = 0; i < icon.layers.length; i++) {
            IconStore.Layer layer = icon.layers[i];
            Paint paint = layer.fill ? fillPaint : strokePaint;
            paint.setAlpha(layer.alpha);
            if (layer.fill) {
                canvas.drawPath(layer.path, paint);
            } else {
                paint.setStrokeWidth(layer.strokeWidth);
                canvas.drawPath(layer.path, paint);
            }
        }
        canvas.restore();
    }

    static String forStep(String step) {
        String s = plain(step);

        // Conservation, repos et mesures
        if (hasStem(s, "refriger", "frigo", "au frais", "au froid", "conge", "glaciateur", "freezer", "refroidir", "refroidissez")) return "game:fridge";
        if (hasStem(s, "laisser reposer", "reposer", "reposez", "repos", "attendre", "patienter", "reserver", "laissez")) return "ph:bowl-steam-duotone";
        if (hasStem(s, "peser", "pesez", "pesee", "mesurer", "mesurez", "balance", "quantite")) return "game:kitchen-scale";

        // Lavage et decoupe
        if (hasStem(s, "laver", "lavez", "rincer", "rincez", "nettoyer", "nettoyez")) return "game:kitchen-tap";
        if (hasStem(s, "couper", "coupez", "emincer", "emincez", "hacher", "hachez", "trancher", "tranchez", "ciseler", "ciselez", "decouper", "decoupez", "tailler", "taillez", "eplucher", "epluchez", "peler", "pelez")) {
            if (hasWord(s, "pizza")) return "game:pizza-cutter";
            if (hasStem(s, "hacher", "hachez") && hasStem(s, "viande", "boeuf", "porc", "veau", "agneau")) return "game:manual-meat-grinder";
            return "game:cleaver";
        }

        // Melange et pate
        if (hasStem(s, "fouetter", "fouettez", "fouet", "battre", "battez", "battu", "battue", "emulsionner", "emulsionnez", "monter en neige")) return "game:whisk";
        if (hasStem(s, "mixer", "mixez", "mixeur", "blender", "broyer", "brovez")) return "game:blender";
        if (hasStem(s, "melanger", "melangez", "melange", "remuer", "remuez", "incorporer", "incorporez")) return "game:bowl-spiral";
        if (hasStem(s, "petrir", "petrissez", "malaxer", "malaxez", "faconner", "faconnez", "travailler la pate")) return "game:bread";
        if (hasStem(s, "etaler", "etalez", "rouler", "roulez", "abaisser", "abaissez", "rouleau")) return "game:dough-roller";
        if (hasStem(s, "casser", "cassez") && hasStem(s, "oeuf", "oeufs")) return "ph:egg-crack-duotone";

        // Cuisson
        if (hasStem(s, "micro onde", "micro ondes")) return "material:microwave";
        if (hasStem(s, "grille pain", "toaster")) return "game:toaster";
        if (hasStem(s, "sortir du four", "retirer du four", "sortez du four", "retirez du four")) return "game:cooking-glove";
        if (hasStem(s, "enfourner", "enfournez")) return "ph:oven-duotone";
        if (hasStem(s, "poele", "poelee", "poeler", "poelez", "faire sauter", "faites sauter", "rissoler", "rissolent", "frire", "friture", "faire frire", "faites frire")) return "material:skillet-cooktop";
        if (hasStem(s, "wok")) return "game:wok";
        if (hasStem(s, "barbecue", "grill", "griller", "grillez")) return "game:barbecue";
        if (hasStem(s, "reduire en puree", "mettre en puree", "en puree")) return "game:blender";
        if (hasStem(s, "casserole", "marmite", "mijoter", "mijotez", "faire revenir", "faites revenir", "faire dorer", "faites dorer", "saisir", "saisissez", "reduire", "reduisez", "epaissir", "epaississez", "faire fondre", "faites fondre", "fondre")) return "game:cooking-pot";
        if (hasStem(s, "vapeur")) return "ph:bowl-steam-duotone";
        if (hasStem(s, "bouillir", "bouillez", "bouillonnement", "fremir", "fremissement", "ebullition", "faire bouillir", "faites bouillir")) return "game:boiling-bubbles";
        if (hasStem(s, "chauffer", "chauffez", "rechauffer", "rechauffez", "tiedir", "tiedissez")) return "game:gas-stove";
        if (hasWord(s, "feu", "feux")) return "game:gas-stove";
        if (hasStem(s, "cuire", "cuisez", "cuisent", "cuisson", "faire cuire", "faites cuire") && hasStem(s, "pate", "pates", "riz", "legume", "legumes", "oeuf", "oeufs", "pomme de terre", "pommes de terre")) return "game:cooking-pot";
        if (hasStem(s, "cuire", "cuisez", "cuisent", "cuisson", "cuit", "cuite", "cuits", "cuites", "rotir", "rotissez", "braiser", "braisez", "gratiner", "gratinez") || hasWord(s, "four", "fours")) return "ph:oven-duotone";

        // Dressage et assaisonnement
        if (hasStem(s, "servir", "servez", "dresser", "dressez", "presenter", "presentez", "dressage")) return "game:hot-meal";
        if (hasStem(s, "poivrer", "poivrez", "poivre")) return "tabler:pepper";
        if (hasStem(s, "saler", "salez", "saupoudrer", "saupoudrez", "assaisonner", "assaisonnez", "epice", "epices", "epicer", "garnir", "garnissez", "decorer", "decorez")) return "game:salt-shaker";
        if (hasStem(s, "verser", "versez", "renverser", "renversez")) return "game:pouring-pot";
        if (hasStem(s, "egoutter", "egouttez")) return "ph:bowl-food-duotone";
        if (hasStem(s, "manger", "mangez", "deguster", "degustez", "gouter", "goutez")) return "game:meal";

        // Plats prepares et desserts
        if (hasStem(s, "pate brisee", "pate feuilletee", "pate a tarte", "pate a pizza", "pate sablee")) return "game:dough-roller";
        if (hasWord(s, "pates") || hasStem(s, "nouille", "nouilles", "spaghetti", "macaroni", "tagliatelle", "lasagne", "lasagnes", "tortellini", "gnocchi", "penne", "fusilli", "rigatoni", "vermicelle", "vermicelles")) return "game:noodle-ball";
        if (hasWord(s, "pate")) return "game:dough-roller";
        if (hasStem(s, "pizza")) return "game:pizza-slice";
        if (hasStem(s, "burger", "hamburger")) return "tabler:burger";
        if (hasStem(s, "sandwich", "panini")) return "game:sandwich";
        if (hasStem(s, "tacos")) return "game:tacos";
        if (hasStem(s, "frites")) return "game:french-fries";
        if (hasStem(s, "kebab", "doner")) return "game:doner-kebab";
        if (hasStem(s, "curry")) return "material:japanese-curry";
        if (hasStem(s, "ramen")) return "material:ramen-dining";
        if (hasStem(s, "bento")) return "material:bento";
        if (hasStem(s, "sushi", "maki")) return "game:bowl-of-rice";
        if (hasStem(s, "bao")) return "game:dumpling-bao";
        if (hasStem(s, "dumpling", "ravioli", "raviole", "raviolis", "gyoza", "wonton", "nem", "nems")) return "game:dumpling";
        if (hasStem(s, "soupe", "veloute", "potage", "gaspacho")) return "tabler:soup";
        if (hasStem(s, "salade", "crudite", "crudites")) return "tabler:salad";
        if (hasStem(s, "crepe", "crepes")) return "tabler:cake-roll";
        if (hasStem(s, "gaufre", "gaufres", "pancake", "pancakes")) return "game:pie-slice";
        if (hasStem(s, "gateau", "gateaux")) return "material:cake";
        if (hasStem(s, "tarte", "tartes", "quiche", "tourte", "pie")) return "game:pie-slice";
        if (hasStem(s, "muffin", "muffins", "cupcake", "cupcakes")) return "game:cupcake";
        if (hasStem(s, "brioche", "croissant", "croissants", "viennoiserie", "pain au chocolat")) return "game:croissant";
        if (hasStem(s, "gingembre", "pain d epices")) return "game:gingerbread-man";
        if (hasStem(s, "pain perdu", "tartine", "toast")) return "game:butter-toast";
        if (hasStem(s, "pain de mie", "tranche de pain")) return "game:sliced-bread";
        if (hasStem(s, "pain", "pains", "baguette", "baguettes")) return "game:bread";
        if (hasStem(s, "biscuit", "biscuits", "cookie", "cookies", "sable", "sables")) return "game:cookie";
        if (hasStem(s, "chocolat", "chocolats", "cacao")) return "game:chocolate-bar";
        if (hasStem(s, "bonbon", "bonbons")) return "tabler:candy";
        if (hasStem(s, "sucre d orge", "candy")) return "game:candy-canes";
        if (hasStem(s, "glace", "glaces", "sorbet", "glacier")) return "game:ice-cream-cone";
        if (hasStem(s, "popsicle", "glace a l eau")) return "ph:popsicle-duotone";
        if (hasStem(s, "lollipop", "sucette")) return "game:spiral-lollipop";
        if (hasStem(s, "flan", "pudding", "mousse", "clafoutis", "panna cotta")) return "game:jelly";
        if (hasStem(s, "tiramisu")) return "tabler:cake";
        if (hasStem(s, "popcorn")) return "game:popcorn";
        if (hasStem(s, "nachos")) return "game:nachos";
        if (hasStem(s, "pretzel", "bretzel")) return "game:pretzel";
        if (hasStem(s, "beignet", "beignets", "donut", "doughnut", "doughnuts")) return "game:donut";

        // Ingredients
        if (hasStem(s, "oeuf", "oeufs")) return "ph:egg-duotone";
        if (hasStem(s, "fromage blanc", "ricotta", "mascarpone", "yaourt", "yogourt", "creme fraiche", "creme liquide", "creme")) return "game:milk-carton";
        if (hasWord(s, "lait", "laits") || hasStem(s, "lait entier", "lait demi ecreme", "lait concentre", "lait de coco")) return "game:milk-carton";
        if (hasStem(s, "fromage", "fromages", "parmesan", "gruyere", "mozzarella", "feta", "chevre", "comte", "emmental", "raclette", "reblochon", "camembert")) return "game:cheese-wedge";
        if (hasStem(s, "beurre", "margarine", "graisse", "saindoux")) return "game:butter";
        if (hasStem(s, "huile", "vinaigre", "vinaigrette")) return "tabler:bottle";
        if (hasStem(s, "farine", "semoule", "levure", "maizena", "chapelure", "fecule")) return "game:flour";
        if (hasStem(s, "sucre", "sucre glace", "sucre roux")) return "game:sugar-cane";
        if (hasStem(s, "miel")) return "game:honey-jar";
        if (hasStem(s, "confiture", "marmelade", "conserve de fruits")) return "material:open-jam";
        if (hasStem(s, "moutarde", "ketchup", "mayonnaise", "mayo")) return "game:ketchup";
        if (hasStem(s, "sauce", "bechamel")) return "game:saucepan";
        if (hasWord(s, "sel")) return "game:salt-shaker";
        if (hasStem(s, "vanille")) return "game:vanilla-flower";
        if (hasStem(s, "cannelle", "muscade", "girofle", "paprika", "curcuma", "cumin", "safran", "epice", "epices", "herbe", "herbes", "persil", "coriandre", "basilic", "thym", "romarin", "origan", "laurier")) return "game:grain";
        if (hasStem(s, "amande", "amandes", "noix", "noisette", "noisettes", "pistache", "pistaches", "chataigne", "chataignes")) return "game:almond";
        if (hasStem(s, "cacahuete", "cacahuetes", "arachide", "arachides")) return "game:peanut";
        if (hasStem(s, "riz", "risotto", "paella")) return "game:bowl-of-rice";
        if (hasStem(s, "quinoa", "boulgour", "couscous", "lentille", "lentilles", "haricot", "haricots", "pois chiche", "pois chiches", "petit pois", "petits pois", "avoine", "flocon", "flocons", "muesli", "cereale", "cereales")) return "game:grain";
        if (hasStem(s, "pomme de terre", "pommes de terre", "patate", "patates")) return "game:potato";
        if (hasStem(s, "carotte", "carottes")) return "game:carrot";
        if (hasStem(s, "tomate", "tomates", "coulis de tomate", "concentre de tomate")) return "game:tomato";
        if (hasWord(s, "ail", "ails") || hasStem(s, "oignon", "oignons", "echalote", "echalottes", "gousse", "gousses")) return "game:garlic";
        if (hasStem(s, "poireau", "poireaux")) return "game:leek";
        if (hasStem(s, "aubergine", "aubergines")) return "game:aubergine";
        if (hasStem(s, "courgette", "courgettes", "concombre", "concombres", "cornichon", "cornichons")) return "game:pickle";
        if (hasStem(s, "potiron", "citrouille", "courge", "butternut")) return "game:pumpkin";
        if (hasStem(s, "brocoli", "brocolis")) return "game:broccoli";
        if (hasStem(s, "chou", "choux", "chou fleur", "chou vert", "chou rouge")) return "game:cabbage";
        if (hasStem(s, "epinard", "epinards", "laitue", "mache", "roquette", "endive", "blette", "blettes")) return "tabler:salad";
        if (hasStem(s, "champignon", "champignons")) return "game:mushroom";
        if (hasWord(s, "mais") || hasStem(s, "mais doux", "epi de mais")) return "game:corn";
        if (hasStem(s, "betterave", "betteraves")) return "game:beet";
        if (hasStem(s, "artichaut", "artichauts")) return "game:artichoke";
        if (hasStem(s, "asperge", "asperges")) return "game:asparagus";
        if (hasStem(s, "radis")) return "game:raddish";
        if (hasStem(s, "legume", "legumes", "crudite", "crudites")) return "game:broccoli";
        if (hasStem(s, "pomme", "pommes")) return "game:shiny-apple";
        if (hasStem(s, "poire", "poires")) return "game:pear";
        if (hasStem(s, "banane", "bananes")) return "game:banana";
        if (hasStem(s, "fraise", "fraises")) return "game:strawberry";
        if (hasStem(s, "framboise", "framboises")) return "game:raspberry";
        if (hasStem(s, "myrtille", "myrtilles", "baie", "baies", "fruit rouge", "fruits rouges")) return "game:berries-bowl";
        if (hasStem(s, "citron", "citrons")) return "game:lemon";
        if (hasStem(s, "orange", "oranges")) return "ph:orange-duotone";
        if (hasStem(s, "pamplemousse")) return "ph:orange-slice-duotone";
        if (hasStem(s, "raisin", "raisins")) return "game:grapes";
        if (hasStem(s, "cerise", "cerises")) return "tabler:cherry";
        if (hasStem(s, "peche", "peches", "abricot", "abricots", "prune", "prunes", "mangue", "mangues")) return "game:peach";
        if (hasStem(s, "melon", "pasteque")) return "tabler:melon";
        if (hasStem(s, "ananas")) return "game:pineapple";
        if (hasStem(s, "kiwi", "kiwis")) return "game:kiwi-fruit";
        if (hasStem(s, "avocat", "avocats")) return "game:avocado";
        if (hasStem(s, "olive", "olives")) return "game:olive";
        if (hasStem(s, "fruit", "fruits")) return "game:fruit-bowl";

        // Viandes, poissons et fruits de mer
        if (hasStem(s, "poulet", "volaille", "dinde", "cuisse", "cuisses", "aile", "ailes")) return "game:chicken-leg";
        if (hasStem(s, "canard", "magret")) return "game:roast-chicken";
        if (hasStem(s, "lardon", "lardons", "bacon", "poitrine")) return "game:bacon";
        if (hasStem(s, "jambon", "prosciutto")) return "game:ham-shank";
        if (hasStem(s, "saucisse", "saucisses", "chorizo", "merguez")) return "game:sausage";
        if (hasStem(s, "saucisson", "salami")) return "game:sliced-sausage";
        if (hasWord(s, "hache", "hachee", "haches") || hasStem(s, "viande", "boulette", "boulettes", "farce")) return "game:meat";
        if (hasStem(s, "steak", "entrecote", "boeuf", "porc", "agneau", "veau")) return "game:steak";
        if (hasStem(s, "saumon")) return "game:salmon";
        if (hasStem(s, "poisson", "poissons", "cabillaud", "colin", "thon", "truite", "merlu", "dorade", "sardine", "sardines")) return "tabler:fish";
        if (hasStem(s, "crevette", "crevettes", "gambas")) return "game:shrimp";
        if (hasStem(s, "crabe", "tourteau")) return "game:crab";
        if (hasWord(s, "moule") || hasStem(s, "moule a")) return "tabler:cake";
        if (hasStem(s, "moules")) return "game:mussel";
        if (hasStem(s, "saint jacques", "coquille saint jacques")) return "game:scallop";
        if (hasStem(s, "huitre", "huitres")) return "game:oyster";
        if (hasStem(s, "calamar", "calmars", "encornet")) return "game:squid";
        if (hasStem(s, "pieuvre", "poulpe")) return "game:octopus";

        // Boissons et contenants
        if (hasStem(s, "cafetiere", "cafetieres")) return "game:coffee-pot";
        if (hasWord(s, "cafe", "cafes")) return "game:coffee-cup";
        if (hasStem(s, "theiere", "theieres")) return "game:teapot";
        if (hasWord(s, "the") || hasStem(s, "infusion", "tisane")) return "ph:tea-bag-duotone";
        if (hasStem(s, "vin", "vins")) return "game:wine-bottle";
        if (hasStem(s, "biere", "bieres")) return "game:beer-stein";
        if (hasStem(s, "champagne")) return "tabler:glass-champagne";
        if (hasStem(s, "cocktail", "mojito", "aperitif", "kir")) return "tabler:glass-cocktail";
        if (hasWord(s, "jus") || hasStem(s, "jus de")) return "material:local-drink";
        if (hasStem(s, "smoothie", "milkshake", "milk shake")) return "tabler:milkshake";
        if (hasStem(s, "soda", "limonade", "cola")) return "game:soda-can";
        if (hasWord(s, "eau", "eaux")) return "tabler:glass-full";
        if (hasStem(s, "pichet", "carafe")) return "game:jug";
        if (hasStem(s, "bouteille", "bouteilles")) return "tabler:bottle";
        if (hasStem(s, "bocal", "bocaux")) return "game:mason-jar";
        if (hasStem(s, "conserve", "conserves", "boite de conserve")) return "game:opened-food-can";

        // Ustensiles et vaisselle
        if (hasStem(s, "cuisine", "cuisiner", "cuisinier", "cuisiniere")) return "material:kitchen";
        if (hasStem(s, "chef", "cuisto")) return "game:cook";
        if (hasStem(s, "couteau", "couteaux", "lame")) return "game:kitchen-knives";
        if (hasStem(s, "fourchette", "fourchettes", "cuillere", "cuilleres", "couverts")) return "game:knife-fork";
        if (hasStem(s, "louche")) return "game:ladle";
        if (hasStem(s, "spatule")) return "tabler:grill-spatula";
        if (hasStem(s, "fouet")) return "game:whisk";
        if (hasStem(s, "rouleau")) return "game:dough-roller";
        if (hasStem(s, "balance")) return "game:kitchen-scale";
        if (hasStem(s, "toaster")) return "game:toaster";
        if (hasWord(s, "four", "fours")) return "ph:oven-duotone";
        if (hasStem(s, "frigo", "refrigerateur")) return "game:fridge";
        if (hasStem(s, "robot", "mixeur")) return "game:blender";
        if (hasStem(s, "bouilloire")) return "material:kettle";
        if (hasStem(s, "cocotte", "autocuiseur")) return "game:pressure-cooker";
        if (hasStem(s, "cuiseur a riz")) return "game:rice-cooker";
        if (hasStem(s, "presse agrumes", "presse citron")) return "game:manual-juicer";
        if (hasStem(s, "hachoir")) return "game:manual-meat-grinder";
        if (hasStem(s, "mortier", "pilon")) return "game:mortar";
        if (hasStem(s, "gant", "gants", "manique")) return "game:cooking-glove";
        if (hasStem(s, "tablier")) return "material:person-apron";
        if (hasStem(s, "saladier", "jatte") || hasWord(s, "bol", "bols")) return "tabler:bowl";
        if (hasStem(s, "assiette", "assiettes") || hasWord(s, "plat", "plats")) return "game:meal";
        if (hasStem(s, "tasse", "tasses") || hasWord(s, "mug", "mugs")) return "tabler:mug";
        if (hasStem(s, "verre", "verres")) return "tabler:glass";
        if (hasStem(s, "panier", "paniers")) return "tabler:basket";
        if (hasStem(s, "courses", "supermarche") || hasWord(s, "marche")) return "material:grocery";
        if (hasStem(s, "restaurant")) return "material:restaurant";
        if (hasStem(s, "petit dejeuner")) return "material:breakfast-dining";
        if (hasStem(s, "brunch")) return "material:brunch-dining";
        if (hasStem(s, "dejeuner")) return "material:lunch-dining";
        if (hasStem(s, "diner")) return "material:dinner-dining";
        if (hasStem(s, "repas", "collation")) return "game:meal";

        // Ajout generique
        if (hasStem(s, "ajouter", "ajoutez", "ajout", "mettre", "mettez", "deposer", "deposez", "incorporer", "incorporez")) return "game:pouring-pot";
        return FALLBACK;
    }

    private static boolean hasStem(String text, String... stems) {
        String padded = " " + text;
        for (int i = 0; i < stems.length; i++) {
            if (padded.indexOf(" " + stems[i]) >= 0) return true;
        }
        return false;
    }

    private static boolean hasWord(String text, String... words) {
        String padded = " " + text + " ";
        for (int i = 0; i < words.length; i++) {
            if (padded.indexOf(" " + words[i] + " ") >= 0) return true;
        }
        return false;
    }

    private static String plain(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder(n.length());
        boolean space = true;
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (Character.getType(ch) == Character.NON_SPACING_MARK) continue;
            if (ch == 'œ' || ch == 'Œ') {
                out.append("oe");
                space = false;
            } else if (ch == 'æ' || ch == 'Æ') {
                out.append("ae");
                space = false;
            } else if (Character.isLetterOrDigit(ch)) {
                out.append(Character.toLowerCase(ch));
                space = false;
            } else if (!space) {
                out.append(' ');
                space = true;
            }
        }
        return out.toString().trim();
    }
}
