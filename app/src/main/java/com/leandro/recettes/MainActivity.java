package com.leandro.recettes;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity implements RecipeView.Listener {
    private static final float TILE_SP = 17;
    private static final String PREFS = "accueil";
    private static final String NO_CATEGORY = "Sans catégorie";
    private static final String NO_CREATOR = "Sans créateur";
    private static final String[] CATEGORIES = {"Entrée", "Plat", "Dessert", "Boisson", "Autre"};

    private final ArrayList<Recipe> recipes = new ArrayList<Recipe>();
    private final ArrayList<Recipe> shown = new ArrayList<Recipe>();
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private FrameLayout root;
    private GridView grid;
    private TextView empty;
    private EditText search;
    private TextView sortLabel;
    private TextView favoritesLabel;
    private TextView countLabel;
    private TextView categoryFilterLabel;
    private TextView clearFiltersLabel;
    private String categoryFilter = "";
    private TextView creatorFilterLabel;
    private String creatorFilter = "";
    private TextView resumeLabel;
    private String lastRandomId = "";
    private int sortMode;
    private boolean favoritesOnly;
    private boolean quickOnly;
    private TextView quickLabel;
    private boolean longOnly;
    private TextView longLabel;
    private boolean noPhotoOnly;
    private TextView noPhotoLabel;
    private boolean photoOnly;
    private TextView photoLabel;
    private boolean noteOnly;
    private TextView noteLabel;
    private boolean recentOnly;
    private TextView recentLabel;
    private boolean doneOnly;
    private TextView doneLabel;
    private boolean noStepOnly;
    private TextView noStepLabel;
    private TextView undoLabel;
    private Recipe lastDeleted;
    private Adapter adapter;
    private RecipeView detail;
    private boolean animating;

    /** Demande l'acces au stockage sur les Android recents (necessaire pour les sauvegardes). */
    private void askStorage() {
        if (Build.VERSION.SDK_INT < 23) return;
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE}, 120);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        askStorage();
        sortMode = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("tri", 0);
        favoritesOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("favoris", false);
        quickOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("rapides", false);
        longOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("longues", false);
        noPhotoOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("sansphoto", false);
        recentOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("recentes", false);
        doneOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("faites", false);
        noStepOnly = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("sansetape", false);
        categoryFilter = getSharedPreferences(PREFS, MODE_PRIVATE).getString("catfilter", "");
        creatorFilter = getSharedPreferences(PREFS, MODE_PRIVATE).getString("crefiltre", "");
        root = new FrameLayout(this);

        grid = new GridView(this);
        grid.setNumColumns(columns());
        grid.setHorizontalSpacing(Ui.dp(this, 24));
        grid.setVerticalSpacing(Ui.dp(this, 26));
        grid.setPadding(Ui.dp(this, 28), Ui.dp(this, 246), Ui.dp(this, 28), Ui.dp(this, 100));
        grid.setClipToPadding(false);
        grid.setSelector(new ColorDrawable(0));
        grid.setVerticalScrollBarEnabled(false);
        adapter = new Adapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (animating || detail != null) return;
                Recipe r = shown.get(position);
                if (r.openDirect && r.link.length() > 0) {
                    rememberOpened(r);
                    TikTok.open(MainActivity.this, r.link);
                }
                else openRecipe((Tile) view, r);
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (!animating && detail == null) menu(shown.get(position));
                return true;
            }
        });
        root.addView(grid, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));

        empty = Ui.text(this, "Touchez + pour ajouter une recette", 18, Ui.GREY);
        root.addView(empty, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));

        TextView add = Ui.text(this, "+", 30, 0xFF555555);
        add.setGravity(Gravity.CENTER);
        add.setIncludeFontPadding(false);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0xF5FFFFFF);
        circle.setStroke(Ui.dp(this, 1), 0xFFCCCCCC);
        add.setBackground(circle);
        add.setContentDescription("Ajouter une recette");
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (detail == null) startActivity(new Intent(MainActivity.this, AddActivity.class));
            }
        });
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60),
                Gravity.BOTTOM | Gravity.RIGHT);
        p.setMargins(0, 0, Ui.dp(this, 24), Ui.dp(this, 24));
        root.addView(add, p);

        LinearLayout top = Ui.column(this);
        top.setBackgroundColor(Ui.WHITE);
        top.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 6));
        LinearLayout searchRow = Ui.row(this);
        search = Ui.field(this, "Rechercher une recette", false);
        search.setSingleLine(true);
        search.setText(getSharedPreferences(PREFS, MODE_PRIVATE).getString("recherche", ""));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("recherche", s.toString()).apply();
                applyFilter();
            }
        });
        searchRow.addView(search, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        TextView clear = Ui.link(this, "×");
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                search.setText("");
            }
        });
        searchRow.addView(clear);
        top.addView(searchRow, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));

        LinearLayout controls = Ui.row(this);
        sortLabel = Ui.link(this, sortText());
        sortLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sortMode = (sortMode + 1) % 13;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("tri", sortMode).apply();
                sortLabel.setText(sortText());
                applyFilter();
            }
        });
        controls.addView(sortLabel, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        favoritesLabel = Ui.link(this, favoritesText());
        favoritesLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                favoritesOnly = !favoritesOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("favoris", favoritesOnly).apply();
                favoritesLabel.setText(favoritesText());
                applyFilter();
            }
        });
        controls.addView(favoritesLabel, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        TextView random = Ui.link(this, "Au hasard");
        random.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openRandom();
            }
        });
        controls.addView(random, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        top.addView(controls, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));

        LinearLayout statusRow = Ui.row(this);
        countLabel = Ui.text(this, "", 15, Ui.GREY);
        statusRow.addView(countLabel, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        clearFiltersLabel = Ui.link(this, "Effacer");
        clearFiltersLabel.setTextSize(15);
        clearFiltersLabel.setTextColor(Ui.GREY);
        clearFiltersLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        clearFiltersLabel.setVisibility(View.GONE);
        clearFiltersLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                clearFilters();
            }
        });
        statusRow.addView(clearFiltersLabel);
        categoryFilterLabel = Ui.link(this, categoryFilterText());
        categoryFilterLabel.setTextSize(15);
        categoryFilterLabel.setTextColor(Ui.GREY);
        categoryFilterLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        categoryFilterLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cycleCategoryFilter();
            }
        });
        statusRow.addView(categoryFilterLabel);
        creatorFilterLabel = Ui.link(this, creatorFilterText());
        creatorFilterLabel.setTextSize(15);
        creatorFilterLabel.setTextColor(Ui.GREY);
        creatorFilterLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        creatorFilterLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cycleCreatorFilter();
            }
        });
        statusRow.addView(creatorFilterLabel);
        top.addView(statusRow, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        LinearLayout extraRow = Ui.row(this);
        TextView daily = Ui.link(this, "Recette du jour");
        daily.setTextSize(15);
        daily.setTextColor(Ui.GREY);
        daily.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        daily.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openDaily();
            }
        });
        extraRow.addView(daily);
        quickLabel = Ui.link(this, quickText());
        quickLabel.setTextSize(15);
        quickLabel.setTextColor(Ui.GREY);
        quickLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        quickLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                quickOnly = !quickOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("rapides", quickOnly).apply();
                quickLabel.setText(quickText());
                applyFilter();
            }
        });
        extraRow.addView(quickLabel);
        photoLabel = Ui.link(this, photoText());
        photoLabel.setTextSize(15);
        photoLabel.setTextColor(Ui.GREY);
        photoLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        photoLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                photoOnly = !photoOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("photo", photoOnly).apply();
                photoLabel.setText(photoText());
                applyFilter();
            }
        });
        extraRow.addView(photoLabel);
        noteLabel = Ui.link(this, noteText());
        noteLabel.setTextSize(15);
        noteLabel.setTextColor(Ui.GREY);
        noteLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        noteLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                noteOnly = !noteOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("note", noteOnly).apply();
                noteLabel.setText(noteText());
                applyFilter();
            }
        });
        extraRow.addView(noteLabel);
        recentLabel = Ui.link(this, recentText());
        recentLabel.setTextSize(15);
        recentLabel.setTextColor(Ui.GREY);
        recentLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        recentLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                recentOnly = !recentOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("recentes", recentOnly).apply();
                recentLabel.setText(recentText());
                applyFilter();
            }
        });
        extraRow.addView(recentLabel);
        longLabel = Ui.link(this, longText());
        longLabel.setTextSize(15);
        longLabel.setTextColor(Ui.GREY);
        longLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        longLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                longOnly = !longOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("longues", longOnly).apply();
                longLabel.setText(longText());
                applyFilter();
            }
        });
        extraRow.addView(longLabel);
        noPhotoLabel = Ui.link(this, noPhotoText());
        noPhotoLabel.setTextSize(15);
        noPhotoLabel.setTextColor(Ui.GREY);
        noPhotoLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        noPhotoLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                noPhotoOnly = !noPhotoOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("sansphoto", noPhotoOnly).apply();
                noPhotoLabel.setText(noPhotoText());
                applyFilter();
            }
        });
        extraRow.addView(noPhotoLabel);
        doneLabel = Ui.link(this, doneText());
        doneLabel.setTextSize(15);
        doneLabel.setTextColor(Ui.GREY);
        doneLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        doneLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                doneOnly = !doneOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("faites", doneOnly).apply();
                doneLabel.setText(doneText());
                applyFilter();
            }
        });
        extraRow.addView(doneLabel);
        noStepLabel = Ui.link(this, noStepText());
        noStepLabel.setTextSize(15);
        noStepLabel.setTextColor(Ui.GREY);
        noStepLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        noStepLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                noStepOnly = !noStepOnly;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("sansetape", noStepOnly).apply();
                noStepLabel.setText(noStepText());
                applyFilter();
            }
        });
        extraRow.addView(noStepLabel);
        undoLabel = Ui.link(this, "Annuler la suppression");
        undoLabel.setTextSize(14);
        undoLabel.setTextColor(Ui.INK);
        undoLabel.setSingleLine(true);
        undoLabel.setEllipsize(TextUtils.TruncateAt.END);
        undoLabel.setVisibility(View.GONE);
        undoLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                undoDelete();
            }
        });
        extraRow.addView(undoLabel, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        top.addView(extraRow, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        LinearLayout listRow = Ui.row(this);
        resumeLabel = Ui.link(this, "");
        resumeLabel.setTextSize(14);
        resumeLabel.setTextColor(Ui.INK);
        resumeLabel.setSingleLine(true);
        resumeLabel.setEllipsize(TextUtils.TruncateAt.END);
        resumeLabel.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        resumeLabel.setVisibility(View.GONE);
        resumeLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openResume();
            }
        });
        listRow.addView(resumeLabel, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        TextView shareListLabel = Ui.link(this, "Partager la liste");
        shareListLabel.setTextSize(14);
        shareListLabel.setTextColor(Ui.GREY);
        shareListLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        shareListLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                shareList();
            }
        });
        listRow.addView(shareListLabel);
        TextView copyListLabel = Ui.link(this, "Copier la liste");
        copyListLabel.setTextSize(14);
        copyListLabel.setTextColor(Ui.GREY);
        copyListLabel.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        copyListLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyList();
            }
        });
        listRow.addView(copyListLabel);
        top.addView(listRow, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(top, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.TOP));

        setContentView(root);
        root.setFocusableInTouchMode(true);
        root.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        Images.cleanup(this, Store.all(this));
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        sortMode = prefs.getInt("tri", 0);
        favoritesOnly = prefs.getBoolean("favoris", false);
        quickOnly = prefs.getBoolean("rapides", false);
        longOnly = prefs.getBoolean("longues", false);
        noPhotoOnly = prefs.getBoolean("sansphoto", false);
        photoOnly = prefs.getBoolean("photo", false);
        noteOnly = prefs.getBoolean("note", false);
        recentOnly = prefs.getBoolean("recentes", false);
        doneOnly = prefs.getBoolean("faites", false);
        noStepOnly = prefs.getBoolean("sansetape", false);
        categoryFilter = prefs.getString("catfilter", "");
        creatorFilter = prefs.getString("crefiltre", "");
        String savedSearch = prefs.getString("recherche", "");
        if (search != null && !search.getText().toString().equals(savedSearch)) search.setText(savedSearch);
        int cols = columns();
        if (grid != null && grid.getNumColumns() != cols) grid.setNumColumns(cols);
        reload();
    }

    @Override
    protected void onDestroy() {
        loader.shutdown();
        super.onDestroy();
    }

    private void reload() {
        recipes.clear();
        recipes.addAll(Store.all(this));
        applyFilter();
    }

    private String sortText() {
        if (sortMode == 1) return "Tri : A à Z";
        if (sortMode == 2) return "Tri : Z à A";
        if (sortMode == 3) return "Tri : catégorie";
        if (sortMode == 4) return "Tri : modifiées";
        if (sortMode == 5) return "Tri : rapides";
        if (sortMode == 6) return "Tri : créateur";
        if (sortMode == 7) return "Tri : plus longues";
        if (sortMode == 8) return "Tri : ingrédients";
        if (sortMode == 9) return "Tri : anciennes";
        if (sortMode == 10) return "Tri : étapes";
        if (sortMode == 11) return "Tri : moins d'étapes";
        if (sortMode == 12) return "Tri : anciennes modifications";
        return "Tri : récentes";
    }

    private String categoryFilterText() {
        if (categoryFilter.length() == 0) return "Catégorie : toutes";
        int count = 0;
        for (int i = 0; i < recipes.size(); i++) {
            String cat = recipes.get(i).category;
            if (NO_CATEGORY.equals(categoryFilter)) {
                if (cat == null || cat.length() == 0) count++;
            } else if (categoryFilter.equals(cat)) {
                count++;
            }
        }
        return "Catégorie : " + categoryFilter + " (" + count + ")";
    }

    private boolean hasUncategorized() {
        for (int i = 0; i < recipes.size(); i++) {
            String cat = recipes.get(i).category;
            if (cat == null || cat.length() == 0) return true;
        }
        return false;
    }

    private boolean categoryFilterAvailable() {
        if (categoryFilter.length() == 0) return true;
        if (NO_CATEGORY.equals(categoryFilter)) return hasUncategorized();
        for (int i = 0; i < recipes.size(); i++) {
            if (categoryFilter.equals(recipes.get(i).category)) return true;
        }
        return false;
    }

    private ArrayList<String> categoryOptions() {
        ArrayList<String> options = new ArrayList<String>();
        for (int i = 0; i < CATEGORIES.length; i++) {
            for (int j = 0; j < recipes.size(); j++) {
                if (CATEGORIES[i].equals(recipes.get(j).category)) {
                    options.add(CATEGORIES[i]);
                    break;
                }
            }
        }
        if (hasUncategorized()) options.add(NO_CATEGORY);
        return options;
    }

    private void saveCategoryFilter() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("catfilter", categoryFilter).apply();
    }

    private String creatorOf(Recipe r) {
        return r.creator == null ? "" : r.creator.trim();
    }

    private boolean hasNoCreator() {
        for (int i = 0; i < recipes.size(); i++) {
            if (creatorOf(recipes.get(i)).length() == 0) return true;
        }
        return false;
    }

    private ArrayList<String> creatorOptions() {
        ArrayList<String> options = new ArrayList<String>();
        for (int i = 0; i < recipes.size(); i++) {
            String c = creatorOf(recipes.get(i));
            if (c.length() == 0) continue;
            boolean found = false;
            for (int j = 0; j < options.size(); j++) {
                if (options.get(j).equalsIgnoreCase(c)) {
                    found = true;
                    break;
                }
            }
            if (!found) options.add(c);
        }
        if (hasNoCreator()) options.add(NO_CREATOR);
        return options;
    }

    private boolean creatorFilterAvailable() {
        if (creatorFilter.length() == 0) return true;
        if (NO_CREATOR.equals(creatorFilter)) return hasNoCreator();
        for (int i = 0; i < recipes.size(); i++) {
            if (creatorOf(recipes.get(i)).equalsIgnoreCase(creatorFilter)) return true;
        }
        return false;
    }

    private String creatorFilterText() {
        if (creatorFilter.length() == 0) return "Créateur : tous";
        int count = 0;
        for (int i = 0; i < recipes.size(); i++) {
            String c = creatorOf(recipes.get(i));
            if (NO_CREATOR.equals(creatorFilter)) {
                if (c.length() == 0) count++;
            } else if (c.equalsIgnoreCase(creatorFilter)) {
                count++;
            }
        }
        return "Créateur : " + creatorFilter + " (" + count + ")";
    }

    private void saveCreatorFilter() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("crefiltre", creatorFilter).apply();
    }

    private void clearFilters() {
        if (search != null) search.setText("");
        favoritesOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("favoris", false).apply();
        if (favoritesLabel != null) favoritesLabel.setText(favoritesText());
        quickOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("rapides", false).apply();
        if (quickLabel != null) quickLabel.setText(quickText());
        longOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("longues", false).apply();
        if (longLabel != null) longLabel.setText(longText());
        noPhotoOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("sansphoto", false).apply();
        if (noPhotoLabel != null) noPhotoLabel.setText(noPhotoText());
        photoOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("photo", false).apply();
        if (photoLabel != null) photoLabel.setText(photoText());
        noteOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("note", false).apply();
        if (noteLabel != null) noteLabel.setText(noteText());
        recentOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("recentes", false).apply();
        if (recentLabel != null) recentLabel.setText(recentText());
        doneOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("faites", false).apply();
        if (doneLabel != null) doneLabel.setText(doneText());
        noStepOnly = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("sansetape", false).apply();
        if (noStepLabel != null) noStepLabel.setText(noStepText());
        categoryFilter = "";
        saveCategoryFilter();
        if (categoryFilterLabel != null) categoryFilterLabel.setText(categoryFilterText());
        creatorFilter = "";
        saveCreatorFilter();
        if (creatorFilterLabel != null) creatorFilterLabel.setText(creatorFilterText());
        applyFilter();
    }

    private void cycleCategoryFilter() {
        ArrayList<String> options = categoryOptions();
        if (options.isEmpty()) {
            categoryFilter = "";
        } else if (categoryFilter.length() == 0) {
            categoryFilter = options.get(0);
        } else {
            int index = options.indexOf(categoryFilter);
            categoryFilter = index < 0 || index + 1 >= options.size() ? "" : options.get(index + 1);
        }
        saveCategoryFilter();
        categoryFilterLabel.setText(categoryFilterText());
        applyFilter();
    }

    private void cycleCreatorFilter() {
        ArrayList<String> options = creatorOptions();
        if (options.isEmpty()) {
            creatorFilter = "";
        } else if (creatorFilter.length() == 0) {
            creatorFilter = options.get(0);
        } else {
            int index = -1;
            for (int i = 0; i < options.size(); i++) {
                if (options.get(i).equalsIgnoreCase(creatorFilter)) {
                    index = i;
                    break;
                }
            }
            creatorFilter = index < 0 || index + 1 >= options.size() ? "" : options.get(index + 1);
        }
        saveCreatorFilter();
        if (creatorFilterLabel != null) creatorFilterLabel.setText(creatorFilterText());
        applyFilter();
    }

    private void rememberOpened(Recipe r) {
        if (r == null || r.id == null || r.id.length() == 0) return;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("derniere", r.id).apply();
    }

    private void updateResumeLabel() {
        if (resumeLabel == null) return;
        String id = getSharedPreferences(PREFS, MODE_PRIVATE).getString("derniere", "");
        if (id.length() == 0) {
            resumeLabel.setVisibility(View.GONE);
            return;
        }
        for (int i = 0; i < recipes.size(); i++) {
            Recipe r = recipes.get(i);
            if (id.equals(r.id)) {
                String title = r.title.length() > 20 ? r.title.substring(0, 20) + "…" : r.title;
                resumeLabel.setText("Reprendre : " + title);
                resumeLabel.setVisibility(View.VISIBLE);
                return;
            }
        }
        resumeLabel.setVisibility(View.GONE);
    }

    private void openResume() {
        if (animating || detail != null) return;
        String id = getSharedPreferences(PREFS, MODE_PRIVATE).getString("derniere", "");
        if (id.length() == 0) return;
        for (int i = 0; i < recipes.size(); i++) {
            if (id.equals(recipes.get(i).id)) {
                openPlain(recipes.get(i));
                return;
            }
        }
        updateResumeLabel();
    }

    private String shownListText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < shown.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(i + 1).append(". ").append(shown.get(i).title);
        }
        return sb.toString();
    }

    private void shareList() {
        if (shown.isEmpty()) {
            Ui.message(this, "Aucune recette", "Ajoutez une recette ou modifiez les filtres.");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Mes recettes");
        send.putExtra(Intent.EXTRA_TEXT, shownListText());
        try {
            startActivity(Intent.createChooser(send, "Partager la liste"));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void copyList() {
        if (shown.isEmpty()) {
            Ui.message(this, "Aucune recette", "Ajoutez une recette ou modifiez les filtres.");
            return;
        }
        Ui.copy(this, shownListText());
        Toast.makeText(this, "Liste copiée", Toast.LENGTH_SHORT).show();
    }

    private String favoritesText() {
        int count = 0;
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).favorite) count++;
        }
        return "Favoris (" + count + ") : " + (favoritesOnly ? "oui" : "non");
    }

    private void openRandom() {
        if (animating || detail != null) return;
        if (shown.isEmpty()) {
            Ui.message(this, "Aucune recette", "Ajoutez une recette ou modifiez les filtres.");
            return;
        }
        ArrayList<Recipe> choices = new ArrayList<Recipe>();
        for (int i = 0; i < shown.size(); i++) {
            if (shown.size() > 1 && shown.get(i).id.equals(lastRandomId)) continue;
            choices.add(shown.get(i));
        }
        if (choices.isEmpty()) choices.addAll(shown);
        Recipe r = choices.get((int) (Math.random() * choices.size()));
        lastRandomId = r.id;
        rememberOpened(r);
        if (r.openDirect && r.link.length() > 0) {
            TikTok.open(this, r.link);
            return;
        }
        if (keepScreenOn()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        RecipeView view = new RecipeView(this, r, landscape(), this);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private String quickText() {
        return quickOnly ? "Rapides : oui" : "Rapides : non";
    }

    private String longText() {
        return longOnly ? "Longues : oui" : "Longues : non";
    }

    private String noPhotoText() {
        return noPhotoOnly ? "Sans photo : oui" : "Sans photo : non";
    }

    private String photoText() {
        return photoOnly ? "Photo : oui" : "Photo : non";
    }

    private String recentText() {
        return recentOnly ? "Récentes : oui" : "Récentes : non";
    }

    private String noteText() {
        return noteOnly ? "Note : oui" : "Note : non";
    }

    private String doneText() {
        return doneOnly ? "Étapes faites : oui" : "Étapes faites : non";
    }

    private String noStepText() {
        return noStepOnly ? "Sans étape : oui" : "Sans étape : non";
    }

    private static int totalTime(Recipe r) {
        return r.prepMinutes + r.cookMinutes;
    }

    private static int ingredientCount(Recipe r) {
        int count = 0;
        for (int i = 0; i < r.ingredients.size(); i++) {
            if (!r.ingredients.get(i).endsWith(":")) count++;
        }
        return count;
    }

    private SharedPreferences checkedPrefs() {
        return getSharedPreferences("coches", MODE_PRIVATE);
    }

    private ArrayList<String> checkedTexts(Recipe r) {
        ArrayList<String> out = new ArrayList<String>();
        String raw = checkedPrefs().getString(r.id, "");
        if (raw.length() == 0) return out;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                String value = a.optString(i, "");
                if (value.length() > 0) out.add(value);
            }
        } catch (Exception e) {
            out.clear();
        }
        return out;
    }

    private void resetChecked(Recipe r) {
        checkedPrefs().edit().remove(r.id).apply();
        Toast.makeText(this, "Coches effacées", Toast.LENGTH_SHORT).show();
    }

    private void copyRemainingIngredients(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (checkedList.contains(s)) continue;
            text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Toast.makeText(this, "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Ingrédients restants copiés", Toast.LENGTH_SHORT).show();
    }

    private void shareTitle(Recipe r) {
        shareText(r.title, "Partager le titre");
    }

    private void shareRemainingIngredients(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (checkedList.contains(s)) continue;
            text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Toast.makeText(this, "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager les ingrédients restants");
    }

    private void copyCheckedIngredients(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (!checkedList.contains(s)) continue;
            text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Toast.makeText(this, "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Ingrédients cochés copiés", Toast.LENGTH_SHORT).show();
    }

    private void countIngredientsFromGrid(Recipe r) {
        int total = 0;
        int sections = 0;
        for (int i = 0; i < r.ingredients.size(); i++) {
            if (r.ingredients.get(i).endsWith(":")) sections++;
            else total++;
        }
        if (total == 0) {
            Ui.message(this, "Ingrédients", "Cette recette n'a aucun ingrédient.");
            return;
        }
        String message = total + (total > 1 ? " ingrédients" : " ingrédient");
        if (sections > 0) message += " dans " + sections + (sections > 1 ? " sections." : " section.");
        else message += ".";
        Ui.message(this, "Ingrédients", message);
    }

    private void countStepsFromGrid(Recipe r) {
        int total = r.steps.size();
        if (total == 0) {
            Ui.message(this, "Étapes", "Cette recette n'a aucune étape.");
            return;
        }
        int done = countDoneSteps(r);
        String message = total + (total > 1 ? " étapes" : " étape");
        if (done > 0) message += " dont " + done + (done > 1 ? " faites." : " faite.");
        else message += ".";
        Ui.message(this, "Étapes", message);
    }

    private void countCheckedIngredientsFromGrid(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        int total = 0;
        int checkedCount = 0;
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            total++;
            if (checkedList.contains(s)) checkedCount++;
        }
        if (total == 0) {
            Ui.message(this, "Ingrédients cochés", "Cette recette n'a aucun ingrédient.");
            return;
        }
        if (checkedCount == 0) {
            Ui.message(this, "Ingrédients cochés", "Aucun ingrédient coché sur " + total + ".");
            return;
        }
        int remaining = total - checkedCount;
        String message = checkedCount + (checkedCount > 1 ? " ingrédients cochés" : " ingrédient coché")
                + " sur " + total;
        if (remaining > 0) message += ", " + remaining + (remaining > 1 ? " restants." : " restant.");
        else message += ", tous les ingrédients sont cochés.";
        Ui.message(this, "Ingrédients cochés", message);
    }

    private void countWordsFromGrid(Recipe r) {
        int titleWords = wordCount(r.title);
        int ingredientWords = 0;
        for (int i = 0; i < r.ingredients.size(); i++) {
            ingredientWords += wordCount(r.ingredients.get(i));
        }
        int stepWords = 0;
        for (int i = 0; i < r.steps.size(); i++) {
            stepWords += wordCount(r.steps.get(i));
        }
        int noteWords = wordCount(r.note);
        int total = titleWords + ingredientWords + stepWords + noteWords;
        if (total == 0) {
            Ui.message(this, "Mots de la recette", "Cette recette n'a aucun mot.");
            return;
        }
        StringBuilder text = new StringBuilder();
        text.append(total).append(total > 1 ? " mots en tout" : " mot en tout").append(" :\n");
        text.append("Titre : ").append(titleWords).append("\n");
        text.append("Ingrédients : ").append(ingredientWords).append("\n");
        text.append("Étapes : ").append(stepWords);
        if (noteWords > 0) text.append("\nNote : ").append(noteWords);
        Ui.message(this, "Mots de la recette", text.toString());
    }

    private static int wordCount(String s) {
        if (s == null) return 0;
        String trimmed = s.trim();
        if (trimmed.length() == 0) return 0;
        return trimmed.split("\\s+").length;
    }

    private void viewIngredientSections(Recipe r) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (!s.endsWith(":")) continue;
            if (text.length() > 0) text.append("\n");
            text.append(s);
        }
        if (text.length() == 0) {
            Ui.message(this, "Sections d'ingrédients", "Cette recette n'a aucune section d'ingrédients.");
            return;
        }
        Ui.message(this, "Sections d'ingrédients", text.toString());
    }

    private void copyIngredientSections(Recipe r) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (!s.endsWith(":")) continue;
            text.append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Sections d'ingrédients", "Cette recette n'a aucune section d'ingrédients.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Sections copiées", Toast.LENGTH_SHORT).show();
    }

    private void checkAllIngredients(Recipe r) {
        JSONArray a = new JSONArray();
        int count = 0;
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            a.put(s);
            count++;
        }
        if (count == 0) {
            Ui.message(this, "Ingrédients", "Cette recette n'a aucun ingrédient.");
            return;
        }
        checkedPrefs().edit().putString(r.id, a.toString()).apply();
        Toast.makeText(this, "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
    }

    private void countNoteWordsFromGrid(Recipe r) {
        int words = wordCount(r.note);
        if (words == 0) {
            Ui.message(this, "Note", "Cette recette n'a pas de note.");
            return;
        }
        Ui.message(this, "Mots de la note", "La note contient " + words + (words > 1 ? " mots." : " mot."));
    }

    private void countNoteCharactersFromGrid(Recipe r) {
        String note = r.note == null ? "" : r.note.trim();
        if (note.length() == 0) {
            Ui.message(this, "Note", "Cette recette n'a pas de note.");
            return;
        }
        int lines = note.split("\\r?\\n", -1).length;
        Ui.message(this, "Caractères de la note", "La note contient " + note.length()
                + (note.length() > 1 ? " caractères" : " caractère") + " sur " + lines
                + (lines > 1 ? " lignes." : " ligne."));
    }

    private String detailsLine(Recipe r) {
        StringBuilder details = new StringBuilder();
        if (r.servings > 0) {
            details.append("Pour ").append(r.servings).append(r.servings > 1 ? " personnes" : " personne");
        }
        if (r.prepMinutes > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Préparation : ").append(r.prepMinutes).append(" min");
        }
        if (r.cookMinutes > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Cuisson : ").append(r.cookMinutes).append(" min");
        }
        if (r.category != null && r.category.length() > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Catégorie : ").append(r.category);
        }
        return details.toString();
    }

    private void viewDetailsFromGrid(Recipe r) {
        String details = detailsLine(r);
        if (details.length() == 0) {
            Ui.message(this, "Aucun détail", "Cette recette n'a aucun détail renseigné.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Détails")
                .setMessage(details)
                .setPositiveButton("Fermer", null)
                .show();
    }

    private void copyDetailsFromGrid(Recipe r) {
        String details = detailsLine(r);
        if (details.length() == 0) {
            Ui.message(this, "Aucun détail", "Cette recette n'a aucun détail renseigné.");
            return;
        }
        Ui.copy(this, details);
        Toast.makeText(this, "Détails copiés", Toast.LENGTH_SHORT).show();
    }

    private void shareDetailsFromGrid(Recipe r) {
        String details = detailsLine(r);
        if (details.length() == 0) {
            Ui.message(this, "Aucun détail", "Cette recette n'a aucun détail renseigné.");
            return;
        }
        shareText(r.title + "\n\n" + details, "Partager les détails");
    }

    private void countTitleCharactersFromGrid(Recipe r) {
        String title = r.title == null ? "" : r.title.trim();
        if (title.length() == 0) {
            Ui.message(this, "Titre", "Cette recette n'a pas de titre.");
            return;
        }
        Ui.message(this, "Caractères du titre", "Le titre contient " + title.length()
                + (title.length() > 1 ? " caractères." : " caractère."));
    }

    private String shoppingListText(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (checkedList.contains(s)) continue;
            text.append("- ").append(s).append("\n");
        }
        String steps = remainingStepsList(r);
        if (steps.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Étapes :\n").append(steps).append("\n");
        }
        return text.toString().trim();
    }

    private void copyShoppingListFromGrid(Recipe r) {
        String value = shoppingListText(r);
        if (value.length() == 0) {
            Ui.message(this, "Liste de courses", "Tout est coché et toutes les étapes sont faites.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Liste de courses copiée", Toast.LENGTH_SHORT).show();
    }

    private void shareShoppingListFromGrid(Recipe r) {
        String value = shoppingListText(r);
        if (value.length() == 0) {
            Ui.message(this, "Liste de courses", "Tout est coché et toutes les étapes sont faites.");
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager la liste de courses");
    }

    private void viewDoneStepsFromGrid(Recipe r) {
        String value = doneStepsList(r);
        if (value.length() == 0) {
            Ui.message(this, "Étapes faites", "Aucune étape faite pour cette recette.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes faites")
                .setMessage(value)
                .setPositiveButton("Fermer", null)
                .show();
    }

    private void viewRemainingStepsFromGrid(Recipe r) {
        String value = remainingStepsList(r);
        if (value.length() == 0) {
            Ui.message(this, "Étapes restantes", "Toutes les étapes sont faites.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes restantes")
                .setMessage(value)
                .setPositiveButton("Fermer", null)
                .show();
    }

    private void shareCheckedIngredients(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (!checkedList.contains(s)) continue;
            text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Toast.makeText(this, "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager les ingrédients cochés");
    }

    private void viewCheckedIngredients(Recipe r) {
        ArrayList<String> checkedList = checkedTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (!checkedList.contains(s)) continue;
            text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Ingrédients cochés", "Aucun ingrédient coché.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients cochés")
                .setMessage(value)
                .setPositiveButton("Fermer", null)
                .show();
    }

    private boolean hasDoneSteps(Recipe r) {
        return !doneStepTexts(r).isEmpty();
    }

    private ArrayList<String> doneStepTexts(Recipe r) {
        ArrayList<String> out = new ArrayList<String>();
        String raw = getSharedPreferences("etapesfaites", MODE_PRIVATE).getString(r.id, "");
        if (raw.length() == 0) return out;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                String value = a.optString(i, "");
                if (value.length() > 0) out.add(value);
            }
        } catch (Exception e) {
            out.clear();
        }
        return out;
    }

    private int countDoneSteps(Recipe r) {
        ArrayList<String> done = doneStepTexts(r);
        int count = 0;
        for (int i = 0; i < r.steps.size(); i++) {
            if (done.contains(r.steps.get(i))) count++;
        }
        return count;
    }

    private String doneStepsList(Recipe r) {
        ArrayList<String> done = doneStepTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.steps.size(); i++) {
            if (!done.contains(r.steps.get(i))) continue;
            if (text.length() > 0) text.append("\n");
            text.append(i + 1).append(". ").append(r.steps.get(i));
        }
        return text.toString();
    }

    private String remainingStepsList(Recipe r) {
        ArrayList<String> done = doneStepTexts(r);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.steps.size(); i++) {
            if (done.contains(r.steps.get(i))) continue;
            if (text.length() > 0) text.append("\n");
            text.append(i + 1).append(". ").append(r.steps.get(i));
        }
        return text.toString();
    }

    private void copyRemainingStepsFromGrid(Recipe r) {
        String value = remainingStepsList(r);
        if (value.length() == 0) {
            Toast.makeText(this, "Toutes les étapes sont faites", Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Étapes restantes copiées", Toast.LENGTH_SHORT).show();
    }

    private void shareRemainingStepsFromGrid(Recipe r) {
        String value = remainingStepsList(r);
        if (value.length() == 0) {
            Toast.makeText(this, "Toutes les étapes sont faites", Toast.LENGTH_SHORT).show();
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager les étapes restantes");
    }

    private void resetDoneStepsFromGrid(final Recipe r) {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les étapes faites ?")
                .setMessage("La progression de cette recette sera effacée.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        clearDoneSteps(r);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void markAllDoneFromGrid(Recipe r) {
        JSONArray a = new JSONArray();
        for (int i = 0; i < r.steps.size(); i++) a.put(r.steps.get(i));
        getSharedPreferences("etapesfaites", MODE_PRIVATE).edit().putString(r.id, a.toString()).apply();
        Toast.makeText(this, "Toutes les étapes sont faites", Toast.LENGTH_SHORT).show();
    }

    private void copyDoneStepsFromGrid(Recipe r) {
        String value = doneStepsList(r);
        if (value.length() == 0) {
            Toast.makeText(this, "Aucune étape faite", Toast.LENGTH_SHORT).show();
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Étapes faites copiées", Toast.LENGTH_SHORT).show();
    }

    private void shareDoneStepsFromGrid(Recipe r) {
        String value = doneStepsList(r);
        if (value.length() == 0) {
            Toast.makeText(this, "Aucune étape faite", Toast.LENGTH_SHORT).show();
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager les étapes faites");
    }

    private void showDoneStepsCountFromGrid(Recipe r) {
        int done = countDoneSteps(r);
        int total = r.steps.size();
        if (done == 0) {
            Ui.message(this, "Étapes faites", "Aucune étape faite pour cette recette.");
            return;
        }
        String message = done + (done > 1 ? " étapes faites" : " étape faite")
                + " sur " + total + (total > 1 ? " étapes." : " étape.");
        Ui.message(this, "Étapes faites", message);
    }

    private void clearCreatorFromGrid(final Recipe r) {
        if (r.creator == null || r.creator.length() == 0) {
            Toast.makeText(this, "Aucun créateur", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Effacer le créateur ?")
                .setMessage("Le créateur « @" + r.creator + " » sera retiré de la recette.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe current = Store.get(MainActivity.this, r.id);
                        if (current != null) {
                            current.creator = "";
                            if (!Store.save(MainActivity.this, current)) {
                                Ui.message(MainActivity.this, "Enregistrement impossible",
                                        "La mémoire de la tablette est peut-être pleine.");
                            }
                        }
                        Toast.makeText(MainActivity.this, "Créateur effacé", Toast.LENGTH_SHORT).show();
                        reload();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void clearDoneSteps(Recipe r) {
        getSharedPreferences("etapesfaites", MODE_PRIVATE).edit().remove(r.id).apply();
        Toast.makeText(this, "Étapes faites effacées", Toast.LENGTH_SHORT).show();
    }

    private void openDaily() {
        if (animating || detail != null) return;
        if (shown.isEmpty()) {
            Ui.message(this, "Aucune recette", "Ajoutez une recette ou modifiez les filtres.");
            return;
        }
        Calendar now = Calendar.getInstance();
        int day = now.get(Calendar.YEAR) * 367 + now.get(Calendar.DAY_OF_YEAR);
        openPlain(shown.get(day % shown.size()));
    }

    private void openPlain(Recipe r) {
        rememberOpened(r);
        if (r.openDirect && r.link.length() > 0) {
            TikTok.open(this, r.link);
            return;
        }
        if (keepScreenOn()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        RecipeView view = new RecipeView(this, r, landscape(), this);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void undoDelete() {
        if (lastDeleted == null) {
            if (undoLabel != null) undoLabel.setVisibility(View.GONE);
            return;
        }
        if (Store.save(this, lastDeleted)) {
            Toast.makeText(this, "Recette remise dans la liste", Toast.LENGTH_SHORT).show();
            lastDeleted = null;
            if (undoLabel != null) undoLabel.setVisibility(View.GONE);
        } else {
            Ui.message(this, "Enregistrement impossible", "La mémoire de la tablette est peut-être pleine.");
        }
        reload();
    }

    private boolean keepScreenOn() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("ecran", true);
    }

    private void applyFilter() {
        if (adapter == null || empty == null) return;
        String query = search == null ? "" : plain(search.getText().toString().trim());
        String[] words = query.length() == 0 ? new String[0] : query.split("\\s+");
        if (categoryFilter.length() > 0 && !categoryFilterAvailable()) {
            categoryFilter = "";
            saveCategoryFilter();
            if (categoryFilterLabel != null) categoryFilterLabel.setText(categoryFilterText());
        }
        if (creatorFilter.length() > 0 && !creatorFilterAvailable()) {
            creatorFilter = "";
            saveCreatorFilter();
            if (creatorFilterLabel != null) creatorFilterLabel.setText(creatorFilterText());
        }
        shown.clear();
        long recentLimit = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L;
        for (int i = 0; i < recipes.size(); i++) {
            Recipe r = recipes.get(i);
            if (favoritesOnly && !r.favorite) continue;
            if (quickOnly && (totalTime(r) == 0 || totalTime(r) > 30)) continue;
            if (longOnly && totalTime(r) <= 60) continue;
            if (noPhotoOnly && r.photo != null && r.photo.length() > 0) continue;
            if (photoOnly && (r.photo == null || r.photo.length() == 0)) continue;
            if (noteOnly && (r.note == null || r.note.trim().length() == 0)) continue;
            if (recentOnly && r.created < recentLimit) continue;
            if (doneOnly && !hasDoneSteps(r)) continue;
            if (noStepOnly && !r.steps.isEmpty()) continue;
            if (creatorFilter.length() > 0) {
                if (NO_CREATOR.equals(creatorFilter)) {
                    if (creatorOf(r).length() > 0) continue;
                } else if (!creatorOf(r).equalsIgnoreCase(creatorFilter)) {
                    continue;
                }
            }
            if (categoryFilter.length() > 0) {
                if (NO_CATEGORY.equals(categoryFilter)) {
                    if (r.category != null && r.category.length() > 0) continue;
                } else if (!categoryFilter.equals(r.category)) {
                    continue;
                }
            }
            if (words.length == 0 || matches(r, words)) shown.add(r);
        }
        Collections.sort(shown, order());
        adapter.notifyDataSetChanged();
        int count = shown.size();
        if (countLabel != null) {
            int withPhoto = 0;
            int withNote = 0;
            int withCreator = 0;
            int withFavorite = 0;
            int quickCount = 0;
            int longCount = 0;
            int noCategoryCount = 0;
            int withDone = 0;
            int noStepCount = 0;
            for (int i = 0; i < shown.size(); i++) {
                Recipe r = shown.get(i);
                if (r.photo != null && r.photo.length() > 0) withPhoto++;
                if (r.note != null && r.note.trim().length() > 0) withNote++;
                if (creatorOf(r).length() > 0) withCreator++;
                if (r.favorite) withFavorite++;
                if (hasDoneSteps(r)) withDone++;
                if (r.steps.isEmpty()) noStepCount++;
                int time = totalTime(r);
                if (time > 0 && time <= 30) quickCount++;
                if (time > 60) longCount++;
                if (r.category == null || r.category.length() == 0) noCategoryCount++;
            }
            String label = count + (count > 1 ? " recettes" : " recette");
            if (withPhoto > 0) label += "  ·  " + withPhoto + " avec photo";
            if (withNote > 0) label += "  ·  " + withNote + " avec note";
            if (withCreator > 0) label += "  ·  " + withCreator + " avec créateur";
            if (withFavorite > 0) label += "  ·  " + withFavorite + (withFavorite > 1 ? " favorites" : " favorite");
            if (quickCount > 0) label += "  ·  " + quickCount + " rapides";
            if (longCount > 0) label += "  ·  " + longCount + (longCount > 1 ? " longues" : " longue");
            if (noCategoryCount > 0) label += "  ·  " + noCategoryCount + " sans catégorie";
            if (withDone > 0) label += "  ·  " + withDone + " avec étapes faites";
            if (noStepCount > 0) label += "  ·  " + noStepCount + " sans étape";
            int hidden = recipes.size() - count;
            if (hidden > 0) label += "  ·  " + hidden + (hidden > 1 ? " masquées" : " masquée");
            countLabel.setText(label);
        }
        if (favoritesLabel != null) favoritesLabel.setText(favoritesText());
        if (quickLabel != null) quickLabel.setText(quickText());
        if (photoLabel != null) photoLabel.setText(photoText());
        if (noteLabel != null) noteLabel.setText(noteText());
        if (recentLabel != null) recentLabel.setText(recentText());
        if (longLabel != null) longLabel.setText(longText());
        if (noPhotoLabel != null) noPhotoLabel.setText(noPhotoText());
        if (doneLabel != null) doneLabel.setText(doneText());
        if (noStepLabel != null) noStepLabel.setText(noStepText());
        if (categoryFilterLabel != null) categoryFilterLabel.setText(categoryFilterText());
        if (creatorFilterLabel != null) creatorFilterLabel.setText(creatorFilterText());
        updateResumeLabel();
        boolean activeFilters = (search != null && search.getText().toString().trim().length() > 0)
                || favoritesOnly || quickOnly || longOnly || noPhotoOnly || photoOnly || noteOnly || recentOnly
                || doneOnly || noStepOnly
                || categoryFilter.length() > 0 || creatorFilter.length() > 0;
        if (clearFiltersLabel != null) clearFiltersLabel.setVisibility(activeFilters ? View.VISIBLE : View.GONE);
        if (recipes.isEmpty()) {
            empty.setText("Touchez + pour ajouter une recette");
            empty.setVisibility(View.VISIBLE);
        } else if (shown.isEmpty()) {
            int favorites = 0;
            for (int i = 0; i < recipes.size(); i++) if (recipes.get(i).favorite) favorites++;
            String message = "Aucune recette ne correspond";
            if (favoritesOnly && favorites == 0) message = "Aucune recette favorite";
            else if (photoOnly) message = "Aucune recette avec photo";
            else if (noPhotoOnly) message = "Aucune recette sans photo";
            else if (quickOnly) message = "Aucune recette rapide";
            else if (noteOnly) message = "Aucune recette avec note";
            else if (recentOnly) message = "Aucune recette récente";
            else if (longOnly) message = "Aucune recette longue";
            else if (doneOnly) message = "Aucune recette avec étapes faites";
            else if (noStepOnly) message = "Aucune recette sans étape";
            else if (creatorFilter.length() > 0) {
                message = NO_CREATOR.equals(creatorFilter)
                        ? "Aucune recette sans créateur" : "Aucune recette de ce créateur";
            }
            empty.setText(message);
            empty.setVisibility(View.VISIBLE);
        } else {
            empty.setVisibility(View.GONE);
        }
    }

    private static String plain(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (Character.getType(ch) != Character.NON_SPACING_MARK) out.append(ch);
        }
        return out.toString().toLowerCase(Locale.FRENCH);
    }

    private static boolean matches(Recipe r, String[] words) {
        StringBuilder sb = new StringBuilder();
        sb.append(r.title).append(' ').append(r.creator).append(' ').append(r.note).append(' ');
        if (r.category != null) sb.append(r.category).append(' ');
        for (int i = 0; i < r.ingredients.size(); i++) sb.append(r.ingredients.get(i)).append(' ');
        for (int i = 0; i < r.steps.size(); i++) sb.append(r.steps.get(i)).append(' ');
        String text = plain(sb.toString());
        for (int i = 0; i < words.length; i++) {
            if (text.indexOf(words[i]) < 0) return false;
        }
        return true;
    }

    private Comparator<Recipe> order() {
        final int mode = sortMode;
        return new Comparator<Recipe>() {
            public int compare(Recipe a, Recipe b) {
                if (a.favorite != b.favorite) return a.favorite ? -1 : 1;
                if (mode == 1) {
                    int c = plain(a.title).compareTo(plain(b.title));
                    if (c != 0) return c;
                } else if (mode == 2) {
                    int c = plain(b.title).compareTo(plain(a.title));
                    if (c != 0) return c;
                } else if (mode == 3) {
                    String ca = a.category == null ? "" : plain(a.category);
                    String cb = b.category == null ? "" : plain(b.category);
                    if (ca.length() == 0 && cb.length() > 0) return 1;
                    if (ca.length() > 0 && cb.length() == 0) return -1;
                    int c = ca.compareTo(cb);
                    if (c != 0) return c;
                    c = plain(a.title).compareTo(plain(b.title));
                    if (c != 0) return c;
                } else if (mode == 4) {
                    long ma = a.updated > 0 ? a.updated : a.created;
                    long mb = b.updated > 0 ? b.updated : b.created;
                    if (ma != mb) return ma > mb ? -1 : 1;
                } else if (mode == 5) {
                    int ta = totalTime(a);
                    int tb = totalTime(b);
                    if (ta == 0 && tb > 0) return 1;
                    if (tb == 0 && ta > 0) return -1;
                    if (ta != tb) return ta < tb ? -1 : 1;
                } else if (mode == 6) {
                    String ca = plain(creatorOf(a));
                    String cb = plain(creatorOf(b));
                    if (ca.length() == 0 && cb.length() > 0) return 1;
                    if (ca.length() > 0 && cb.length() == 0) return -1;
                    int c = ca.compareTo(cb);
                    if (c != 0) return c;
                    c = plain(a.title).compareTo(plain(b.title));
                    if (c != 0) return c;
                } else if (mode == 7) {
                    int ta = totalTime(a);
                    int tb = totalTime(b);
                    if (ta == 0 && tb > 0) return 1;
                    if (tb == 0 && ta > 0) return -1;
                    if (ta != tb) return ta > tb ? -1 : 1;
                } else if (mode == 8) {
                    int ia = ingredientCount(a);
                    int ib = ingredientCount(b);
                    if (ia != ib) return ia > ib ? -1 : 1;
                    int c = plain(a.title).compareTo(plain(b.title));
                    if (c != 0) return c;
                } else if (mode == 9) {
                    if (a.created != b.created) return a.created < b.created ? -1 : 1;
                } else if (mode == 10) {
                    int sa = a.steps.size();
                    int sb = b.steps.size();
                    if (sa != sb) return sa > sb ? -1 : 1;
                } else if (mode == 11) {
                    int sa = a.steps.size();
                    int sb = b.steps.size();
                    if (sa != sb) return sa < sb ? -1 : 1;
                    int c = plain(a.title).compareTo(plain(b.title));
                    if (c != 0) return c;
                } else if (mode == 12) {
                    long ma = a.updated > 0 ? a.updated : a.created;
                    long mb = b.updated > 0 ? b.updated : b.created;
                    if (ma != mb) return ma < mb ? -1 : 1;
                }
                if (a.created == b.created) return 0;
                return a.created > b.created ? -1 : 1;
            }
        };
    }

    private boolean landscape() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private int columns() {
        if (landscape()) return 3;
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("colonnes3", false) ? 3 : 2;
    }

    @Override
    public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        grid.setNumColumns(columns());
        adapter.notifyDataSetChanged();
        if (detail != null && !animating) {
            RecipeView old = detail;
            detail = new RecipeView(this, old.recipe, landscape(), this);
            detail.restore(old.page, old.showAll, old.checked);
            root.removeView(old);
            root.addView(detail, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        }
    }

    @Override
    public void onBackPressed() {
        if (animating) return;
        if (detail != null) onClose();
        else super.onBackPressed();
    }

    public void onVideo(String link) {
        TikTok.open(this, link);
    }

    private RectF rect(View v) {
        int[] a = new int[2];
        int[] b = new int[2];
        v.getLocationInWindow(a);
        root.getLocationInWindow(b);
        float x = a[0] - b[0];
        float y = a[1] - b[1];
        return new RectF(x, y, x + v.getWidth(), y + v.getHeight());
    }

    private float px(float sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }

    private void openRecipe(final Tile tile, final Recipe r) {
        animating = true;
        rememberOpened(r);
        if (keepScreenOn()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final RecipeView view = new RecipeView(this, r, landscape(), this);
        view.setVisibility(View.INVISIBLE);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        view.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                view.getViewTreeObserver().removeOnPreDrawListener(this);
                final ZoomView zoom = new ZoomView(MainActivity.this, view.photo.bitmap, r.title,
                        rect(tile.photo), rect(view.photo), rect(tile.title), rect(view.title),
                        view.photo.radius, px(TILE_SP), px(RecipeView.TITLE_SP));
                zoom.setProgress(0);
                root.addView(zoom, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
                tile.setAlpha(0f);
                animate(zoom, 0f, 1f, new Runnable() {
                    public void run() {
                        view.setVisibility(View.VISIBLE);
                        root.removeView(zoom);
                        tile.setAlpha(1f);
                        animating = false;
                    }
                });
                return false; // on dessine seulement quand l'animation est en place
            }
        });
    }

    public void onClose() {
        if (animating || detail == null) return;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final RecipeView view = detail;
        Tile tile = null;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            if (child instanceof Tile && view.recipe.id.equals(((Tile) child).id)) tile = (Tile) child;
        }
        animating = true;
        if (tile == null) {
            view.animate().alpha(0f).setDuration(180).withEndAction(new Runnable() {
                public void run() {
                    root.removeView(view);
                    detail = null;
                    animating = false;
                }
            }).start();
            return;
        }
        final Tile target = tile;
        final ZoomView zoom = new ZoomView(this, view.photo.bitmap, view.recipe.title,
                rect(target.photo), rect(view.photo), rect(target.title), rect(view.title),
                view.photo.radius, px(TILE_SP), px(RecipeView.TITLE_SP));
        zoom.setProgress(1);
        target.setAlpha(0f);
        root.addView(zoom, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        root.removeView(view);
        detail = null;
        animate(zoom, 1f, 0f, new Runnable() {
            public void run() {
                root.removeView(zoom);
                target.setAlpha(1f);
                animating = false;
            }
        });
    }

    private void animate(final ZoomView zoom, float from, float to, final Runnable end) {
        ValueAnimator a = ValueAnimator.ofFloat(from, to);
        a.setDuration(260);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) {
                zoom.setProgress((Float) v.getAnimatedValue());
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animator) {
                end.run();
            }
        });
        a.start();
    }

    private void menu(final Recipe r) {
        final String favorite = r.favorite ? "Retirer des favoris" : "Ajouter aux favoris";
        final ArrayList<String> choices = new ArrayList<String>();
        choices.add(favorite);
        choices.add("Tout voir");
        choices.add("Ingrédients");
        choices.add("Étapes");
        if (r.link != null && r.link.length() > 0) choices.add("Ouvrir la vidéo");
        choices.add("Partager");
        choices.add("Partager les ingrédients");
        choices.add("Partager les étapes");
        choices.add("Partager le résumé");
        choices.add("Partager le titre");
        choices.add("Copier les ingrédients");
        choices.add("Compter les ingrédients");
        choices.add("Compter les étapes");
        choices.add("Compter les mots");
        choices.add("Voir les sections d'ingrédients");
        choices.add("Copier les sections d'ingrédients");
        choices.add("Marquer tous les ingrédients comme cochés");
        choices.add("Copier la liste de courses");
        choices.add("Partager la liste de courses");
        if (!checkedTexts(r).isEmpty()) {
            choices.add("Partager les ingrédients restants");
            choices.add("Copier les ingrédients restants");
            choices.add("Copier les ingrédients cochés");
            choices.add("Partager les ingrédients cochés");
            choices.add("Voir les ingrédients cochés");
            choices.add("Compter les ingrédients cochés");
            choices.add("Réinitialiser les coches");
        }
        if (hasDoneSteps(r)) choices.add("Réinitialiser les étapes faites");
        choices.add("Copier les étapes");
        if (hasDoneSteps(r)) {
            choices.add("Copier les étapes faites");
            choices.add("Partager les étapes faites");
            choices.add("Compter les étapes faites");
            choices.add("Voir les étapes faites");
        }
        if (!r.steps.isEmpty() && countDoneSteps(r) < r.steps.size()) {
            choices.add("Copier les étapes restantes");
            choices.add("Partager les étapes restantes");
            choices.add("Voir les étapes restantes");
            choices.add("Marquer toutes les étapes comme faites");
        }
        choices.add("Copier la note");
        if (r.note != null && r.note.trim().length() > 0) {
            choices.add("Voir la note");
            choices.add("Partager la note");
            choices.add("Compter les mots de la note");
            choices.add("Compter les caractères de la note");
        }
        choices.add("Modifier la note");
        if (r.note != null && r.note.trim().length() > 0) choices.add("Effacer la note");
        choices.add("Copier le titre");
        choices.add("Compter les caractères du titre");
        choices.add("Copier le créateur");
        choices.add("Copier le lien de la vidéo");
        choices.add("Copier la catégorie");
        choices.add("Changer la catégorie");
        choices.add("Changer le créateur");
        if (r.creator != null && r.creator.length() > 0) choices.add("Effacer le créateur");
        choices.add("Copier la recette");
        choices.add("Copier le résumé");
        choices.add("Voir les détails");
        choices.add("Copier les détails");
        choices.add("Partager les détails");
        if (r.photo != null && r.photo.length() > 0) choices.add("Retirer la photo");
        choices.add("Dupliquer");
        choices.add("Renommer");
        choices.add("Réglages");
        choices.add("Modifier");
        choices.add("Supprimer");
        final String[] items = choices.toArray(new String[choices.size()]);
        new AlertDialog.Builder(this)
                .setTitle(r.title)
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        String choice = items[which];
                        if (choice.equals(favorite)) {
                            toggleFavorite(r);
                        } else if (choice.equals("Tout voir")) {
                            openAll(r);
                        } else if (choice.equals("Ingrédients")) {
                            openIngredients(r);
                        } else if (choice.equals("Étapes")) {
                            openSteps(r);
                        } else if (choice.equals("Ouvrir la vidéo")) {
                            rememberOpened(r);
                            TikTok.open(MainActivity.this, r.link);
                        } else if (choice.equals("Partager")) {
                            shareRecipe(r);
                        } else if (choice.equals("Partager les ingrédients")) {
                            shareIngredients(r);
                        } else if (choice.equals("Partager les étapes")) {
                            shareSteps(r);
                        } else if (choice.equals("Partager le résumé")) {
                            shareSummary(r);
                        } else if (choice.equals("Partager le titre")) {
                            shareTitle(r);
                        } else if (choice.equals("Copier les ingrédients")) {
                            copyIngredients(r);
                        } else if (choice.equals("Compter les ingrédients")) {
                            countIngredientsFromGrid(r);
                        } else if (choice.equals("Compter les étapes")) {
                            countStepsFromGrid(r);
                        } else if (choice.equals("Compter les mots")) {
                            countWordsFromGrid(r);
                        } else if (choice.equals("Voir les sections d'ingrédients")) {
                            viewIngredientSections(r);
                        } else if (choice.equals("Copier les sections d'ingrédients")) {
                            copyIngredientSections(r);
                        } else if (choice.equals("Marquer tous les ingrédients comme cochés")) {
                            checkAllIngredients(r);
                        } else if (choice.equals("Copier la liste de courses")) {
                            copyShoppingListFromGrid(r);
                        } else if (choice.equals("Partager la liste de courses")) {
                            shareShoppingListFromGrid(r);
                        } else if (choice.equals("Partager les ingrédients restants")) {
                            shareRemainingIngredients(r);
                        } else if (choice.equals("Copier les ingrédients restants")) {
                            copyRemainingIngredients(r);
                        } else if (choice.equals("Copier les ingrédients cochés")) {
                            copyCheckedIngredients(r);
                        } else if (choice.equals("Partager les ingrédients cochés")) {
                            shareCheckedIngredients(r);
                        } else if (choice.equals("Voir les ingrédients cochés")) {
                            viewCheckedIngredients(r);
                        } else if (choice.equals("Compter les ingrédients cochés")) {
                            countCheckedIngredientsFromGrid(r);
                        } else if (choice.equals("Réinitialiser les coches")) {
                            resetChecked(r);
                        } else if (choice.equals("Réinitialiser les étapes faites")) {
                            resetDoneStepsFromGrid(r);
                        } else if (choice.equals("Copier les étapes")) {
                            copySteps(r);
                        } else if (choice.equals("Copier les étapes faites")) {
                            copyDoneStepsFromGrid(r);
                        } else if (choice.equals("Partager les étapes faites")) {
                            shareDoneStepsFromGrid(r);
                        } else if (choice.equals("Compter les étapes faites")) {
                            showDoneStepsCountFromGrid(r);
                        } else if (choice.equals("Voir les étapes faites")) {
                            viewDoneStepsFromGrid(r);
                        } else if (choice.equals("Copier les étapes restantes")) {
                            copyRemainingStepsFromGrid(r);
                        } else if (choice.equals("Partager les étapes restantes")) {
                            shareRemainingStepsFromGrid(r);
                        } else if (choice.equals("Voir les étapes restantes")) {
                            viewRemainingStepsFromGrid(r);
                        } else if (choice.equals("Marquer toutes les étapes comme faites")) {
                            markAllDoneFromGrid(r);
                        } else if (choice.equals("Copier la note")) {
                            copyNote(r);
                        } else if (choice.equals("Voir la note")) {
                            viewNote(r);
                        } else if (choice.equals("Partager la note")) {
                            shareNote(r);
                        } else if (choice.equals("Compter les mots de la note")) {
                            countNoteWordsFromGrid(r);
                        } else if (choice.equals("Compter les caractères de la note")) {
                            countNoteCharactersFromGrid(r);
                        } else if (choice.equals("Modifier la note")) {
                            editNote(r);
                        } else if (choice.equals("Effacer la note")) {
                            clearNote(r);
                        } else if (choice.equals("Copier le titre")) {
                            Ui.copy(MainActivity.this, r.title);
                            Toast.makeText(MainActivity.this, "Titre copié", Toast.LENGTH_SHORT).show();
                        } else if (choice.equals("Compter les caractères du titre")) {
                            countTitleCharactersFromGrid(r);
                        } else if (choice.equals("Copier le créateur")) {
                            copyCreator(r);
                        } else if (choice.equals("Copier le lien de la vidéo")) {
                            copyVideoLink(r);
                        } else if (choice.equals("Copier la catégorie")) {
                            if (r.category == null || r.category.length() == 0) {
                                Toast.makeText(MainActivity.this, "Aucune catégorie", Toast.LENGTH_SHORT).show();
                            } else {
                                Ui.copy(MainActivity.this, r.category);
                                Toast.makeText(MainActivity.this, "Catégorie copiée", Toast.LENGTH_SHORT).show();
                            }
                        } else if (choice.equals("Changer la catégorie")) {
                            chooseCategory(r);
                        } else if (choice.equals("Changer le créateur")) {
                            chooseCreator(r);
                        } else if (choice.equals("Effacer le créateur")) {
                            clearCreatorFromGrid(r);
                        } else if (choice.equals("Copier la recette")) {
                            copyFullRecipe(r);
                        } else if (choice.equals("Copier le résumé")) {
                            copySummary(r);
                        } else if (choice.equals("Voir les détails")) {
                            viewDetailsFromGrid(r);
                        } else if (choice.equals("Copier les détails")) {
                            copyDetailsFromGrid(r);
                        } else if (choice.equals("Partager les détails")) {
                            shareDetailsFromGrid(r);
                        } else if (choice.equals("Retirer la photo")) {
                            removePhoto(r);
                        } else if (choice.equals("Dupliquer")) {
                            duplicate(r);
                        } else if (choice.equals("Renommer")) {
                            renameRecipe(r);
                        } else if (choice.equals("Réglages")) {
                            startActivity(new Intent(MainActivity.this, RecipeSettingsActivity.class)
                                    .putExtra("id", r.id));
                        } else if (choice.equals("Modifier")) {
                            startActivity(new Intent(MainActivity.this, EditActivity.class)
                                    .putExtra("id", r.id));
                        } else {
                            confirmDelete(r);
                        }
                    }
                })
                .show();
    }

    private void shareText(String text, String chooser) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Recette");
        send.putExtra(Intent.EXTRA_TEXT, text);
        try {
            startActivity(Intent.createChooser(send, chooser));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void shareIngredients(Recipe r) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) text.append(s).append("\n");
            else text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager les ingrédients");
    }

    private void shareSteps(Recipe r) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.steps.size(); i++) {
            text.append(i + 1).append(". ").append(r.steps.get(i)).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        shareText(r.title + "\n\n" + value, "Partager les étapes");
    }

    private void copyVideoLink(Recipe r) {
        if (r.link == null || r.link.length() == 0) {
            Ui.message(this, "Aucun lien", "Cette recette n'a pas de lien de vidéo.");
            return;
        }
        Ui.copy(this, r.link);
        Toast.makeText(this, "Lien copié", Toast.LENGTH_SHORT).show();
    }

    private void shareSummary(Recipe r) {
        StringBuilder text = new StringBuilder();
        text.append(r.title).append("\n").append(recipeSummary(r));
        if (totalTime(r) > 0) text.append("  ·  ").append(totalTime(r)).append(" min");
        if (r.category != null && r.category.length() > 0) text.append("  ·  ").append(r.category);
        if (r.creator != null && r.creator.length() > 0) text.append("  ·  @").append(r.creator);
        shareText(text.toString(), "Partager le résumé");
    }

    private void openSteps(final Recipe r) {
        if (animating || detail != null) return;
        if (r.steps.isEmpty()) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        rememberOpened(r);
        if (keepScreenOn()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        RecipeView view = new RecipeView(this, r, landscape(), this);
        view.restore(1, false, view.checked);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void copyNote(Recipe r) {
        if (r.note == null || r.note.trim().length() == 0) {
            Ui.message(this, "Aucune note", "Cette recette n'a pas de note.");
            return;
        }
        Ui.copy(this, r.note.trim());
        Toast.makeText(this, "Note copiée", Toast.LENGTH_SHORT).show();
    }

    private void viewNote(Recipe r) {
        if (r.note == null || r.note.trim().length() == 0) {
            Ui.message(this, "Aucune note", "Cette recette n'a pas de note.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Note")
                .setMessage(r.note)
                .setPositiveButton("Fermer", null)
                .show();
    }

    private void shareNote(Recipe r) {
        if (r.note == null || r.note.trim().length() == 0) {
            Ui.message(this, "Aucune note", "Cette recette n'a pas de note.");
            return;
        }
        shareText(r.title + "\n\n" + r.note.trim(), "Partager la note");
    }

    private void editNote(final Recipe r) {
        final EditText field = Ui.field(this, "Note (facultatif)", true);
        field.setText(r.note == null ? "" : r.note);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Modifier la note")
                .setView(field)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Recipe current = Store.get(MainActivity.this, r.id);
                if (current != null) {
                    current.note = field.getText().toString().trim();
                    current.updated = System.currentTimeMillis();
                    if (!Store.save(MainActivity.this, current)) {
                        Ui.message(MainActivity.this, "Enregistrement impossible",
                                "La mémoire de la tablette est peut-être pleine.");
                    }
                }
                dialog.dismiss();
                reload();
            }
        });
    }

    private void clearNote(final Recipe r) {
        if (r.note == null || r.note.trim().length() == 0) return;
        new AlertDialog.Builder(this)
                .setTitle("Effacer la note ?")
                .setMessage("Le texte de la note sera effacé.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe current = Store.get(MainActivity.this, r.id);
                        if (current != null) {
                            current.note = "";
                            current.updated = System.currentTimeMillis();
                            Store.save(MainActivity.this, current);
                        }
                        reload();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void copyCreator(Recipe r) {
        String creator = creatorOf(r);
        if (creator.length() == 0) {
            Ui.message(this, "Aucun créateur", "Cette recette n'a pas de créateur.");
            return;
        }
        Ui.copy(this, "@" + creator);
        Toast.makeText(this, "Créateur copié", Toast.LENGTH_SHORT).show();
    }

    private void removePhoto(final Recipe r) {
        if (r.photo == null || r.photo.length() == 0) {
            Ui.message(this, "Aucune photo", "Cette recette n'a pas de photo.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Retirer la photo ?")
                .setMessage("La photo de « " + r.title + " » sera retirée de la recette.")
                .setPositiveButton("Retirer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe current = Store.get(MainActivity.this, r.id);
                        if (current != null) {
                            current.photo = "";
                            if (!Store.save(MainActivity.this, current)) {
                                Ui.message(MainActivity.this, "Enregistrement impossible",
                                        "La mémoire de la tablette est peut-être pleine.");
                            }
                        }
                        reload();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void openIngredients(final Recipe r) {
        if (animating || detail != null) return;
        rememberOpened(r);
        if (keepScreenOn()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        RecipeView view = new RecipeView(this, r, landscape(), this);
        view.restore(0, false, view.checked);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void copySteps(Recipe r) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.steps.size(); i++) {
            text.append(i + 1).append(". ").append(r.steps.get(i)).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Étapes copiées", Toast.LENGTH_SHORT).show();
    }

    private void copyFullRecipe(Recipe r) {
        StringBuilder text = new StringBuilder();
        text.append(r.title).append("\n\n");
        if (r.creator != null && r.creator.length() > 0) {
            text.append("Recette de @").append(r.creator).append("\n\n");
        }
        StringBuilder details = new StringBuilder();
        if (r.servings > 0) {
            details.append("Pour ").append(r.servings).append(r.servings > 1 ? " personnes" : " personne");
        }
        if (r.prepMinutes > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Préparation : ").append(r.prepMinutes).append(" min");
        }
        if (r.cookMinutes > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Cuisson : ").append(r.cookMinutes).append(" min");
        }
        if (r.category != null && r.category.length() > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Catégorie : ").append(r.category);
        }
        if (details.length() > 0) text.append(details).append("\n\n");
        if (!r.ingredients.isEmpty()) {
            text.append("Ingrédients :\n");
            for (int i = 0; i < r.ingredients.size(); i++) {
                String s = r.ingredients.get(i);
                if (s.endsWith(":")) text.append(s).append("\n");
                else text.append("- ").append(s).append("\n");
            }
            text.append("\n");
        }
        if (!r.steps.isEmpty()) {
            text.append("Étapes :\n");
            for (int i = 0; i < r.steps.size(); i++) {
                text.append(i + 1).append(". ").append(r.steps.get(i)).append("\n");
            }
        }
        if (r.link.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Vidéo : ").append(r.link);
        }
        if (r.note.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Note : ").append(r.note);
        }
        Ui.copy(this, text.toString().trim());
        Toast.makeText(this, "Recette copiée", Toast.LENGTH_SHORT).show();
    }

    private void copySummary(Recipe r) {
        StringBuilder text = new StringBuilder();
        text.append(r.title).append("\n").append(recipeSummary(r));
        if (totalTime(r) > 0) text.append("  ·  ").append(totalTime(r)).append(" min");
        if (r.category != null && r.category.length() > 0) text.append("  ·  ").append(r.category);
        if (r.creator != null && r.creator.length() > 0) text.append("  ·  @").append(r.creator);
        Ui.copy(this, text.toString());
        Toast.makeText(this, "Résumé copié", Toast.LENGTH_SHORT).show();
    }

    private void copyIngredients(Recipe r) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < r.ingredients.size(); i++) {
            String s = r.ingredients.get(i);
            if (s.endsWith(":")) text.append(s).append("\n");
            else text.append("- ").append(s).append("\n");
        }
        String value = text.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Ingrédients copiés", Toast.LENGTH_SHORT).show();
    }

    private void shareRecipe(Recipe r) {
        StringBuilder text = new StringBuilder();
        text.append(r.title).append("\n\n");
        if (r.creator != null && r.creator.length() > 0) {
            text.append("Recette de @").append(r.creator).append("\n\n");
        }
        StringBuilder details = new StringBuilder();
        if (r.servings > 0) {
            details.append("Pour ").append(r.servings).append(r.servings > 1 ? " personnes" : " personne");
        }
        if (r.prepMinutes > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Préparation : ").append(r.prepMinutes).append(" min");
        }
        if (r.cookMinutes > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Cuisson : ").append(r.cookMinutes).append(" min");
        }
        if (r.category != null && r.category.length() > 0) {
            if (details.length() > 0) details.append("  ·  ");
            details.append("Catégorie : ").append(r.category);
        }
        if (details.length() > 0) text.append(details).append("\n\n");
        if (!r.ingredients.isEmpty()) {
            text.append("Ingrédients :\n");
            for (int i = 0; i < r.ingredients.size(); i++) {
                text.append("- ").append(r.ingredients.get(i)).append("\n");
            }
            text.append("\n");
        }
        if (!r.steps.isEmpty()) {
            text.append("Étapes :\n");
            for (int i = 0; i < r.steps.size(); i++) {
                text.append(i + 1).append(". ").append(r.steps.get(i)).append("\n");
            }
        }
        if (r.link.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Vidéo : ").append(r.link);
        }
        if (r.note.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Note : ").append(r.note);
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, r.title);
        send.putExtra(Intent.EXTRA_TEXT, text.toString());
        try {
            startActivity(Intent.createChooser(send, "Partager la recette"));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void openAll(final Recipe r) {
        if (animating || detail != null) return;
        rememberOpened(r);
        if (keepScreenOn()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        RecipeView view = new RecipeView(this, r, landscape(), this);
        view.restore(0, true, view.checked);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void chooseCategory(final Recipe r) {
        final String[] options = {"Aucune", "Entrée", "Plat", "Dessert", "Boisson", "Autre"};
        int current = 0;
        for (int i = 1; i < options.length; i++) {
            if (options[i].equals(r.category)) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Changer la catégorie")
                .setSingleChoiceItems(options, current, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe currentRecipe = Store.get(MainActivity.this, r.id);
                        if (currentRecipe != null) {
                            currentRecipe.category = which == 0 ? "" : options[which];
                            if (!Store.save(MainActivity.this, currentRecipe)) {
                                Ui.message(MainActivity.this, "Enregistrement impossible",
                                        "La mémoire de la tablette est peut-être pleine.");
                            }
                        }
                        d.dismiss();
                        reload();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void chooseCreator(final Recipe r) {
        final EditText field = Ui.field(this, "Nom du créateur", false);
        field.setText(r.creator == null ? "" : r.creator);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Changer le créateur")
                .setView(field)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String name = field.getText().toString().trim();
                if (name.startsWith("@")) name = name.substring(1).trim();
                Recipe currentRecipe = Store.get(MainActivity.this, r.id);
                if (currentRecipe != null) {
                    currentRecipe.creator = name;
                    if (!Store.save(MainActivity.this, currentRecipe)) {
                        Ui.message(MainActivity.this, "Enregistrement impossible",
                                "La mémoire de la tablette est peut-être pleine.");
                    }
                }
                dialog.dismiss();
                reload();
            }
        });
    }

    private void renameRecipe(final Recipe r) {
        final EditText field = Ui.field(this, "Titre de la recette", false);
        field.setText(r.title == null ? "" : r.title);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Renommer la recette")
                .setView(field)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String name = field.getText().toString().trim();
                if (name.length() == 0) {
                    field.setError("Titre obligatoire");
                    return;
                }
                Recipe current = Store.get(MainActivity.this, r.id);
                if (current != null) {
                    current.title = name;
                    if (!Store.save(MainActivity.this, current)) {
                        Ui.message(MainActivity.this, "Enregistrement impossible",
                                "La mémoire de la tablette est peut-être pleine.");
                    }
                }
                dialog.dismiss();
                reload();
            }
        });
    }

    private void toggleFavorite(Recipe r) {
        Recipe current = Store.get(this, r.id);
        if (current == null) return;
        current.favorite = !current.favorite;
        if (!Store.save(this, current)) {
            Ui.message(this, "Enregistrement impossible", "La mémoire de la tablette est peut-être pleine.");
        }
        reload();
    }

    private void duplicate(Recipe r) {
        Recipe source = Store.get(this, r.id);
        if (source == null) return;
        Recipe copy = new Recipe();
        copy.title = source.title + " (copie)";
        copy.creator = source.creator;
        copy.photo = source.photo;
        copy.link = source.link;
        copy.note = source.note;
        copy.servings = source.servings;
        copy.prepMinutes = source.prepMinutes;
        copy.cookMinutes = source.cookMinutes;
        copy.category = source.category;
        copy.openDirect = source.openDirect;
        copy.favorite = source.favorite;
        copy.ingredients.addAll(source.ingredients);
        copy.steps.addAll(source.steps);
        if (!Store.save(this, copy)) {
            Ui.message(this, "Enregistrement impossible", "La mémoire de la tablette est peut-être pleine.");
        }
        reload();
    }

    private void confirmDelete(final Recipe r) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la recette ?")
                .setMessage(r.title)
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        lastDeleted = Recipe.fromString(r.asString());
                        Store.delete(MainActivity.this, r.id);
                        reload();
                        if (undoLabel != null && lastDeleted != null) {
                            String label = lastDeleted.title.length() > 22
                                    ? lastDeleted.title.substring(0, 22) + "…" : lastDeleted.title;
                            undoLabel.setText("Annuler la suppression de " + label);
                            undoLabel.setVisibility(View.VISIBLE);
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private static String recipeSummary(Recipe r) {
        int ingredients = 0;
        for (int i = 0; i < r.ingredients.size(); i++) {
            if (!r.ingredients.get(i).endsWith(":")) ingredients++;
        }
        return ingredients + (ingredients > 1 ? " ingrédients" : " ingrédient")
                + "  ·  " + r.steps.size() + (r.steps.size() > 1 ? " étapes" : " étape");
    }

    private static final class Tile extends LinearLayout {
        final PhotoView photo;
        final TextView title;
        final TextView summary;
        String id = "";

        Tile(Context c) {
            super(c);
            setOrientation(VERTICAL);
            photo = new PhotoView(c, true);
            addView(photo, new LayoutParams(Ui.MATCH, Ui.WRAP));
            title = Ui.text(c, "", TILE_SP, Ui.INK);
            title.setGravity(Gravity.CENTER_HORIZONTAL);
            title.setLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setIncludeFontPadding(false);
            LayoutParams p = new LayoutParams(Ui.MATCH, Ui.WRAP);
            p.topMargin = Ui.dp(c, 10);
            addView(title, p);
            summary = Ui.text(c, "", 13, Ui.GREY);
            summary.setGravity(Gravity.CENTER_HORIZONTAL);
            summary.setSingleLine(true);
            summary.setEllipsize(TextUtils.TruncateAt.END);
            summary.setIncludeFontPadding(false);
            LayoutParams s = new LayoutParams(Ui.MATCH, Ui.WRAP);
            s.topMargin = Ui.dp(c, 3);
            addView(summary, s);
        }
    }

    private final class Adapter extends BaseAdapter {
        public int getCount() {
            return shown.size();
        }

        public Object getItem(int position) {
            return shown.get(position);
        }

        public long getItemId(int position) {
            return position;
        }

        public View getView(int position, View old, ViewGroup parent) {
            final Tile tile = old instanceof Tile ? (Tile) old : new Tile(MainActivity.this);
            final Recipe r = shown.get(position);
            tile.id = r.id;
            tile.setAlpha(1f);
            tile.title.setText(r.favorite ? "\u2605 " + r.title : r.title);
            tile.summary.setText(recipeSummary(r)
                    + (totalTime(r) > 0 ? "  ·  " + totalTime(r) + " min" : "")
                    + (r.category != null && r.category.length() > 0 ? "  ·  " + r.category : "")
                    + (creatorOf(r).length() > 0 ? "  ·  @" + creatorOf(r) : "")
                    + (r.note != null && r.note.trim().length() > 0 ? "  ·  note" : ""));
            tile.photo.set(Images.cachedThumb(r));
            tile.photo.setTag(r);
            if (tile.photo.bitmap == null) {
                loader.execute(new Runnable() {
                    public void run() {
                        if (tile.photo.getTag() != r) return;
                        final android.graphics.Bitmap b = Images.thumb(getApplicationContext(), r);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (tile.photo.getTag() == r) tile.photo.set(b);
                            }
                        });
                    }
                });
            }
            return tile;
        }
    }
}
