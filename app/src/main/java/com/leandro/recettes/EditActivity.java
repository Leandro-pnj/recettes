package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ecran de verification avant d'enregistrer (et de modification). */
public class EditActivity extends Screen {
    private static final int GALLERY = 1, CAMERA = 2;

    private Recipe recipe;
    private boolean isNew;
    private String initial;
    private EditText title;
    private EditText creator;
    private EditText videoLink;
    private EditText note;
    private EditText servings;
    private EditText prepMinutes;
    private EditText cookMinutes;
    private TextView categoryValue;
    private TextView countsLabel;
    private String category = "";
    private static final String[] CATEGORIES = {"Aucune", "Entrée", "Plat", "Dessert", "Boisson", "Autre"};
    private LinearLayout ingredients, steps;
    private PhotoView photo;
    private TextView removePhoto;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String id = getIntent().getStringExtra("id");
        isNew = id == null;
        if (state != null) {
            recipe = Recipe.fromString(state.getString("draft"));
            initial = state.getString("initial");
        } else if (isNew) {
            recipe = Recipe.fromString(getIntent().getStringExtra("draft"));
        } else {
            recipe = Store.get(this, id);
        }
        if (recipe == null) {
            finish();
            return;
        }
        if (initial == null) initial = recipe.asString();

        build(isNew ? "Vérifiez la recette" : "Modifier la recette");
        String message = getIntent().getStringExtra("message");
        if (message != null && message.length() > 0) {
            TextView t = Ui.text(this, message, 17, 0xFFB35C00);
            content.addView(t, Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        }

        photo = new PhotoView(this, false);
        content.addView(photo, Ui.lp(this, Ui.MATCH, Ui.dp(this, 220), 14));
        showPhoto();
        LinearLayout buttons = Ui.row(this);
        Button gallery = Ui.button(this, "Galerie", false);
        gallery.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                start(Intent.createChooser(i, "Choisir une photo"), GALLERY);
            }
        });
        Button camera = Ui.button(this, "Appareil photo", false);
        camera.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                File f = capture();
                if (f == null) return;
                f.delete();
                start(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                        .putExtra(MediaStore.EXTRA_OUTPUT, Uri.fromFile(f)), CAMERA);
            }
        });
        buttons.addView(gallery, Ui.weight(this, 0));
        buttons.addView(camera, Ui.weight(this, 10));
        content.addView(buttons, Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        removePhoto = Ui.link(this, "Retirer la photo");
        removePhoto.setTextColor(Ui.GREY);
        removePhoto.setVisibility(recipe.photo.length() > 0 ? View.VISIBLE : View.GONE);
        removePhoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                recipe.photo = "";
                showPhoto();
                removePhoto.setVisibility(View.GONE);
            }
        });
        content.addView(removePhoto, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));

        heading("Titre");
        title = Ui.field(this, "Nom de la recette", false);
        title.setText(recipe.title);
        content.addView(title, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        countsLabel = Ui.text(this, "", 16, Ui.GREY);
        content.addView(countsLabel, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));

        heading("Créateur");
        creator = Ui.field(this, "Nom du créateur (facultatif)", false);
        creator.setText(recipe.creator);
        content.addView(creator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));

        heading("Lien de la vidéo");
        videoLink = Ui.field(this, "https://... (facultatif)", false);
        videoLink.setText(recipe.link);
        content.addView(videoLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));

        heading("Ingrédients");
        ingredients = Ui.column(this);
        content.addView(ingredients);
        for (String s : recipe.ingredients) addRow(ingredients, s, false);
        adder("+ Ajouter un ingrédient", ingredients, false);
        TextView clearIngredients = Ui.link(this, "Vider les ingrédients");
        clearIngredients.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearIngredients();
            }
        });
        content.addView(clearIngredients, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));

        heading("Étapes");
        steps = Ui.column(this);
        content.addView(steps);
        for (String s : recipe.steps) addRow(steps, s, true);
        adder("+ Ajouter une étape", steps, true);
        TextView clearSteps = Ui.link(this, "Vider les étapes");
        clearSteps.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearSteps();
            }
        });
        content.addView(clearSteps, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        updateCounts();

        heading("Note");
        note = Ui.field(this, "Astuce ou souvenir (facultatif)", true);
        note.setText(recipe.note);
        content.addView(note, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        final TextView clearNote = Ui.link(this, "Effacer la note");
        clearNote.setVisibility(note.getText().toString().trim().length() > 0 ? View.VISIBLE : View.GONE);
        note.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                clearNote.setVisibility(s.toString().trim().length() > 0 ? View.VISIBLE : View.GONE);
            }
        });
        clearNote.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearNote();
            }
        });
        content.addView(clearNote, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));

        category = recipe.category == null ? "" : recipe.category;
        heading("Détails");
        LinearLayout numbers = Ui.row(this);
        content.addView(numbers, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        servings = numberField(numbers, "Portions", recipe.servings > 0 ? String.valueOf(recipe.servings) : "");
        prepMinutes = numberField(numbers, "Préparation (min)", recipe.prepMinutes > 0 ? String.valueOf(recipe.prepMinutes) : "");
        cookMinutes = numberField(numbers, "Cuisson (min)", recipe.cookMinutes > 0 ? String.valueOf(recipe.cookMinutes) : "");
        categoryValue = Ui.link(this, categoryText());
        categoryValue.setTextColor(Ui.INK);
        categoryValue.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseCategory();
            }
        });
        content.addView(categoryValue, Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));

        bottom.setVisibility(View.VISIBLE);
        Button cancel = Ui.button(this, "Annuler", false);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onBackPressed();
            }
        });
        Button save = Ui.button(this, "Enregistrer", true);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
            }
        });
        bottom.addView(cancel, Ui.weight(this, 0));
        bottom.addView(save, Ui.weight(this, 12));
    }

    private void heading(String s) {
        content.addView(Ui.text(this, s, 17, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 22));
        content.addView(Ui.gap(this, 6));
    }

    private EditText numberField(LinearLayout row, String hint, String value) {
        EditText e = Ui.field(this, hint, false);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setText(value);
        row.addView(e, Ui.weight(this, 8));
        return e;
    }

    private static int number(EditText e) {
        if (e == null) return 0;
        try {
            int value = Integer.parseInt(e.getText().toString().trim());
            return Math.max(0, value);
        } catch (Exception ex) {
            return 0;
        }
    }

    private String categoryText() {
        return "Catégorie : " + (category.length() > 0 ? category : "Aucune");
    }

    private void chooseCategory() {
        int current = 0;
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(category)) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Catégorie")
                .setSingleChoiceItems(CATEGORIES, current, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        category = which == 0 ? "" : CATEGORIES[which];
                        categoryValue.setText(categoryText());
                        d.dismiss();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void adder(String label, final LinearLayout box, final boolean step) {
        TextView add = Ui.link(this, label);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                addRow(box, "", step).requestFocus();
            }
        });
        content.addView(add, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
    }

    private EditText addRow(final LinearLayout box, String value, boolean step) {
        final LinearLayout row = Ui.row(this);
        EditText e = Ui.field(this, step ? "Étape" : "Ingrédient", true);
        e.setText(value);
        row.addView(e, Ui.weight(this, 0));
        row.addView(small("\u25B2", new View.OnClickListener() {
            public void onClick(View v) {
                move(box, row, -1);
            }
        }));
        row.addView(small("\u25BC", new View.OnClickListener() {
            public void onClick(View v) {
                move(box, row, 1);
            }
        }));
        row.addView(small("\u29C9", new View.OnClickListener() {
            public void onClick(View v) {
                EditText field = (EditText) row.getChildAt(0);
                int from = box.indexOfChild(row);
                addRow(box, field.getText().toString(), step);
                int last = box.getChildCount() - 1;
                View created = box.getChildAt(last);
                box.removeViewAt(last);
                box.addView(created, Math.min(from + 1, box.getChildCount()));
            }
        }));
        row.addView(small("\u00d7", new View.OnClickListener() {
            public void onClick(View v) {
                box.removeView(row);
                updateCounts();
            }
        }));
        box.addView(row, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        updateCounts();
        return e;
    }

    private void confirmClearSteps() {
        if (steps == null || steps.getChildCount() == 0) {
            Ui.message(this, "Aucune étape", "Il n'y a aucune ligne d'étape à vider.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Vider les étapes ?")
                .setMessage("Toutes les lignes d'étapes seront effacées.")
                .setPositiveButton("Vider", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        steps.removeAllViews();
                        updateCounts();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmClearNote() {
        if (note == null || note.getText().toString().trim().length() == 0) return;
        new AlertDialog.Builder(this)
                .setTitle("Effacer la note ?")
                .setMessage("Le texte de la note sera effacé.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        note.setText("");
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmClearIngredients() {
        if (ingredients == null || ingredients.getChildCount() == 0) {
            Ui.message(this, "Aucun ingrédient", "Il n'y a aucune ligne d'ingrédient à vider.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Vider les ingrédients ?")
                .setMessage("Toutes les lignes d'ingrédients seront effacées.")
                .setPositiveButton("Vider", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        ingredients.removeAllViews();
                        updateCounts();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void updateCounts() {
        if (countsLabel == null) return;
        int ing = ingredients == null ? 0 : ingredients.getChildCount();
        int st = steps == null ? 0 : steps.getChildCount();
        countsLabel.setText(ing + (ing > 1 ? " ingrédients" : " ingrédient")
                + "  ·  " + st + (st > 1 ? " étapes" : " étape"));
    }

    private TextView small(String label, View.OnClickListener click) {
        TextView t = Ui.link(this, label);
        t.setTextColor(Ui.GREY);
        t.setMinWidth(Ui.dp(this, 46));
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12));
        t.setOnClickListener(click);
        return t;
    }

    private void move(LinearLayout box, View row, int delta) {
        int from = box.indexOfChild(row);
        int to = from + delta;
        if (to < 0 || to >= box.getChildCount()) return;
        box.removeViewAt(from);
        box.addView(row, to);
    }

    private static void read(LinearLayout box, ArrayList<String> out) {
        out.clear();
        for (int i = 0; i < box.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) box.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim().replace('\n', ' ');
            if (s.length() > 0) out.add(s);
        }
    }

    private void collect() {
        recipe.title = title.getText().toString().trim();
        String enteredCreator = creator == null ? "" : creator.getText().toString().trim();
        if (enteredCreator.startsWith("@")) enteredCreator = enteredCreator.substring(1).trim();
        recipe.creator = enteredCreator;
        recipe.link = videoLink == null ? "" : videoLink.getText().toString().trim();
        read(ingredients, recipe.ingredients);
        read(steps, recipe.steps);
        recipe.note = note == null ? "" : note.getText().toString().trim();
        recipe.servings = number(servings);
        recipe.prepMinutes = number(prepMinutes);
        recipe.cookMinutes = number(cookMinutes);
        recipe.category = category;
    }

    private void showPhoto() {
        photo.set(Images.full(this, recipe));
    }

    private File capture() {
        File dir = getExternalFilesDir(null);
        if (dir == null) {
            Ui.message(this, "Stockage indisponible", "Utilisez la galerie.");
            return null;
        }
        return new File(dir, "capture.jpg");
    }

    private void start(Intent i, int code) {
        try {
            startActivityForResult(i, code);
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Impossible", "Aucune application disponible pour cela.");
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        if (result != RESULT_OK || recipe == null) return;
        String name = null;
        if (code == CAMERA) {
            File f = capture();
            if (f != null && f.exists()) {
                name = Images.importFile(this, f);
                f.delete();
            }
        } else if (code == GALLERY && data != null && data.getData() != null) {
            File tmp = new File(getCacheDir(), "galerie");
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                OutputStream out = new FileOutputStream(tmp);
                try {
                    Io.copy(in, out, 40L * 1024 * 1024);
                } finally {
                    out.close();
                    in.close();
                }
                name = Images.importFile(this, tmp);
            } catch (Exception e) {
                name = null;
            }
            tmp.delete();
        }
        if (name == null) {
            Ui.message(this, "Photo non ajoutée", "Impossible de lire cette image. Essayez-en une autre.");
            return;
        }
        recipe.photo = name;
        showPhoto();
        if (removePhoto != null) removePhoto.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (title == null) return;
        collect();
        out.putString("draft", recipe.asString());
        out.putString("initial", initial);
    }

    private void save() {
        save(false);
    }

    private void save(boolean force) {
        collect();
        if (recipe.title.length() == 0) {
            title.requestFocus();
            Ui.message(this, "Titre manquant", "Donnez un nom à la recette.");
            return;
        }
        if (!force) {
            String duplicate = duplicateTitle();
            if (duplicate != null) {
                askSave("Une autre recette a déjà ce titre : « " + duplicate + " ».");
                return;
            }
            if (recipe.ingredients.isEmpty() && recipe.steps.isEmpty()) {
                askSave("Cette recette n'a ni ingrédient ni étape.");
                return;
            }
        }
        if (!isNew) recipe.updated = System.currentTimeMillis();
        if (!Store.save(this, recipe)) {
            Ui.message(this, "Enregistrement impossible", "La mémoire de la tablette est peut-être pleine.");
            return;
        }
        setResult(RESULT_OK);
        finish();
    }

    private void askSave(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Enregistrer quand même ?")
                .setMessage(message)
                .setPositiveButton("Enregistrer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        save(true);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private static String plain(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (Character.getType(ch) != Character.NON_SPACING_MARK) out.append(ch);
        }
        return out.toString().toLowerCase(Locale.FRENCH).trim();
    }

    private String duplicateTitle() {
        String key = plain(recipe.title);
        if (key.length() == 0) return null;
        List<Recipe> all = Store.all(this);
        for (int i = 0; i < all.size(); i++) {
            Recipe other = all.get(i);
            if (other.id.equals(recipe.id)) continue;
            if (plain(other.title).equals(key)) return other.title;
        }
        return null;
    }

    @Override
    public void onBackPressed() {
        collect();
        if (!isNew && recipe.asString().equals(initial)) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Quitter sans enregistrer ?")
                .setPositiveButton("Quitter", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        finish();
                    }
                })
                .setNegativeButton("Rester", null)
                .show();
    }
}
