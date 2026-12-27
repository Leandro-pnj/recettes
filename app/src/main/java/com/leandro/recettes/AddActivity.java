package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AddActivity extends Screen {
    private static final int EDIT = 1;
    private static final int CHOICE = 0, LINK = 1, TEXT = 2;

    private int mode = CHOICE;
    private int request;
    private Recipe fromTikTok;
    private EditText input;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            mode = state.getInt("mode");
            String saved = state.getString("tiktok");
            if (saved != null) fromTikTok = Recipe.fromString(saved);
        }
        show(mode);
        if (state != null && input != null) input.setText(state.getString("input"));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("mode", mode);
        if (fromTikTok != null) out.putString("tiktok", fromTikTok.asString());
        if (input != null) out.putString("input", input.getText().toString());
    }

    @Override
    public void onBackPressed() {
        request++;
        if (mode == CHOICE) {
            finish();
        } else {
            fromTikTok = null;
            show(CHOICE);
        }
    }

    private Button big(String label, View.OnClickListener click) {
        Button b = Ui.button(this, label, false);
        b.setMinHeight(Ui.dp(this, 76));
        b.setTextSize(21);
        b.setOnClickListener(click);
        content.addView(b, Ui.lp(this, Ui.MATCH, Ui.WRAP, 18));
        return b;
    }

    private void show(int wanted) {
        mode = wanted;
        input = null;
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (mode == LINK) showLink();
        else if (mode == TEXT) showText();
        else showChoice();
    }

    private void showChoice() {
        build("Ajouter une recette");
        List<Recipe> all = Store.all(this);
        int total = all.size();
        int favorites = 0;
        int notes = 0;
        int photos = 0;
        int noCategory = 0;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).favorite) favorites++;
            if (all.get(i).note != null && all.get(i).note.trim().length() > 0) notes++;
            if (all.get(i).photo != null && all.get(i).photo.length() > 0) photos++;
            if (all.get(i).category == null || all.get(i).category.length() == 0) noCategory++;
        }
        String countLine = total + (total > 1 ? " recettes enregistrées" : " recette enregistrée");
        if (favorites > 0) {
            countLine += "  ·  " + favorites + (favorites > 1 ? " favorites" : " favorite");
        }
        if (notes > 0) {
            countLine += "  ·  " + notes + " avec note";
        }
        if (photos > 0) {
            countLine += "  ·  " + photos + " avec photo";
        }
        if (noCategory > 0) {
            countLine += "  ·  " + noCategory + " sans catégorie";
        }
        content.addView(Ui.text(this, countLine, 16, Ui.GREY),
                Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        content.addView(Ui.text(this, freeSpaceText(), 16, Ui.GREY),
                Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        String version = appVersion();
        if (version.length() > 0) {
            content.addView(Ui.text(this, "Version : " + version, 16, Ui.GREY),
                    Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        }
        big("Depuis TikTok", new View.OnClickListener() {
            public void onClick(View v) {
                show(LINK);
            }
        });
        big("Coller un texte", new View.OnClickListener() {
            public void onClick(View v) {
                fromTikTok = null;
                show(TEXT);
            }
        });
        big("Écrire à la main", new View.OnClickListener() {
            public void onClick(View v) {
                openEdit(new Recipe(), "");
            }
        });
        TextView help = Ui.link(this, "Aide");
        help.setTextColor(Ui.GREY);
        help.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showHelp();
            }
        });
        content.addView(help, Ui.lp(this, Ui.MATCH, Ui.WRAP, 16));
        TextView stats = Ui.link(this, "Statistiques");
        stats.setTextColor(Ui.GREY);
        stats.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showStats();
            }
        });
        content.addView(stats, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView backup = Ui.link(this, "Sauvegarde de mes recettes");
        backup.setTextColor(Ui.GREY);
        backup.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(AddActivity.this, BackupActivity.class));
            }
        });
        content.addView(backup, Ui.lp(this, Ui.MATCH, Ui.WRAP, 40));
        TextView textSize = Ui.link(this, "Taille du texte des recettes");
        textSize.setTextColor(Ui.GREY);
        textSize.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseTextSize();
            }
        });
        content.addView(textSize, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        final TextView screen = Ui.link(this, screenText());
        screen.setTextColor(Ui.GREY);
        screen.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean value = !getSharedPreferences("accueil", MODE_PRIVATE).getBoolean("ecran", true);
                getSharedPreferences("accueil", MODE_PRIVATE).edit().putBoolean("ecran", value).apply();
                screen.setText(screenText());
            }
        });
        content.addView(screen, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        final TextView columns = Ui.link(this, columnsText());
        columns.setTextColor(Ui.GREY);
        columns.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean value = !getSharedPreferences("accueil", MODE_PRIVATE).getBoolean("colonnes3", false);
                getSharedPreferences("accueil", MODE_PRIVATE).edit().putBoolean("colonnes3", value).apply();
                columns.setText(columnsText());
            }
        });
        content.addView(columns, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        final TextView ringtone = Ui.link(this, ringtoneText());
        ringtone.setTextColor(Ui.GREY);
        ringtone.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean value = !getSharedPreferences("accueil", MODE_PRIVATE).getBoolean("sonnerie", false);
                getSharedPreferences("accueil", MODE_PRIVATE).edit().putBoolean("sonnerie", value).apply();
                ringtone.setText(ringtoneText());
            }
        });
        content.addView(ringtone, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetDisplay = Ui.link(this, "Réinitialiser les réglages d'affichage");
        resetDisplay.setTextColor(Ui.GREY);
        resetDisplay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetDisplay(screen, columns);
            }
        });
        content.addView(resetDisplay, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        addResetLink("Réinitialiser les filtres de l'accueil", "accueil",
                new String[]{"recherche", "favoris", "rapides", "longues", "sansphoto", "photo", "note", "catfilter", "crefiltre", "recentes", "faites", "sansetape"},
                "Réinitialiser les filtres de l'accueil ?",
                "La recherche et les filtres favoris, rapides, longues, sans photo, photo, note, catégorie, créateur, récentes, étapes faites et sans étape seront effacés.");
        addResetLink("Réinitialiser les coches d'ingrédients", "coches", null,
                "Réinitialiser les coches d'ingrédients ?",
                "Les ingrédients cochés de toutes les recettes seront décochés.");
        addResetLink("Réinitialiser les étapes faites", "etapesfaites", null,
                "Réinitialiser les étapes faites ?",
                "La progression des étapes faites de toutes les recettes sera effacée.");
        addResetLink("Réinitialiser la lecture en cours", "lecture", null,
                "Réinitialiser la lecture en cours ?",
                "La page d'étape mémorisée pour chaque recette sera oubliée.");
        addResetLink("Réinitialiser le dernier minuteur", "minuteur", null,
                "Réinitialiser le dernier minuteur ?",
                "La durée du dernier minuteur utilisé sera oubliée.");
        TextView resetFavorites = Ui.link(this, "Réinitialiser les favoris");
        resetFavorites.setTextColor(Ui.GREY);
        resetFavorites.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetFavorites();
            }
        });
        content.addView(resetFavorites, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetSort = Ui.link(this, "Réinitialiser le tri");
        resetSort.setTextColor(Ui.GREY);
        resetSort.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetSort();
            }
        });
        content.addView(resetSort, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView forgetLast = Ui.link(this, "Oublier la dernière recette ouverte");
        forgetLast.setTextColor(Ui.GREY);
        forgetLast.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmForgetLast();
            }
        });
        content.addView(forgetLast, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetCreators = Ui.link(this, "Réinitialiser les créateurs");
        resetCreators.setTextColor(Ui.GREY);
        resetCreators.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetCreators();
            }
        });
        content.addView(resetCreators, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetNotes = Ui.link(this, "Réinitialiser les notes");
        resetNotes.setTextColor(Ui.GREY);
        resetNotes.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetNotes();
            }
        });
        content.addView(resetNotes, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetCategories = Ui.link(this, "Réinitialiser les catégories");
        resetCategories.setTextColor(Ui.GREY);
        resetCategories.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetCategories();
            }
        });
        content.addView(resetCategories, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetPortions = Ui.link(this, "Réinitialiser les portions");
        resetPortions.setTextColor(Ui.GREY);
        resetPortions.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetPortions();
            }
        });
        content.addView(resetPortions, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetTimes = Ui.link(this, "Réinitialiser les temps");
        resetTimes.setTextColor(Ui.GREY);
        resetTimes.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetTimes();
            }
        });
        content.addView(resetTimes, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetLinks = Ui.link(this, "Réinitialiser les liens vidéo");
        resetLinks.setTextColor(Ui.GREY);
        resetLinks.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetLinks();
            }
        });
        content.addView(resetLinks, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView resetPhotos = Ui.link(this, "Réinitialiser les photos");
        resetPhotos.setTextColor(Ui.GREY);
        resetPhotos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetPhotos();
            }
        });
        content.addView(resetPhotos, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
    }

    private void confirmResetPortions() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les portions ?")
                .setMessage("Le nombre de portions de toutes les recettes sera effacé.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.servings > 0) {
                                r.servings = 0;
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucune portion", "Aucune recette n'a de portions renseignées.");
                        } else {
                            Ui.message(AddActivity.this, "Portions réinitialisées",
                                    changed + (changed > 1 ? " recettes n'ont plus de portions."
                                            : " recette n'a plus de portions."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetTimes() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les temps ?")
                .setMessage("La préparation et la cuisson de toutes les recettes seront effacées.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && (r.prepMinutes > 0 || r.cookMinutes > 0)) {
                                r.prepMinutes = 0;
                                r.cookMinutes = 0;
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucun temps", "Aucune recette n'a de temps renseigné.");
                        } else {
                            Ui.message(AddActivity.this, "Temps réinitialisés",
                                    changed + (changed > 1 ? " recettes n'ont plus de temps."
                                            : " recette n'a plus de temps."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetLinks() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les liens vidéo ?")
                .setMessage("Le lien vidéo de toutes les recettes sera effacé.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.link != null && r.link.trim().length() > 0) {
                                r.link = "";
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucun lien", "Aucune recette n'a de lien vidéo.");
                        } else {
                            Ui.message(AddActivity.this, "Liens réinitialisés",
                                    changed + (changed > 1 ? " recettes n'ont plus de lien."
                                            : " recette n'a plus de lien."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetPhotos() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les photos ?")
                .setMessage("La photo de toutes les recettes sera retirée.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.photo != null && r.photo.trim().length() > 0) {
                                r.photo = "";
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucune photo", "Aucune recette n'a de photo.");
                        } else {
                            Ui.message(AddActivity.this, "Photos retirées",
                                    changed + (changed > 1 ? " recettes n'ont plus de photo."
                                            : " recette n'a plus de photo."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetCategories() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les catégories ?")
                .setMessage("La catégorie de toutes les recettes sera remise à Aucune.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.category != null && r.category.length() > 0) {
                                r.category = "";
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucune catégorie", "Aucune recette n'a de catégorie.");
                        } else {
                            Ui.message(AddActivity.this, "Catégories réinitialisées",
                                    changed + (changed > 1 ? " recettes n'ont plus de catégorie."
                                            : " recette n'a plus de catégorie."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetNotes() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les notes ?")
                .setMessage("La note de toutes les recettes sera effacée.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.note != null && r.note.trim().length() > 0) {
                                r.note = "";
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucune note", "Aucune recette n'a de note.");
                        } else {
                            Ui.message(AddActivity.this, "Notes réinitialisées",
                                    changed + (changed > 1 ? " recettes n'ont plus de note."
                                            : " recette n'a plus de note."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetCreators() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les créateurs ?")
                .setMessage("Le créateur de toutes les recettes sera effacé.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.creator != null && r.creator.trim().length() > 0) {
                                r.creator = "";
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucun créateur", "Aucune recette n'a de créateur.");
                        } else {
                            Ui.message(AddActivity.this, "Créateurs réinitialisés",
                                    changed + (changed > 1 ? " recettes n'ont plus de créateur."
                                            : " recette n'a plus de créateur."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetFavorites() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les favoris ?")
                .setMessage("Toutes les recettes seront retirées des favoris.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int changed = 0;
                        List<Recipe> all = Store.all(AddActivity.this);
                        for (int i = 0; i < all.size(); i++) {
                            Recipe r = Store.get(AddActivity.this, all.get(i).id);
                            if (r != null && r.favorite) {
                                r.favorite = false;
                                if (Store.save(AddActivity.this, r)) changed++;
                            }
                        }
                        if (changed == 0) {
                            Ui.message(AddActivity.this, "Aucun favori", "Aucune recette n'est dans les favoris.");
                        } else {
                            Ui.message(AddActivity.this, "Favoris réinitialisés",
                                    changed + (changed > 1 ? " recettes retirées des favoris."
                                            : " recette retirée des favoris."));
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetSort() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser le tri ?")
                .setMessage("L'accueil reprendra l'ordre par défaut : les plus récentes d'abord.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        getSharedPreferences("accueil", MODE_PRIVATE).edit().remove("tri").apply();
                        Toast.makeText(AddActivity.this, "Tri réinitialisé", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmForgetLast() {
        new AlertDialog.Builder(this)
                .setTitle("Oublier la dernière recette ouverte ?")
                .setMessage("Le lien « Reprendre » de l'accueil disparaîtra.")
                .setPositiveButton("Oublier", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        getSharedPreferences("accueil", MODE_PRIVATE).edit().remove("derniere").apply();
                        Toast.makeText(AddActivity.this, "Dernière recette oubliée", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void addResetLink(String label, final String prefsName, final String[] keys,
                              final String title, final String message) {
        TextView link = Ui.link(this, label);
        link.setTextColor(Ui.GREY);
        link.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmReset(prefsName, keys, title, message);
            }
        });
        content.addView(link, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
    }

    private void confirmReset(final String prefsName, final String[] keys, String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        SharedPreferences.Editor editor = getSharedPreferences(prefsName, MODE_PRIVATE).edit();
                        if (keys == null) {
                            editor.clear();
                        } else {
                            for (int i = 0; i < keys.length; i++) editor.remove(keys[i]);
                        }
                        editor.apply();
                        Toast.makeText(AddActivity.this, "Réinitialisé", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetDisplay(final TextView screen, final TextView columns) {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les réglages d'affichage ?")
                .setMessage("La taille du texte revient à Normal, l'écran allumé à oui et la grille à 2 colonnes en portrait.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        getSharedPreferences("accueil", MODE_PRIVATE).edit()
                                .putInt("texte", 1)
                                .putBoolean("ecran", true)
                                .putBoolean("colonnes3", false)
                                .apply();
                        screen.setText(screenText());
                        columns.setText(columnsText());
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private String appVersion() {
        try {
            String value = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return value == null ? "" : value;
        } catch (Exception e) {
            return "";
        }
    }

    private static String freeSpaceText() {
        try {
            File path = Environment.getExternalStorageDirectory();
            StatFs stat = new StatFs(path.getPath());
            long bytes = (long) stat.getAvailableBlocks() * (long) stat.getBlockSize();
            String value;
            if (bytes >= 1024L * 1024L * 1024L) {
                value = String.format(Locale.FRANCE, "%.1f Go", bytes / (1024.0 * 1024.0 * 1024.0));
            } else if (bytes >= 1024L * 1024L) {
                value = String.format(Locale.FRANCE, "%.1f Mo", bytes / (1024.0 * 1024.0));
            } else {
                value = (bytes / 1024L) + " Ko";
            }
            return "Espace libre : " + value;
        } catch (Exception e) {
            return "";
        }
    }

    private void showStats() {
        List<Recipe> all = Store.all(this);
        int favorites = 0;
        int photos = 0;
        int noPhoto = 0;
        int notes = 0;
        int videos = 0;
        int quick = 0;
        int ingTotal = 0;
        int stepTotal = 0;
        int stepsDone = 0;
        int noStep = 0;
        int noCreator = 0;
        int totalMinutes = 0;
        int timedCount = 0;
        int portionsCount = 0;
        SharedPreferences donePrefs = getSharedPreferences("etapesfaites", MODE_PRIVATE);
        ArrayList<String> creatorNames = new ArrayList<String>();
        String[] categories = {"Entrée", "Plat", "Dessert", "Boisson", "Autre"};
        int[] counts = new int[categories.length];
        int none = 0;
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.favorite) favorites++;
            if (r.photo != null && r.photo.length() > 0) photos++;
            else noPhoto++;
            if (r.note != null && r.note.trim().length() > 0) notes++;
            if (r.link != null && r.link.trim().length() > 0) videos++;
            int time = r.prepMinutes + r.cookMinutes;
            if (time > 0 && time <= 30) quick++;
            if (time > 0) {
                totalMinutes += time;
                timedCount++;
            }
            if (r.servings > 0) portionsCount++;
            int ing = 0;
            for (int j = 0; j < r.ingredients.size(); j++) {
                if (!r.ingredients.get(j).endsWith(":")) ing++;
            }
            ingTotal += ing;
            stepTotal += r.steps.size();
            if (r.steps.isEmpty()) noStep++;
            String doneRaw = donePrefs.getString(r.id, "");
            if (doneRaw.length() > 0) {
                try {
                    JSONArray doneArray = new JSONArray(doneRaw);
                    for (int m = 0; m < doneArray.length(); m++) {
                        String doneValue = doneArray.optString(m, "");
                        for (int n = 0; n < r.steps.size(); n++) {
                            if (r.steps.get(n).equals(doneValue)) {
                                stepsDone++;
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                }
            }
            String creator = r.creator == null ? "" : r.creator.trim();
            if (creator.length() == 0) noCreator++;
            if (creator.length() > 0) {
                boolean known = false;
                for (int j = 0; j < creatorNames.size(); j++) {
                    if (creatorNames.get(j).equalsIgnoreCase(creator)) {
                        known = true;
                        break;
                    }
                }
                if (!known) creatorNames.add(creator);
            }
            boolean found = false;
            for (int j = 0; j < categories.length; j++) {
                if (categories[j].equals(r.category)) {
                    counts[j]++;
                    found = true;
                    break;
                }
            }
            if (!found) none++;
        }
        StringBuilder text = new StringBuilder();
        text.append(all.size()).append(all.size() > 1 ? " recettes" : " recette").append("\n");
        text.append(favorites).append(favorites > 1 ? " favorites" : " favorite").append("\n");
        text.append(photos).append(photos > 1 ? " avec photo" : " avec photo").append("\n");
        text.append(noPhoto).append(" sans photo").append("\n");
        text.append(notes).append(" avec note").append("\n");
        text.append(videos).append(" avec lien vidéo").append("\n");
        int classified = all.size() - none;
        text.append(classified > 0 ? classified + " classées (avec catégorie)" : "Aucune classée").append("\n");
        text.append(quick).append(" rapides (30 min ou moins)").append("\n");
        text.append(noStep).append(" sans étape").append("\n");
        text.append(noCreator).append(" sans créateur").append("\n");
        text.append(creatorNames.size()).append(creatorNames.size() > 1 ? " créateurs" : " créateur").append("\n");
        if (stepsDone == 0) {
            text.append("Aucune étape faite").append("\n");
        } else {
            text.append(stepsDone).append(stepsDone > 1 ? " étapes faites" : " étape faite").append("\n");
        }
        text.append(portionsCount).append(" avec portions").append("\n");
        if (totalMinutes > 0) {
            text.append("Temps total : ").append(durationText(totalMinutes)).append("\n");
        }
        if (timedCount > 0) {
            int timeAvg = Math.round((float) totalMinutes / timedCount);
            text.append("Temps moyen : ").append(timeAvg).append(" min par recette").append("\n");
        }
        if (!all.isEmpty()) {
            int ingAvg = Math.round((float) ingTotal / all.size());
            int stepAvg = Math.round((float) stepTotal / all.size());
            text.append("Moyenne : ").append(ingAvg).append(ingAvg > 1 ? " ingrédients" : " ingrédient")
                    .append("  ·  ").append(stepAvg).append(stepAvg > 1 ? " étapes" : " étape")
                    .append(" par recette").append("\n");
        }
        for (int j = 0; j < categories.length; j++) {
            if (counts[j] > 0) text.append("\n").append(categories[j]).append(" : ").append(counts[j]);
        }
        if (none > 0) text.append("\nSans catégorie : ").append(none);
        Ui.message(this, "Statistiques", text.toString());
    }

    private static String durationText(int minutes) {
        if (minutes < 60) return minutes + " min";
        int hours = minutes / 60;
        int rest = minutes % 60;
        return hours + " h" + (rest > 0 ? " " + rest + " min" : "");
    }

    private void showHelp() {
        new AlertDialog.Builder(this)
                .setTitle("Aide")
                .setMessage("Depuis TikTok : copiez le lien d'une vidéo dans TikTok (Partager puis Copier le lien), touchez « Depuis TikTok », collez le lien puis « Importer ». La recette est remplie si la légende contient les ingrédients et les étapes.\n\n"
                        + "Coller un texte : copiez un texte qui contient la recette (par exemple un commentaire), touchez « Coller un texte », collez-le puis « Créer la recette ».\n\n"
                        + "Écrire à la main : remplissez vous-même le titre, les ingrédients et les étapes. Chaque ligne peut être déplacée, dupliquée ou supprimée avec les petits boutons à sa droite.\n\n"
                        + "Champs de la recette : dans l'écran de modification, « Créateur » note l'auteur de la recette (le @ du début est retiré), « Portions » le nombre de personnes, « Préparation » et « Cuisson » les durées en minutes, « Catégorie » classe la recette, et « Note » garde une astuce ou un souvenir. Tous sont facultatifs et enregistrés avec la recette.\n\n"
                        + "Dans l'accueil, un appui long sur une recette permet de la modifier, la classer, la partager, la supprimer ou de régler ses options. Pensez à sauvegarder vos recettes de temps en temps.\n\n"
                        + "Sauvegarde : l'écran « Sauvegarde de mes recettes » exporte vos recettes dans un fichier ZIP rangé dans Téléchargements, permet de vérifier une sauvegarde avant de l'importer et de supprimer les anciennes sauvegardes.\n\n"
                        + "Affichage : dans cet écran, « Taille du texte des recettes » règle la taille des ingrédients et des étapes (Petit, Normal, Grand, Très grand), « Garder l'écran allumé » empêche la tablette de s'éteindre pendant une recette, « Colonnes en portrait » choisit 2 ou 3 colonnes sur l'accueil, et « Réinitialiser les réglages d'affichage » remet ces trois réglages à leur valeur de départ.\n\n"
                        + "Accueil : le champ de recherche filtre les recettes sur le titre, le créateur, les ingrédients, les étapes, la note et la catégorie. Le bouton à côté change l'ordre de la grille (récentes, alphabétique, catégorie, créateur, temps, étapes, etc.). Les liens sous la recherche filtrent la grille : Favoris, Rapides (30 minutes ou moins), Photo, Note, Longues (plus d'une heure), Créateur, Catégorie et Récentes ; « Effacer » retire tous les filtres. Le lien « Reprendre » rouvre la dernière recette consultée et « Recette du jour » en ouvre une choisie selon la date.")
                .setPositiveButton("Fermer", null)
                .show();
    }

    private String columnsText() {
        boolean three = getSharedPreferences("accueil", MODE_PRIVATE).getBoolean("colonnes3", false);
        return "Colonnes en portrait : " + (three ? "3" : "2");
    }

    private String screenText() {
        boolean on = getSharedPreferences("accueil", MODE_PRIVATE).getBoolean("ecran", true);
        return "Garder l'écran allumé : " + (on ? "oui" : "non");
    }

    private String ringtoneText() {
        boolean on = getSharedPreferences("accueil", MODE_PRIVATE).getBoolean("sonnerie", false);
        return "Sonnerie du minuteur : " + (on ? "oui" : "non");
    }

    private void chooseTextSize() {
        final SharedPreferences prefs = getSharedPreferences("accueil", MODE_PRIVATE);
        int current = prefs.getInt("texte", 1);
        CharSequence[] labels = {"Petit", "Normal", "Grand", "Très grand"};
        new AlertDialog.Builder(this)
                .setTitle("Taille du texte des recettes")
                .setSingleChoiceItems(labels, current, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        prefs.edit().putInt("texte", which).apply();
                        d.dismiss();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private Button paste(final boolean append) {
        Button b = Ui.button(this, "Coller", false);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String s = Ui.clipboard(AddActivity.this);
                if (s.length() == 0) Ui.message(AddActivity.this, "Rien à coller", "Copiez d'abord le lien ou le texte.");
                else if (append && input.getText().length() > 0) input.append("\n" + s);
                else input.setText(s);
            }
        });
        return b;
    }

    private TextView clearLink(final EditText target) {
        TextView clear = Ui.link(this, "Effacer");
        clear.setTextColor(Ui.GREY);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                target.setText("");
                target.requestFocus();
            }
        });
        return clear;
    }

    private void showLink() {
        build("Depuis TikTok");
        content.addView(Ui.text(this, "Collez le lien de la vidéo.", 18, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        input = Ui.field(this, "https://vm.tiktok.com/...", false);
        content.addView(input, Ui.lp(this, Ui.MATCH, Ui.WRAP, 16));
        content.addView(clearLink(input), Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        content.addView(paste(false), Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        final Button go = Ui.button(this, "Importer", true);
        content.addView(go, Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        final ProgressBar wait = new ProgressBar(this);
        wait.setVisibility(View.GONE);
        content.addView(wait, Ui.lp(this, Ui.MATCH, Ui.WRAP, 20));
        final TextView status = Ui.text(this, "", 17, Ui.GREY);
        status.setGravity(Gravity.CENTER);
        content.addView(status, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));

        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String link = TikTok.extractLink(input.getText().toString());
                if (link == null) {
                    Ui.message(AddActivity.this, "Lien non reconnu",
                            "Dans TikTok : Partager, puis Copier le lien. Ensuite touchez Coller ici.");
                    return;
                }
                go.setEnabled(false);
                wait.setVisibility(View.VISIBLE);
                status.setText("Récupération en cours...");
                final int mine = ++request;
                new Thread() {
                    @Override
                    public void run() {
                        TikTok.Video found;
                        String picture = "";
                        try {
                            found = TikTok.fetch(getApplicationContext(), link);
                            picture = TikTok.downloadImage(getApplicationContext(), found.image);
                        } catch (Throwable t) {
                            found = new TikTok.Video();
                            found.link = link;
                            found.error = String.valueOf(t.getMessage());
                        }
                        final TikTok.Video video = found;
                        final String photo = picture;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (mine != request || isFinishing()) return;
                                go.setEnabled(true);
                                wait.setVisibility(View.GONE);
                                status.setText("");
                                imported(video, photo);
                            }
                        });
                    }
                }.start();
            }
        });
    }

    private void imported(TikTok.Video video, String photo) {
        final Recipe r = new Recipe();
        r.link = video.link;
        r.creator = video.creator;
        r.photo = photo;
        final boolean complete;
        if (video.ok) {
            RecipeParser.Result p = RecipeParser.parse(video.caption);
            r.title = p.title.length() > 0 ? p.title
                    : (r.creator.length() > 0 ? "Recette de " + r.creator : "Recette TikTok");
            r.ingredients.addAll(p.ingredients);
            r.steps.addAll(p.steps);
            complete = p.found;
        } else {
            complete = false;
        }
        if (complete) {
            openEdit(r, photo.length() == 0 ? "La photo n'a pas pu être récupérée : vous pouvez en choisir une." : "");
            return;
        }
        String title = video.ok ? "Pas de recette dans la légende" : "Récupération impossible";
        String message = video.ok
                ? "La légende de cette vidéo ne contient pas la recette. Vous pouvez coller le texte (par exemple un commentaire du créateur) ou la remplir à la main. La photo et le lien sont gardés."
                : "TikTok n'a pas répondu. Vérifiez le Wi-Fi ainsi que la date et l'heure de la tablette. Vous pouvez aussi coller le texte ou remplir à la main : le lien est gardé.\n\n(" + video.error + ")";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Coller le texte", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        fromTikTok = r;
                        show(TEXT);
                    }
                })
                .setNegativeButton("Remplir à la main", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        openEdit(r, "Complétez la recette ci-dessous.");
                    }
                })
                .setNeutralButton("Annuler", null)
                .show();
    }

    private void showText() {
        build("Coller un texte");
        content.addView(Ui.text(this, "Collez le message avec les ingrédients et les étapes.", 18, Ui.GREY),
                Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        content.addView(paste(true), Ui.lp(this, Ui.MATCH, Ui.WRAP, 16));
        final Button go = Ui.button(this, "Créer la recette", true);
        content.addView(go, Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        input = Ui.field(this, "Votre texte ici", true);
        input.setMinLines(10);
        content.addView(input, Ui.lp(this, Ui.MATCH, Ui.WRAP, 16));
        content.addView(clearLink(input), Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));

        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String text = input.getText().toString();
                if (text.trim().length() == 0) {
                    Ui.message(AddActivity.this, "Texte vide", "Collez d'abord le texte de la recette.");
                    return;
                }
                RecipeParser.Result p = RecipeParser.parse(text);
                Recipe r = fromTikTok == null ? new Recipe() : Recipe.fromString(fromTikTok.asString());
                if (p.title.length() > 0) r.title = p.title;
                r.ingredients.clear();
                r.ingredients.addAll(p.ingredients);
                r.steps.clear();
                r.steps.addAll(p.steps);
                openEdit(r, p.found ? "" : "Je n'ai pas bien reconnu la recette dans ce texte : vérifiez tout.");
            }
        });
    }

    private void openEdit(Recipe r, String message) {
        startActivityForResult(new Intent(this, EditActivity.class)
                .putExtra("draft", r.asString())
                .putExtra("message", message), EDIT);
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        if (code == EDIT && result == RESULT_OK) finish();
    }
}
