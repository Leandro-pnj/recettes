package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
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
    private CheckBox favoriteBox;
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
                if (f == null) {
                    Ui.message(EditActivity.this, "Stockage indisponible", "Utilisez la galerie.");
                    return;
                }
                f.delete();
                Uri output = Build.VERSION.SDK_INT >= 24 ? ShareProvider.uriFor(EditActivity.this, f) : Uri.fromFile(f);
                Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                        .putExtra(MediaStore.EXTRA_OUTPUT, output)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                intent.setClipData(ClipData.newRawUri("photo", output));
                start(intent, CAMERA);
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
        final TextView titleCount = Ui.text(this, charCountText(title.getText().toString()), 15, Ui.GREY);
        titleCount.setVisibility(title.getText().toString().trim().length() > 0 ? View.VISIBLE : View.GONE);
        title.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                boolean has = s.toString().trim().length() > 0;
                titleCount.setText(charCountText(s.toString()));
                titleCount.setVisibility(has ? View.VISIBLE : View.GONE);
            }
        });
        content.addView(titleCount, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView copyTitleLink = Ui.link(this, "Copier le titre");
        copyTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyCurrentTitle();
            }
        });
        content.addView(copyTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView pasteTitleLink = Ui.link(this, "Coller le titre");
        pasteTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteTitle();
            }
        });
        content.addView(pasteTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView reuseTitleLink = Ui.link(this, "Réutiliser un titre");
        reuseTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                reuseTitle();
            }
        });
        content.addView(reuseTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView capitalizeTitleLink = Ui.link(this, "Majuscule au début du titre");
        capitalizeTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                capitalizeTitleField();
            }
        });
        content.addView(capitalizeTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView cleanTitleCreator = Ui.link(this, "Nettoyer le titre et le créateur");
        cleanTitleCreator.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cleanTitleAndCreator();
            }
        });
        content.addView(cleanTitleCreator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView clearTitle = Ui.link(this, "Effacer le titre");
        clearTitle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearTitle();
            }
        });
        content.addView(clearTitle, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView verifyRecipeLink = Ui.link(this, "Vérifier la recette");
        verifyRecipeLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                verifyRecipe();
            }
        });
        content.addView(verifyRecipeLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView countWordsLink = Ui.link(this, "Compter les mots");
        countWordsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countRecipeWords();
            }
        });
        content.addView(countWordsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView longTitleLink = Ui.link(this, "Titre très long");
        longTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                checkTitleLength();
            }
        });
        content.addView(longTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView emptyLinesLink = Ui.link(this, "Compter les lignes vides");
        emptyLinesLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countEmptyLines();
            }
        });
        content.addView(emptyLinesLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        countsLabel = Ui.text(this, "", 16, Ui.GREY);
        content.addView(countsLabel, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        favoriteBox = new CheckBox(this);
        favoriteBox.setText("Ajouter aux favoris");
        favoriteBox.setTextSize(18);
        favoriteBox.setTextColor(Ui.INK);
        favoriteBox.setChecked(recipe.favorite);
        content.addView(favoriteBox, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));

        heading("Créateur");
        creator = Ui.field(this, "Nom du créateur (facultatif)", false);
        creator.setText(recipe.creator);
        content.addView(creator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        TextView creators = Ui.link(this, "Créateurs");
        creators.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseCreator();
            }
        });
        content.addView(creators, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyCreatorLink = Ui.link(this, "Copier le créateur");
        copyCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String name = creator.getText().toString().trim();
                if (name.startsWith("@")) name = name.substring(1).trim();
                if (name.length() == 0) {
                    Toast.makeText(EditActivity.this, "Créateur vide", Toast.LENGTH_SHORT).show();
                } else {
                    Ui.copy(EditActivity.this, "@" + name);
                    Toast.makeText(EditActivity.this, "Créateur copié", Toast.LENGTH_SHORT).show();
                }
            }
        });
        content.addView(copyCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView pasteCreatorLink = Ui.link(this, "Coller le créateur");
        pasteCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteCreator();
            }
        });
        content.addView(pasteCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView clearCreator = Ui.link(this, "Effacer le créateur");
        clearCreator.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                creator.setText("");
                creator.requestFocus();
            }
        });
        content.addView(clearCreator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView reuseCreatorLink = Ui.link(this, "Réutiliser un créateur");
        reuseCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                reuseCreator();
            }
        });
        content.addView(reuseCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView capitalizeCreatorLink = Ui.link(this, "Majuscule au début du créateur");
        capitalizeCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                capitalizeCreatorField();
            }
        });
        content.addView(capitalizeCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView creatorLengthLink = Ui.link(this, "Créateur très long");
        creatorLengthLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                checkCreatorLength();
            }
        });
        content.addView(creatorLengthLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));

        heading("Lien de la vidéo");
        videoLink = Ui.field(this, "https://... (facultatif)", false);
        videoLink.setText(recipe.link);
        content.addView(videoLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        TextView copyVideoLink = Ui.link(this, "Copier le lien");
        copyVideoLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyVideoLinkField();
            }
        });
        content.addView(copyVideoLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView pasteVideoLink = Ui.link(this, "Coller le lien");
        pasteVideoLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteVideoLinkField();
            }
        });
        content.addView(pasteVideoLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView clearVideoLink = Ui.link(this, "Effacer le lien");
        clearVideoLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                videoLink.setText("");
                videoLink.requestFocus();
            }
        });
        content.addView(clearVideoLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));

        heading("Ingrédients");
        ingredients = Ui.column(this);
        content.addView(ingredients);
        for (String s : recipe.ingredients) addRow(ingredients, s, false);
        adder("+ Ajouter un ingrédient", ingredients, false);
        TextView addSection = Ui.link(this, "+ Titre de section");
        addSection.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                EditText e = addRow(ingredients, "Nouveau titre :", false);
                e.requestFocus();
                e.setSelection(e.getText().length());
            }
        });
        content.addView(addSection, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView reuseIngredient = Ui.link(this, "Réutiliser un ingrédient");
        reuseIngredient.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                reuse(false);
            }
        });
        content.addView(reuseIngredient, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView doubleQuantities = Ui.link(this, "Doubler les quantités");
        doubleQuantities.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDouble();
            }
        });
        content.addView(doubleQuantities, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView halfQuantities = Ui.link(this, "Diviser les quantités par 2");
        halfQuantities.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmHalf();
            }
        });
        content.addView(halfQuantities, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView duplicates = Ui.link(this, "Ingrédients en double");
        duplicates.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showDuplicates();
            }
        });
        content.addView(duplicates, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView cleanSpaces = Ui.link(this, "Nettoyer les espaces");
        cleanSpaces.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cleanSpaces();
            }
        });
        content.addView(cleanSpaces, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView punctuation = Ui.link(this, "Nettoyer la ponctuation");
        punctuation.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cleanPunctuation();
            }
        });
        content.addView(punctuation, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView spaceCommasLink = Ui.link(this, "Ajouter des espaces après les virgules");
        spaceCommasLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                spaceAfterCommas();
            }
        });
        content.addView(spaceCommasLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView replaceWord = Ui.link(this, "Remplacer un mot");
        replaceWord.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                askReplace();
            }
        });
        content.addView(replaceWord, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView findWord = Ui.link(this, "Rechercher un mot");
        findWord.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                askFindWord();
            }
        });
        content.addView(findWord, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView clearIngredients = Ui.link(this, "Vider les ingrédients");
        clearIngredients.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearIngredients();
            }
        });
        content.addView(clearIngredients, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView pasteIngredients = Ui.link(this, "Coller des ingrédients");
        pasteIngredients.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteIngredients();
            }
        });
        content.addView(pasteIngredients, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView copyIngredientsLink = Ui.link(this, "Copier les ingrédients");
        copyIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyCurrentIngredients();
            }
        });
        content.addView(copyIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView removeEmpty = Ui.link(this, "Supprimer les lignes vides");
        removeEmpty.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                removeEmptyRows();
            }
        });
        content.addView(removeEmpty, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView sortIngredientsLink = Ui.link(this, "Trier les ingrédients");
        sortIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sortIngredients();
            }
        });
        content.addView(sortIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView removeDuplicates = Ui.link(this, "Supprimer les ingrédients en double");
        removeDuplicates.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmRemoveDuplicates();
            }
        });
        content.addView(removeDuplicates, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView invertIngredients = Ui.link(this, "Inverser les ingrédients");
        invertIngredients.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmInvertIngredients();
            }
        });
        content.addView(invertIngredients, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView capitalizeIngredientsLink = Ui.link(this, "Majuscule au début des ingrédients");
        capitalizeIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                capitalizeIngredients();
            }
        });
        content.addView(capitalizeIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stripBulletsLink = Ui.link(this, "Retirer les puces des ingrédients");
        stripBulletsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                stripIngredientBullets();
            }
        });
        content.addView(stripBulletsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView addBulletsLink = Ui.link(this, "Mettre des tirets devant les ingrédients");
        addBulletsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                addIngredientBullets();
            }
        });
        content.addView(addBulletsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView splitIngredientsLink = Ui.link(this, "Séparer les ingrédients par virgule");
        splitIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                splitIngredientsByComma();
            }
        });
        content.addView(splitIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView frenchDecimalsLink = Ui.link(this, "Décimales à la française");
        frenchDecimalsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                frenchDecimals();
            }
        });
        content.addView(frenchDecimalsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView fractionsLink = Ui.link(this, "Convertir les fractions en nombres");
        fractionsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                convertFractions();
            }
        });
        content.addView(fractionsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView longIngredientsLink = Ui.link(this, "Ingrédients très longs");
        longIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showLongIngredients();
            }
        });
        content.addView(longIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView shortIngredientsLink = Ui.link(this, "Ingrédients très courts");
        shortIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showShortIngredients();
            }
        });
        content.addView(shortIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView noQuantityLink = Ui.link(this, "Ingrédients sans quantité");
        noQuantityLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showIngredientsWithoutQuantity();
            }
        });
        content.addView(noQuantityLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView noQuantityCountLink = Ui.link(this, "Compter les ingrédients sans quantité");
        noQuantityCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countIngredientsWithoutQuantity();
            }
        });
        content.addView(noQuantityCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView lowercaseIngredientsLink = Ui.link(this, "Ingrédients qui commencent par une minuscule");
        lowercaseIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showIngredientsStartingLowercase();
            }
        });
        content.addView(lowercaseIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView lowercaseIngredientsCountLink = Ui.link(this, "Compter les ingrédients qui commencent par une minuscule");
        lowercaseIngredientsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countIngredientsStartingLowercase();
            }
        });
        content.addView(lowercaseIngredientsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView longIngredientsCountLink = Ui.link(this, "Compter les ingrédients très longs");
        longIngredientsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countLongIngredients();
            }
        });
        content.addView(longIngredientsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView quantityIngredientsCountLink = Ui.link(this, "Compter les ingrédients avec une quantité");
        quantityIngredientsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countIngredientsWithQuantity();
            }
        });
        content.addView(quantityIngredientsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView ingredientWordsLink = Ui.link(this, "Compter les mots des ingrédients");
        ingredientWordsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countIngredientWords();
            }
        });
        content.addView(ingredientWordsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView ingredientCharsLink = Ui.link(this, "Compter les caractères des ingrédients");
        ingredientCharsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countIngredientCharacters();
            }
        });
        content.addView(ingredientCharsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView uppercaseIngredientsLink = Ui.link(this, "Ingrédients écrits en majuscules");
        uppercaseIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showUppercaseIngredients();
            }
        });
        content.addView(uppercaseIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView uniqueIngredientsLink = Ui.link(this, "Compter les ingrédients uniques");
        uniqueIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countUniqueIngredients();
            }
        });
        content.addView(uniqueIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView sectionsLink = Ui.link(this, "Sections d'ingrédients");
        sectionsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showIngredientSections();
            }
        });
        content.addView(sectionsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView sectionsCountLink = Ui.link(this, "Compter les sections d'ingrédients");
        sectionsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countIngredientSections();
            }
        });
        content.addView(sectionsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView editableRowsCountLink = Ui.link(this, "Compter les lignes modifiables");
        editableRowsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countEditableRows();
            }
        });
        content.addView(editableRowsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));

        heading("Étapes");
        steps = Ui.column(this);
        content.addView(steps);
        for (String s : recipe.steps) addRow(steps, s, true);
        adder("+ Ajouter une étape", steps, true);
        TextView reuseStep = Ui.link(this, "Réutiliser une étape");
        reuseStep.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                reuse(true);
            }
        });
        content.addView(reuseStep, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView clearSteps = Ui.link(this, "Vider les étapes");
        clearSteps.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearSteps();
            }
        });
        content.addView(clearSteps, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView copyStepsLink = Ui.link(this, "Copier les étapes");
        copyStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyCurrentSteps();
            }
        });
        content.addView(copyStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView invertSteps = Ui.link(this, "Inverser les étapes");
        invertSteps.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmInvertSteps();
            }
        });
        content.addView(invertSteps, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView pasteStepsLink = Ui.link(this, "Coller des étapes");
        pasteStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteSteps();
            }
        });
        content.addView(pasteStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView capitalizeStepsLink = Ui.link(this, "Majuscule au début des étapes");
        capitalizeStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                capitalizeSteps();
            }
        });
        content.addView(capitalizeStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView numberStepsLink = Ui.link(this, "Numéroter les étapes");
        numberStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                numberSteps();
            }
        });
        content.addView(numberStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView unnumberStepsLink = Ui.link(this, "Retirer la numérotation des étapes");
        unnumberStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                removeStepNumbers();
            }
        });
        content.addView(unnumberStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stripStepBulletsLink = Ui.link(this, "Retirer les puces des étapes");
        stripStepBulletsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                stripStepBullets();
            }
        });
        content.addView(stripStepBulletsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView addStepBulletsLink = Ui.link(this, "Mettre des tirets devant les étapes");
        addStepBulletsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                addStepBullets();
            }
        });
        content.addView(addStepBulletsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsWithoutNumberLink = Ui.link(this, "Étapes sans numéro");
        stepsWithoutNumberLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showStepsWithoutNumber();
            }
        });
        content.addView(stepsWithoutNumberLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsWithoutFinalDotLink = Ui.link(this, "Étapes sans point final");
        stepsWithoutFinalDotLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showStepsWithoutFinalDot();
            }
        });
        content.addView(stepsWithoutFinalDotLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsWithoutFinalDotCountLink = Ui.link(this, "Compter les étapes sans point final");
        stepsWithoutFinalDotCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countStepsWithoutFinalDot();
            }
        });
        content.addView(stepsWithoutFinalDotCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsLowercaseLink = Ui.link(this, "Étapes qui commencent par une minuscule");
        stepsLowercaseLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showStepsStartingLowercase();
            }
        });
        content.addView(stepsLowercaseLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsUppercaseLink = Ui.link(this, "Étapes qui commencent par une majuscule");
        stepsUppercaseLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showStepsStartingUppercase();
            }
        });
        content.addView(stepsUppercaseLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsUppercaseCountLink = Ui.link(this, "Compter les étapes qui commencent par une majuscule");
        stepsUppercaseCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countStepsStartingUppercase();
            }
        });
        content.addView(stepsUppercaseCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsFinalDotCountLink = Ui.link(this, "Compter les étapes qui finissent par un point");
        stepsFinalDotCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countStepsWithFinalDot();
            }
        });
        content.addView(stepsFinalDotCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepsLowercaseCountLink = Ui.link(this, "Compter les étapes qui commencent par une minuscule");
        stepsLowercaseCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countStepsStartingLowercase();
            }
        });
        content.addView(stepsLowercaseCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView duplicateStepsLink = Ui.link(this, "Étapes en double");
        duplicateStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showDuplicateSteps();
            }
        });
        content.addView(duplicateStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView finalDotLink = Ui.link(this, "Ajouter un point à la fin des étapes");
        finalDotLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                addFinalDotsToSteps();
            }
        });
        content.addView(finalDotLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView longStepsLink = Ui.link(this, "Étapes très longues");
        longStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showLongSteps();
            }
        });
        content.addView(longStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView longStepsCountLink = Ui.link(this, "Compter les étapes très longues");
        longStepsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countLongSteps();
            }
        });
        content.addView(longStepsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView shortStepsLink = Ui.link(this, "Étapes très courtes");
        shortStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showShortSteps();
            }
        });
        content.addView(shortStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView durationStepsLink = Ui.link(this, "Étapes avec une durée");
        durationStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showStepsWithDuration();
            }
        });
        content.addView(durationStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView durationStepsCountLink = Ui.link(this, "Compter les étapes avec une durée");
        durationStepsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countStepsWithDuration();
            }
        });
        content.addView(durationStepsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView uniqueStepsLink = Ui.link(this, "Compter les étapes uniques");
        uniqueStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countUniqueSteps();
            }
        });
        content.addView(uniqueStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView stepCharsLink = Ui.link(this, "Compter les caractères des étapes");
        stepCharsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countStepCharacters();
            }
        });
        content.addView(stepCharsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView removeStepsDuplicates = Ui.link(this, "Supprimer les étapes en double");
        removeStepsDuplicates.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmRemoveDuplicateSteps();
            }
        });
        content.addView(removeStepsDuplicates, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        updateCounts();

        heading("Note");
        note = Ui.field(this, "Astuce ou souvenir (facultatif)", true);
        note.setText(recipe.note);
        content.addView(note, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        final TextView clearNote = Ui.link(this, "Effacer la note");
        final TextView noteWords = Ui.text(this, "", 15, Ui.GREY);
        boolean noteHasText = note.getText().toString().trim().length() > 0;
        clearNote.setVisibility(noteHasText ? View.VISIBLE : View.GONE);
        noteWords.setText(wordCountText(note.getText().toString()));
        noteWords.setVisibility(noteHasText ? View.VISIBLE : View.GONE);
        note.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                boolean has = s.toString().trim().length() > 0;
                clearNote.setVisibility(has ? View.VISIBLE : View.GONE);
                noteWords.setText(wordCountText(s.toString()));
                noteWords.setVisibility(has ? View.VISIBLE : View.GONE);
            }
        });
        clearNote.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearNote();
            }
        });
        content.addView(clearNote, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyNote = Ui.link(this, "Copier la note");
        copyNote.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copyCurrentNote();
            }
        });
        content.addView(copyNote, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView pasteNoteLink = Ui.link(this, "Coller la note");
        pasteNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pasteNote();
            }
        });
        content.addView(pasteNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView cleanNoteLink = Ui.link(this, "Nettoyer la note");
        cleanNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                cleanNote();
            }
        });
        content.addView(cleanNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView reuseNoteLink = Ui.link(this, "Réutiliser une note");
        reuseNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                reuseNote();
            }
        });
        content.addView(reuseNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView dateNoteLink = Ui.link(this, "Ajouter la date du jour");
        dateNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String day = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date());
                String current = note.getText().toString();
                if (current.length() > 0 && !current.endsWith("\n")) current += "\n";
                note.setText(current + day + " : ");
                note.setSelection(note.getText().length());
            }
        });
        content.addView(dateNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView noteCharsLink = Ui.link(this, "Compter les caractères de la note");
        noteCharsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                countNoteCharacters();
            }
        });
        content.addView(noteCharsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView capitalizeNoteLink = Ui.link(this, "Majuscule au début de la note");
        capitalizeNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                capitalizeNoteField();
            }
        });
        content.addView(capitalizeNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        content.addView(noteWords, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));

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
        TextView clearDetailsLink = Ui.link(this, "Effacer les détails");
        clearDetailsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearDetails();
            }
        });
        content.addView(clearDetailsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 6));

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

    private void confirmClearTitle() {
        if (title.getText().toString().trim().length() == 0) {
            Toast.makeText(this, "Le titre est déjà vide", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Effacer le titre ?")
                .setMessage("Le titre de la recette sera effacé.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        title.setText("");
                        title.requestFocus();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void checkTitleLength() {
        String t = title.getText().toString().trim();
        if (t.length() == 0) {
            Ui.message(this, "Titre vide", "Le titre est vide.");
            return;
        }
        if (t.length() > 80) {
            Ui.message(this, "Titre très long",
                    "Le titre fait " + t.length() + " caractères (plus de 80) : il est très long.");
        } else {
            Ui.message(this, "Titre raisonnable",
                    "Le titre fait " + t.length() + " caractères : longueur raisonnable.");
        }
    }

    private void verifyRecipe() {
        ArrayList<String> issues = new ArrayList<String>();
        String t = title.getText().toString().trim();
        if (t.length() == 0) issues.add("Le titre est vide.");
        if (t.length() > 80) issues.add("Le titre est très long (" + t.length() + " caractères).");
        ArrayList<String> ing = new ArrayList<String>();
        ArrayList<String> stp = new ArrayList<String>();
        read(ingredients, ing);
        read(steps, stp);
        int ingCount = 0;
        int noQty = 0;
        for (int i = 0; i < ing.size(); i++) {
            String s = ing.get(i).trim();
            if (s.length() == 0) continue;
            if (s.endsWith(":")) continue;
            ingCount++;
            if (!Character.isDigit(s.charAt(0))) noQty++;
        }
        int stepCount = 0;
        int longSteps = 0;
        for (int i = 0; i < stp.size(); i++) {
            String s = stp.get(i).trim();
            if (s.length() == 0) continue;
            stepCount++;
            if (s.length() > 300) longSteps++;
        }
        if (ingCount == 0) issues.add("Aucun ingrédient.");
        if (stepCount == 0) issues.add("Aucune étape.");
        int duplicates = duplicatesCount();
        if (duplicates > 0) {
            issues.add(duplicates + (duplicates > 1 ? " doublons" : " doublon")
                    + " dans les ingrédients ou les étapes.");
        }
        if (longSteps > 0) {
            issues.add(longSteps + (longSteps > 1 ? " étapes très longues" : " étape très longue")
                    + " (plus de 300 caractères).");
        }
        if (noQty > 0) {
            issues.add(noQty + (noQty > 1 ? " ingrédients sans quantité." : " ingrédient sans quantité."));
        }
        String l = videoLink.getText().toString().trim();
        if (l.length() > 0 && !l.toLowerCase(Locale.FRENCH).contains("tiktok")) {
            issues.add("Le lien ne ressemble pas à un lien TikTok.");
        }
        if (number(servings) <= 0) issues.add("Portions non renseignées.");
        if (number(prepMinutes) <= 0 && number(cookMinutes) <= 0) {
            issues.add("Temps de préparation et de cuisson non renseignés.");
        }
        if (issues.isEmpty()) {
            Ui.message(this, "Recette complète",
                    "Tout semble en ordre : titre, ingrédients, étapes, détails et lien.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < issues.size(); i++) sb.append("- ").append(issues.get(i)).append("\n");
        Ui.message(this, "À revoir", sb.toString().trim());
    }

    private static String cleanPunctuationText(String s) {
        String out = s.replaceAll("\\s+([,.;:!?])", "$1");
        out = out.replaceAll("([,.;:!?])(?=[\\p{L}])", "$1 ");
        return out.replaceAll("\\s+", " ").trim();
    }

    private static String cleanPunctuationLines(String s) {
        String[] lines = s.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append("\n");
            sb.append(cleanPunctuationText(lines[i]));
        }
        return sb.toString();
    }

    private int cleanPunctuationBox(LinearLayout box) {
        int changed = 0;
        for (int i = 0; i < box.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) box.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = cleanPunctuationLines(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        return changed;
    }

    private void cleanPunctuation() {
        int changed = cleanPunctuationBox(ingredients) + cleanPunctuationBox(steps);
        String before = note.getText().toString();
        String after = cleanPunctuationLines(before);
        if (!after.equals(before)) {
            note.setText(after);
            changed++;
        }
        if (changed == 0) {
            Toast.makeText(this, "Aucune ponctuation à nettoyer", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " lignes nettoyées" : " ligne nettoyée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static String spaceAfterCommasText(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            out.append(c);
            if (c != ',' && c != ';') continue;
            if (i + 1 >= s.length()) continue;
            char next = s.charAt(i + 1);
            if (Character.isWhitespace(next)) continue;
            boolean decimal = c == ',' && i > 0 && Character.isDigit(s.charAt(i - 1))
                    && Character.isDigit(next);
            if (!decimal) out.append(' ');
        }
        return out.toString();
    }

    private static String spaceAfterCommasLines(String s) {
        String[] lines = s.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append("\n");
            sb.append(spaceAfterCommasText(lines[i]));
        }
        return sb.toString();
    }

    private int spaceAfterCommasBox(LinearLayout box) {
        int changed = 0;
        for (int i = 0; i < box.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) box.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = spaceAfterCommasLines(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        return changed;
    }

    private void spaceAfterCommas() {
        int changed = spaceAfterCommasBox(ingredients) + spaceAfterCommasBox(steps);
        String before = note.getText().toString();
        String after = spaceAfterCommasLines(before);
        if (!after.equals(before)) {
            note.setText(after);
            changed++;
        }
        if (changed == 0) {
            Toast.makeText(this, "Déjà espacées", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " lignes modifiées" : " ligne modifiée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void askFindWord() {
        final EditText field = Ui.field(this, "Mot à chercher", false);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Rechercher un mot")
                .setView(field)
                .setPositiveButton("Chercher", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String word = field.getText().toString().trim();
                if (word.length() == 0) {
                    field.setError("Entrez un mot");
                    return;
                }
                dialog.dismiss();
                showFoundWord(word);
            }
        });
    }

    private static int countOccurrences(String text, String word) {
        if (text == null || word.length() == 0) return 0;
        String haystack = text.toLowerCase(Locale.FRENCH);
        String needle = word.toLowerCase(Locale.FRENCH);
        int count = 0;
        int from = 0;
        while (true) {
            int found = haystack.indexOf(needle, from);
            if (found < 0) break;
            count++;
            from = found + needle.length();
        }
        return count;
    }

    private void showFoundWord(String word) {
        ArrayList<String> ing = new ArrayList<String>();
        ArrayList<String> stp = new ArrayList<String>();
        read(ingredients, ing);
        read(steps, stp);
        int inTitle = countOccurrences(title.getText().toString(), word);
        int inCreator = countOccurrences(creator.getText().toString(), word);
        int inLink = countOccurrences(videoLink.getText().toString(), word);
        int inNote = countOccurrences(note.getText().toString(), word);
        int inIngredients = 0;
        int inIngLines = 0;
        for (int i = 0; i < ing.size(); i++) {
            int c = countOccurrences(ing.get(i), word);
            if (c > 0) {
                inIngredients += c;
                inIngLines++;
            }
        }
        int inSteps = 0;
        int inStepLines = 0;
        for (int i = 0; i < stp.size(); i++) {
            int c = countOccurrences(stp.get(i), word);
            if (c > 0) {
                inSteps += c;
                inStepLines++;
            }
        }
        int total = inTitle + inCreator + inLink + inNote + inIngredients + inSteps;
        if (total == 0) {
            Ui.message(this, "Aucun résultat",
                    "Le mot « " + word + " » n'apparaît pas dans cette recette.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("« ").append(word).append(" » apparaît ").append(total).append(" fois.\n\n");
        if (inTitle > 0) sb.append("Titre : ").append(inTitle).append("\n");
        if (inCreator > 0) sb.append("Créateur : ").append(inCreator).append("\n");
        if (inLink > 0) sb.append("Lien : ").append(inLink).append("\n");
        if (inNote > 0) sb.append("Note : ").append(inNote).append("\n");
        if (inIngredients > 0) {
            sb.append("Ingrédients : ").append(inIngredients).append(" (dans ").append(inIngLines)
                    .append(inIngLines > 1 ? " lignes)" : " ligne)").append("\n");
        }
        if (inSteps > 0) {
            sb.append("Étapes : ").append(inSteps).append(" (dans ").append(inStepLines)
                    .append(inStepLines > 1 ? " lignes)" : " ligne)");
        }
        Ui.message(this, "Rechercher un mot", sb.toString().trim());
    }

    private static int wordCount(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.length() == 0) return 0;
        return t.split("\\s+").length;
    }

    private void countRecipeWords() {
        ArrayList<String> ing = new ArrayList<String>();
        ArrayList<String> stp = new ArrayList<String>();
        read(ingredients, ing);
        read(steps, stp);
        StringBuilder ingText = new StringBuilder();
        String longest = "";
        String longestWhere = "";
        for (int i = 0; i < ing.size(); i++) {
            String s = ing.get(i) == null ? "" : ing.get(i);
            ingText.append(s).append("\n");
            String trimmed = s.trim();
            if (trimmed.length() > longest.length()) {
                longest = trimmed;
                longestWhere = "un ingrédient";
            }
        }
        StringBuilder stepText = new StringBuilder();
        for (int i = 0; i < stp.size(); i++) {
            String s = stp.get(i) == null ? "" : stp.get(i);
            stepText.append(s).append("\n");
            String trimmed = s.trim();
            if (trimmed.length() > longest.length()) {
                longest = trimmed;
                longestWhere = "une étape";
            }
        }
        String nt = note.getText().toString();
        if (nt.trim().length() > longest.length()) {
            longest = nt.trim();
            longestWhere = "la note";
        }
        int titleWords = wordCount(title.getText().toString());
        StringBuilder sb = new StringBuilder();
        sb.append("Titre : ").append(titleWords).append(titleWords > 1 ? " mots" : " mot").append("\n");
        sb.append("Ingrédients : ").append(wordCount(ingText.toString())).append("\n");
        sb.append("Étapes : ").append(wordCount(stepText.toString())).append("\n");
        sb.append("Note : ").append(wordCount(nt)).append("\n\n");
        if (longest.length() > 0) {
            String preview = longest.length() > 60 ? longest.substring(0, 60) + "…" : longest;
            sb.append("Ligne la plus longue : ").append(longest.length()).append(" caractères (")
                    .append(longestWhere).append(")\n").append(preview);
        }
        Ui.message(this, "Compter les mots", sb.toString().trim());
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

    private void chooseCreator() {
        ArrayList<String> names = new ArrayList<String>();
        List<Recipe> all = Store.all(this);
        for (int i = 0; i < all.size(); i++) {
            Recipe other = all.get(i);
            if (other.id.equals(recipe.id)) continue;
            String name = other.creator == null ? "" : other.creator.trim();
            if (name.length() > 0 && !names.contains(name)) names.add(name);
        }
        if (names.isEmpty()) {
            Ui.message(this, "Aucun créateur", "Aucune autre recette n'a de créateur enregistré.");
            return;
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        final String[] items = names.toArray(new String[names.size()]);
        new AlertDialog.Builder(this)
                .setTitle("Choisir un créateur")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        creator.setText(items[which]);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void reuse(final boolean step) {
        ArrayList<String> values = new ArrayList<String>();
        List<Recipe> all = Store.all(this);
        for (int i = 0; i < all.size(); i++) {
            Recipe other = all.get(i);
            if (other.id.equals(recipe.id)) continue;
            List<String> source = step ? other.steps : other.ingredients;
            for (int j = 0; j < source.size(); j++) {
                String s = source.get(j);
                if (s == null || s.trim().length() == 0) continue;
                if (!values.contains(s)) values.add(s);
            }
        }
        if (values.isEmpty()) {
            Ui.message(this, step ? "Aucune étape à réutiliser" : "Aucun ingrédient à réutiliser",
                    "Ajoutez d'abord une autre recette avec " + (step ? "des étapes." : "des ingrédients."));
            return;
        }
        Collections.sort(values, String.CASE_INSENSITIVE_ORDER);
        final String[] items = values.toArray(new String[values.size()]);
        new AlertDialog.Builder(this)
                .setTitle(step ? "Réutiliser une étape" : "Réutiliser un ingrédient")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        addRow(step ? steps : ingredients, items[which], step);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDouble() {
        boolean any = number(servings) > 0;
        for (int i = 0; i < ingredients.getChildCount() && !any; i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            if (doubleLeadingNumber(e.getText().toString()) != null) any = true;
        }
        if (!any) {
            Ui.message(this, "Rien à doubler",
                    "Aucun nombre au début des ingrédients et aucune portion renseignée.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Doubler les quantités ?")
                .setMessage("Les nombres au début des ingrédients et les portions seront multipliés par 2.")
                .setPositiveButton("Doubler", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        applyDouble();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void applyDouble() {
        int count = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String doubled = doubleLeadingNumber(e.getText().toString());
            if (doubled != null) {
                e.setText(doubled);
                count++;
            }
        }
        int p = number(servings);
        if (p > 0) {
            servings.setText(String.valueOf(p * 2));
            count++;
        }
        Toast.makeText(this, count > 1 ? "Quantités doublées" : "Quantité doublée", Toast.LENGTH_SHORT).show();
    }

    private static String doubleLeadingNumber(String s) {
        return scaleLeadingNumber(s, 2);
    }

    private static String scaleLeadingNumber(String s, double factor) {
        if (s == null) return null;
        int i = 0;
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        int start = i;
        boolean digit = false;
        int separators = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') {
                digit = true;
                i++;
            } else if ((ch == '.' || ch == ',') && separators == 0) {
                separators++;
                i++;
            } else {
                break;
            }
        }
        if (!digit) return null;
        String num = s.substring(start, i);
        boolean comma = num.indexOf(',') >= 0;
        try {
            double value = Double.parseDouble(num.replace(',', '.'));
            double scaled = value * factor;
            String out;
            if (scaled == Math.floor(scaled) && !Double.isInfinite(scaled)) {
                out = String.valueOf((long) scaled);
            } else {
                out = String.format(Locale.US, "%.2f", scaled);
                while (out.endsWith("0")) out = out.substring(0, out.length() - 1);
                if (out.endsWith(".")) out = out.substring(0, out.length() - 1);
                if (comma) out = out.replace('.', ',');
            }
            return s.substring(0, start) + out + s.substring(i);
        } catch (Exception ex) {
            return null;
        }
    }

    private void confirmHalf() {
        boolean any = number(servings) > 0;
        for (int i = 0; i < ingredients.getChildCount() && !any; i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            if (scaleLeadingNumber(e.getText().toString(), 0.5) != null) any = true;
        }
        if (!any) {
            Ui.message(this, "Rien à diviser",
                    "Aucun nombre au début des ingrédients et aucune portion renseignée.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Diviser les quantités par 2 ?")
                .setMessage("Les nombres au début des ingrédients et les portions seront divisés par 2.")
                .setPositiveButton("Diviser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        applyHalf();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void applyHalf() {
        int count = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String halved = scaleLeadingNumber(e.getText().toString(), 0.5);
            if (halved != null) {
                e.setText(halved);
                count++;
            }
        }
        int p = number(servings);
        if (p > 0) {
            servings.setText(String.valueOf(Math.max(1, p / 2)));
            count++;
        }
        Toast.makeText(this, count > 1 ? "Quantités divisées" : "Quantité divisée", Toast.LENGTH_SHORT).show();
    }

    private void showDuplicates() {
        ArrayList<String> values = new ArrayList<String>();
        ArrayList<String> keys = new ArrayList<String>();
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            values.add(s);
            keys.add(s.toLowerCase(Locale.FRENCH));
        }
        ArrayList<String> dups = new ArrayList<String>();
        ArrayList<Integer> counts = new ArrayList<Integer>();
        for (int i = 0; i < values.size(); i++) {
            boolean already = false;
            for (int k = 0; k < i; k++) {
                if (keys.get(k).equals(keys.get(i))) {
                    already = true;
                    break;
                }
            }
            if (already) continue;
            int count = 0;
            for (int j = 0; j < keys.size(); j++) {
                if (keys.get(j).equals(keys.get(i))) count++;
            }
            if (count > 1) {
                dups.add(values.get(i));
                counts.add(count);
            }
        }
        if (dups.isEmpty()) {
            Ui.message(this, "Aucun doublon", "Aucun ingrédient n'est présent plusieurs fois.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < dups.size(); i++) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("- ").append(dups.get(i)).append("  (x").append(counts.get(i)).append(")");
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients en double")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private static String rowText(View row) {
        return ((EditText) ((LinearLayout) row).getChildAt(0)).getText().toString();
    }

    private void sortIngredients() {
        if (ingredients == null || ingredients.getChildCount() < 2) {
            Ui.message(this, "Rien à trier", "Il faut au moins deux ingrédients.");
            return;
        }
        ArrayList<View> rows = new ArrayList<View>();
        for (int i = 0; i < ingredients.getChildCount(); i++) rows.add(ingredients.getChildAt(i));
        ArrayList<View> ordered = new ArrayList<View>();
        ArrayList<View> block = new ArrayList<View>();
        for (int i = 0; i < rows.size(); i++) {
            View row = rows.get(i);
            if (rowText(row).trim().endsWith(":")) {
                sortBlock(block, ordered);
                ordered.add(row);
            } else {
                block.add(row);
            }
        }
        sortBlock(block, ordered);
        boolean changed = false;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) != ordered.get(i)) {
                changed = true;
                break;
            }
        }
        if (!changed) {
            Toast.makeText(this, "Ingrédients déjà triés", Toast.LENGTH_SHORT).show();
            return;
        }
        ingredients.removeAllViews();
        for (int i = 0; i < ordered.size(); i++) {
            ingredients.addView(ordered.get(i), Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        }
        Toast.makeText(this, "Ingrédients triés", Toast.LENGTH_SHORT).show();
    }

    private static void sortBlock(ArrayList<View> block, ArrayList<View> out) {
        Collections.sort(block, new Comparator<View>() {
            public int compare(View a, View b) {
                return rowText(a).trim().toLowerCase(Locale.FRENCH)
                        .compareTo(rowText(b).trim().toLowerCase(Locale.FRENCH));
            }
        });
        out.addAll(block);
        block.clear();
    }

    private void confirmRemoveDuplicates() {
        if (ingredients == null || ingredients.getChildCount() < 2) {
            Ui.message(this, "Aucun doublon", "Aucun ingrédient n'est présent plusieurs fois.");
            return;
        }
        final ArrayList<View> toRemove = duplicateRows();
        if (toRemove.isEmpty()) {
            Ui.message(this, "Aucun doublon", "Aucun ingrédient n'est présent plusieurs fois.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les doublons ?")
                .setMessage(toRemove.size() + (toRemove.size() > 1
                        ? " lignes d'ingrédients en double seront supprimées."
                        : " ligne d'ingrédient en double sera supprimée."))
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        for (int i = 0; i < toRemove.size(); i++) ingredients.removeView(toRemove.get(i));
                        updateCounts();
                        Toast.makeText(EditActivity.this,
                                toRemove.size() + (toRemove.size() > 1 ? " doublons supprimés" : " doublon supprimé"),
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private ArrayList<View> duplicateRows() {
        ArrayList<View> dups = new ArrayList<View>();
        ArrayList<String> seen = new ArrayList<String>();
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            View row = ingredients.getChildAt(i);
            String s = rowText(row).trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            String key = s.toLowerCase(Locale.FRENCH);
            if (seen.contains(key)) dups.add(row);
            else seen.add(key);
        }
        return dups;
    }

    private void pasteSteps() {
        String clip = Ui.clipboard(this);
        if (clip == null || clip.trim().length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord des étapes dans le presse-papiers.");
            return;
        }
        String[] lines = clip.split("\\r?\\n");
        int added = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.startsWith("- ")) line = line.substring(2).trim();
            line = stripStepNumber(line);
            if (line.length() == 0) continue;
            addRow(steps, line, true);
            added++;
        }
        if (added == 0) {
            Toast.makeText(this, "Aucune ligne à coller", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, added + (added > 1 ? " étapes collées" : " étape collée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static String stripStepNumber(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) >= '0' && line.charAt(i) <= '9') i++;
        if (i > 0 && i < line.length()) {
            char ch = line.charAt(i);
            if (ch == '.' || ch == ')' || ch == '-') {
                String rest = line.substring(i + 1).trim();
                if (rest.length() > 0) return rest;
            }
        }
        return line;
    }

    private void copyCurrentNote() {
        String value = note == null ? "" : note.getText().toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucune note", "Écrivez d'abord une note.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Note copiée", Toast.LENGTH_SHORT).show();
    }

    private void capitalizeSteps() {
        if (steps == null) return;
        int changed = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = capitalizeFirst(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        if (changed == 0) {
            Toast.makeText(this, "Aucune majuscule à ajouter", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " étapes modifiées" : " étape modifiée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static String capitalizeFirst(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isWhitespace(ch)) continue;
            if (Character.isLetter(ch) && Character.isLowerCase(ch)) {
                return s.substring(0, i) + Character.toUpperCase(ch) + s.substring(i + 1);
            }
            return s;
        }
        return s;
    }

    private void confirmInvertIngredients() {
        if (ingredients == null || ingredients.getChildCount() < 2) {
            Ui.message(this, "Rien à inverser", "Il faut au moins deux ingrédients.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Inverser l'ordre des ingrédients ?")
                .setMessage("Le dernier ingrédient deviendra le premier.")
                .setPositiveButton("Inverser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        ArrayList<View> rows = new ArrayList<View>();
                        for (int i = 0; i < ingredients.getChildCount(); i++) rows.add(ingredients.getChildAt(i));
                        ingredients.removeAllViews();
                        for (int i = rows.size() - 1; i >= 0; i--) ingredients.addView(rows.get(i));
                        Toast.makeText(EditActivity.this, "Ingrédients inversés", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void capitalizeIngredients() {
        if (ingredients == null) return;
        int changed = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = capitalizeFirst(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        if (changed == 0) {
            Toast.makeText(this, "Aucune majuscule à ajouter", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " ingrédients modifiés" : " ingrédient modifié"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmRemoveDuplicateSteps() {
        if (steps == null || steps.getChildCount() < 2) {
            Ui.message(this, "Aucun doublon", "Aucune étape n'est présente plusieurs fois.");
            return;
        }
        final ArrayList<View> toRemove = duplicateStepRows();
        if (toRemove.isEmpty()) {
            Ui.message(this, "Aucun doublon", "Aucune étape n'est présente plusieurs fois.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les doublons ?")
                .setMessage(toRemove.size() + (toRemove.size() > 1
                        ? " lignes d'étapes en double seront supprimées."
                        : " ligne d'étape en double sera supprimée."))
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        for (int i = 0; i < toRemove.size(); i++) steps.removeView(toRemove.get(i));
                        updateCounts();
                        Toast.makeText(EditActivity.this,
                                toRemove.size() + (toRemove.size() > 1 ? " doublons supprimés" : " doublon supprimé"),
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private ArrayList<View> duplicateStepRows() {
        ArrayList<View> dups = new ArrayList<View>();
        ArrayList<String> seen = new ArrayList<String>();
        for (int i = 0; i < steps.getChildCount(); i++) {
            View row = steps.getChildAt(i);
            String s = rowText(row).trim();
            if (s.length() == 0) continue;
            String key = s.toLowerCase(Locale.FRENCH);
            if (seen.contains(key)) dups.add(row);
            else seen.add(key);
        }
        return dups;
    }

    private void pasteNote() {
        final String clip = Ui.clipboard(this);
        if (clip == null || clip.trim().length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord un texte dans le presse-papiers.");
            return;
        }
        if (note.getText().toString().trim().length() > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer la note ?")
                    .setMessage("Le texte actuel de la note sera remplacé par le presse-papiers.")
                    .setPositiveButton("Coller", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            note.setText(clip);
                            Toast.makeText(EditActivity.this, "Note collée", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        note.setText(clip);
        Toast.makeText(this, "Note collée", Toast.LENGTH_SHORT).show();
    }

    private static String wordCountText(String s) {
        String value = s == null ? "" : s.trim();
        if (value.length() == 0) return "";
        int words = value.split("\\s+").length;
        return words + (words > 1 ? " mots" : " mot");
    }

    private static String charCountText(String s) {
        String value = s == null ? "" : s.trim();
        if (value.length() == 0) return "";
        return value.length() + (value.length() > 1 ? " caractères" : " caractère");
    }

    private void copyCurrentTitle() {
        String value = title == null ? "" : title.getText().toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun titre", "Écrivez d'abord un titre.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Titre copié", Toast.LENGTH_SHORT).show();
    }

    private void pasteTitle() {
        final String clip = Ui.clipboard(this);
        if (clip == null || clip.trim().length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord un titre dans le presse-papiers.");
            return;
        }
        final String value = clip.trim();
        if (title.getText().toString().trim().length() > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer le titre ?")
                    .setMessage("Le titre actuel sera remplacé par le presse-papiers.")
                    .setPositiveButton("Coller", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            title.setText(value);
                            Toast.makeText(EditActivity.this, "Titre collé", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        title.setText(value);
        Toast.makeText(this, "Titre collé", Toast.LENGTH_SHORT).show();
    }

    private void pasteCreator() {
        final String clip = Ui.clipboard(this);
        if (clip == null || clip.trim().length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord un nom dans le presse-papiers.");
            return;
        }
        String value = clip.trim();
        if (value.startsWith("@")) value = value.substring(1).trim();
        if (value.length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord un nom dans le presse-papiers.");
            return;
        }
        final String name = value;
        if (creator.getText().toString().trim().length() > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer le créateur ?")
                    .setMessage("Le créateur actuel sera remplacé par le presse-papiers.")
                    .setPositiveButton("Coller", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            creator.setText(name);
                            Toast.makeText(EditActivity.this, "Créateur collé", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        creator.setText(name);
        Toast.makeText(this, "Créateur collé", Toast.LENGTH_SHORT).show();
    }

    private void copyVideoLinkField() {
        String value = videoLink == null ? "" : videoLink.getText().toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun lien", "Le champ du lien est vide.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Lien copié", Toast.LENGTH_SHORT).show();
    }

    private void pasteVideoLinkField() {
        final String clip = Ui.clipboard(this);
        if (clip == null || clip.trim().length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord un lien dans le presse-papiers.");
            return;
        }
        final String value = clip.trim();
        if (videoLink.getText().toString().trim().length() > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer le lien ?")
                    .setMessage("Le lien actuel sera remplacé par le presse-papiers.")
                    .setPositiveButton("Coller", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            videoLink.setText(value);
                            Toast.makeText(EditActivity.this, "Lien collé", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        videoLink.setText(value);
        Toast.makeText(this, "Lien collé", Toast.LENGTH_SHORT).show();
    }

    private void cleanNote() {
        if (note == null) return;
        String before = note.getText().toString();
        String[] lines = before.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append("\n");
            sb.append(lines[i].replaceAll("\\s+", " ").trim());
        }
        String after = sb.toString();
        if (after.equals(before)) {
            Toast.makeText(this, "Aucun espace en trop", Toast.LENGTH_SHORT).show();
            return;
        }
        note.setText(after);
        Toast.makeText(this, "Note nettoyée", Toast.LENGTH_SHORT).show();
    }

    private void reuseNote() {
        final ArrayList<String> notes = new ArrayList<String>();
        ArrayList<String> labels = new ArrayList<String>();
        List<Recipe> all = Store.all(this);
        for (int i = 0; i < all.size(); i++) {
            Recipe other = all.get(i);
            if (other.id.equals(recipe.id)) continue;
            String value = other.note == null ? "" : other.note.trim();
            if (value.length() == 0 || notes.contains(value)) continue;
            notes.add(value);
            String preview = value.length() > 40 ? value.substring(0, 40) + "…" : value;
            labels.add(other.title + " : " + preview);
        }
        if (notes.isEmpty()) {
            Ui.message(this, "Aucune note à réutiliser", "Aucune autre recette n'a de note enregistrée.");
            return;
        }
        final String[] items = labels.toArray(new String[labels.size()]);
        new AlertDialog.Builder(this)
                .setTitle("Réutiliser une note")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        applyReusedNote(notes.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void applyReusedNote(final String value) {
        if (note.getText().toString().trim().length() > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer la note ?")
                    .setMessage("Le texte actuel de la note sera remplacé.")
                    .setPositiveButton("Remplacer", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            note.setText(value);
                            Toast.makeText(EditActivity.this, "Note reprise", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        note.setText(value);
        Toast.makeText(this, "Note reprise", Toast.LENGTH_SHORT).show();
    }

    private void numberSteps() {
        if (steps == null) return;
        int changed = 0;
        int n = 1;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString();
            if (s.trim().length() == 0) continue;
            if (stripStepNumber(s).equals(s)) {
                e.setText(n + ". " + s);
                changed++;
            }
            n++;
        }
        if (changed == 0) {
            Toast.makeText(this, "Étapes déjà numérotées", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " étapes numérotées" : " étape numérotée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void removeStepNumbers() {
        if (steps == null) return;
        int changed = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = stripStepNumber(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        if (changed == 0) {
            Toast.makeText(this, "Aucune numérotation", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " étapes modifiées" : " étape modifiée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void stripIngredientBullets() {
        if (ingredients == null) return;
        int changed = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = stripBullet(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        if (changed == 0) {
            Toast.makeText(this, "Aucune puce", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " lignes modifiées" : " ligne modifiée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static String stripBullet(String s) {
        String t = s == null ? "" : s.trim();
        String[] prefixes = {"- ", "– ", "• ", "* "};
        for (int i = 0; i < prefixes.length; i++) {
            if (t.startsWith(prefixes[i])) return t.substring(prefixes[i].length()).trim();
        }
        if (t.equals("-") || t.equals("–") || t.equals("•") || t.equals("*")) return "";
        return s;
    }

    private void addIngredientBullets() {
        if (ingredients == null) return;
        int changed = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            if (!stripBullet(s).equals(s)) continue;
            e.setText("- " + s);
            changed++;
        }
        Toast.makeText(this, changed == 0 ? "Déjà tous en tirets"
                : changed + (changed > 1 ? " lignes modifiées" : " ligne modifiée"), Toast.LENGTH_SHORT).show();
    }

    private void splitIngredientsByComma() {
        if (ingredients == null) return;
        ArrayList<String> out = new ArrayList<String>();
        int changed = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":") || (s.indexOf(',') < 0 && s.indexOf(';') < 0)) {
                out.add(s);
                continue;
            }
            String[] parts = s.split("[,;]");
            ArrayList<String> kept = new ArrayList<String>();
            for (int j = 0; j < parts.length; j++) {
                String p = parts[j].trim();
                if (p.length() > 0) kept.add(p);
            }
            if (kept.size() <= 1) {
                out.add(s);
            } else {
                out.addAll(kept);
                changed++;
            }
        }
        if (changed == 0) {
            Toast.makeText(this, "Rien à séparer", Toast.LENGTH_SHORT).show();
            return;
        }
        ingredients.removeAllViews();
        for (int i = 0; i < out.size(); i++) addRow(ingredients, out.get(i), false);
        Toast.makeText(this, changed + (changed > 1 ? " lignes séparées" : " ligne séparée"),
                Toast.LENGTH_SHORT).show();
    }

    private void stripStepBullets() {
        if (steps == null) return;
        int changed = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = stripBullet(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        Toast.makeText(this, changed == 0 ? "Aucune puce"
                : changed + (changed > 1 ? " étapes modifiées" : " étape modifiée"), Toast.LENGTH_SHORT).show();
    }

    private void addStepBullets() {
        if (steps == null) return;
        int changed = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim();
            if (s.length() == 0) continue;
            if (!stripBullet(s).equals(s)) continue;
            e.setText("- " + s);
            changed++;
        }
        Toast.makeText(this, changed == 0 ? "Déjà toutes en tirets"
                : changed + (changed > 1 ? " étapes modifiées" : " étape modifiée"), Toast.LENGTH_SHORT).show();
    }

    private void showStepsWithoutFinalDot() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            char last = s.charAt(s.length() - 1);
            if (last == '.' || last == '!' || last == '?' || last == '…') continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Étape " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Étapes ponctuées", "Toutes les étapes se terminent par un point.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes sans point final")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showStepsStartingLowercase() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            char first = s.charAt(0);
            if (!Character.isLetter(first) || !Character.isLowerCase(first)) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Étape " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Étapes en majuscule", "Toutes les étapes commencent par une majuscule.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes qui commencent par une minuscule")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showIngredientsStartingLowercase() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            n++;
            char first = s.charAt(0);
            if (!Character.isLetter(first) || !Character.isLowerCase(first)) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Ingrédient " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Ingrédients en majuscule", "Tous les ingrédients commencent par une majuscule.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients qui commencent par une minuscule")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showDuplicateSteps() {
        if (steps == null) return;
        ArrayList<String> texts = new ArrayList<String>();
        ArrayList<String> lower = new ArrayList<String>();
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            texts.add(s);
            lower.add(s.toLowerCase());
        }
        ArrayList<String> seen = new ArrayList<String>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texts.size(); i++) {
            String key = lower.get(i);
            if (seen.contains(key)) continue;
            int count = 0;
            for (int j = 0; j < lower.size(); j++) {
                if (lower.get(j).equals(key)) count++;
            }
            if (count > 1) {
                seen.add(key);
                String shortText = texts.get(i).length() > 60 ? texts.get(i).substring(0, 60) + "…" : texts.get(i);
                if (sb.length() > 0) sb.append("\n");
                sb.append("- ").append(shortText).append(" (").append(count).append(" fois)");
            }
        }
        if (seen.isEmpty()) {
            Ui.message(this, "Étapes en double", "Aucune étape en double.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes en double")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showStepsWithoutNumber() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            if (!stripStepNumber(s).equals(s)) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Étape " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Étapes numérotées", "Toutes les étapes commencent par un numéro.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes sans numéro")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void addFinalDotsToSteps() {
        if (steps == null) return;
        int changed = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim();
            if (s.length() == 0) continue;
            char last = s.charAt(s.length() - 1);
            if (last == '.' || last == '!' || last == '?') continue;
            e.setText(s + ".");
            changed++;
        }
        Toast.makeText(this, changed == 0 ? "Étapes déjà ponctuées"
                : changed + (changed > 1 ? " étapes modifiées" : " étape modifiée"), Toast.LENGTH_SHORT).show();
    }

    private void reuseCreator() {
        final ArrayList<String> names = new ArrayList<String>();
        List<Recipe> all = Store.all(this);
        for (int i = 0; i < all.size(); i++) {
            Recipe other = all.get(i);
            if (other.id.equals(recipe.id)) continue;
            String value = other.creator == null ? "" : other.creator.trim();
            if (value.length() == 0) continue;
            boolean known = false;
            for (int j = 0; j < names.size(); j++) {
                if (names.get(j).equalsIgnoreCase(value)) {
                    known = true;
                    break;
                }
            }
            if (!known) names.add(value);
        }
        if (names.isEmpty()) {
            Ui.message(this, "Aucun créateur à réutiliser",
                    "Aucune autre recette n'a de créateur enregistré.");
            return;
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        final String[] items = names.toArray(new String[names.size()]);
        new AlertDialog.Builder(this)
                .setTitle("Réutiliser un créateur")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        applyReusedCreator(items[which]);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void applyReusedCreator(final String value) {
        String current = creator.getText().toString().trim();
        if (current.startsWith("@")) current = current.substring(1).trim();
        if (current.length() > 0 && !current.equalsIgnoreCase(value)) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer le créateur ?")
                    .setMessage("Le créateur actuel sera remplacé par « " + value + " ».")
                    .setPositiveButton("Remplacer", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            creator.setText(value);
                            Toast.makeText(EditActivity.this, "Créateur repris", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        creator.setText(value);
        Toast.makeText(this, "Créateur repris", Toast.LENGTH_SHORT).show();
    }

    private void countEmptyLines() {
        int emptyIngredients = countEmpty(ingredients);
        int emptySteps = countEmpty(steps);
        int total = emptyIngredients + emptySteps;
        if (total == 0) {
            Ui.message(this, "Lignes vides", "Aucune ligne vide dans les ingrédients ni les étapes.");
            return;
        }
        String message = emptyIngredients + (emptyIngredients > 1 ? " ingrédients vides"
                : " ingrédient vide") + " et " + emptySteps + (emptySteps > 1 ? " étapes vides."
                : " étape vide.");
        Ui.message(this, "Lignes vides", message);
    }

    private void countNoteCharacters() {
        if (note == null) return;
        String value = note.getText().toString();
        if (value.trim().length() == 0) {
            Ui.message(this, "Note vide", "La note ne contient aucun texte.");
            return;
        }
        int chars = value.length();
        int lines = value.split("\n", -1).length;
        Ui.message(this, "Caractères de la note", chars + (chars > 1 ? " caractères" : " caractère")
                + " sur " + lines + (lines > 1 ? " lignes." : " ligne."));
    }

    private void showShortIngredients() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            if (s.endsWith(":") || s.length() > 3) continue;
            items.add("- Ingrédient " + n + " : " + s);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucun ingrédient très court",
                    "Aucun ingrédient ne fait 3 caractères ou moins.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients très courts")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showShortSteps() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.length() > 25) continue;
            items.add("- Étape " + (i + 1) + " (" + s.length() + " caractères) : " + s);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucune étape très courte",
                    "Aucune étape ne fait 25 caractères ou moins.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes très courtes")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showUppercaseIngredients() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            if (s.endsWith(":")) continue;
            int letters = 0;
            boolean lower = false;
            for (int j = 0; j < s.length(); j++) {
                char ch = s.charAt(j);
                if (Character.isLetter(ch)) {
                    letters++;
                    if (Character.isLowerCase(ch)) lower = true;
                }
            }
            if (letters < 2 || lower) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Ingrédient " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucun ingrédient en majuscules",
                    "Aucun ingrédient n'est écrit entièrement en majuscules.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients écrits en majuscules")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void countUniqueIngredients() {
        if (ingredients == null) return;
        ArrayList<String> keys = new ArrayList<String>();
        int total = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            total++;
            String key = s.replaceAll("\\s+", " ").toLowerCase(Locale.FRENCH);
            if (!keys.contains(key)) keys.add(key);
        }
        if (total == 0) {
            Ui.message(this, "Aucun ingrédient", "La recette n'a aucun ingrédient.");
            return;
        }
        int unique = keys.size();
        int dups = total - unique;
        String message = total + (total > 1 ? " ingrédients au total, " : " ingrédient au total, ")
                + unique + (unique > 1 ? " uniques" : " unique");
        if (dups == 0) message += " et aucun doublon.";
        else message += " et " + dups + (dups > 1 ? " doublons." : " doublon.");
        Ui.message(this, "Ingrédients uniques", message);
    }

    private void countUniqueSteps() {
        if (steps == null) return;
        ArrayList<String> keys = new ArrayList<String>();
        int total = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            String key = s.replaceAll("\\s+", " ").toLowerCase(Locale.FRENCH);
            if (!keys.contains(key)) keys.add(key);
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "La recette n'a aucune étape.");
            return;
        }
        int unique = keys.size();
        int dups = total - unique;
        String message = total + (total > 1 ? " étapes au total, " : " étape au total, ")
                + unique + (unique > 1 ? " uniques" : " unique");
        if (dups == 0) message += " et aucun doublon.";
        else message += " et " + dups + (dups > 1 ? " doublons." : " doublon.");
        Ui.message(this, "Étapes uniques", message);
    }

    private void showIngredientSections() {
        if (ingredients == null) return;
        ArrayList<String> titles = new ArrayList<String>();
        ArrayList<Integer> counts = new ArrayList<Integer>();
        String currentTitle = null;
        int count = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            if (s.endsWith(":")) {
                if (currentTitle != null) {
                    titles.add(currentTitle);
                    counts.add(count);
                }
                String title = s.substring(0, s.length() - 1).trim();
                if (title.length() == 0) title = "(sans titre)";
                if (title.length() > 60) title = title.substring(0, 60) + "…";
                currentTitle = title;
                count = 0;
            } else if (currentTitle != null) {
                count++;
            }
        }
        if (currentTitle != null) {
            titles.add(currentTitle);
            counts.add(count);
        }
        if (titles.isEmpty()) {
            Ui.message(this, "Aucune section",
                    "La recette n'a aucun titre de section terminé par deux-points.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < titles.size(); i++) {
            if (i > 0) sb.append("\n");
            int c = counts.get(i);
            sb.append("- ").append(titles.get(i)).append(" : ").append(c)
                    .append(c > 1 ? " ingrédients" : " ingrédient");
        }
        new AlertDialog.Builder(this)
                .setTitle("Sections d'ingrédients")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private static boolean hasMinutesDuration(String s) {
        if (s == null) return false;
        String lower = s.toLowerCase(Locale.FRENCH);
        int i = 0;
        while (i < lower.length()) {
            char ch = lower.charAt(i);
            if (!Character.isDigit(ch)) {
                i++;
                continue;
            }
            while (i < lower.length() && Character.isDigit(lower.charAt(i))) i++;
            int k = i;
            while (k < lower.length() && Character.isWhitespace(lower.charAt(k))) k++;
            if (lower.startsWith("min", k)) {
                int end = k + 3;
                if (end >= lower.length() || !Character.isLetter(lower.charAt(end))) return true;
                if (lower.charAt(end) == 's'
                        && (end + 1 >= lower.length() || !Character.isLetter(lower.charAt(end + 1)))) return true;
                if (lower.startsWith("ute", end)) {
                    int e2 = end + 3;
                    if (e2 >= lower.length() || !Character.isLetter(lower.charAt(e2))) return true;
                    if (lower.charAt(e2) == 's'
                            && (e2 + 1 >= lower.length() || !Character.isLetter(lower.charAt(e2 + 1)))) return true;
                }
            }
        }
        return false;
    }

    private void showStepsWithDuration() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            if (!hasMinutesDuration(s)) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Étape " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucune durée",
                    "Aucune étape ne contient de durée en minutes.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes avec une durée")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void cleanTitleAndCreator() {
        int changed = 0;
        if (title != null) {
            String before = title.getText().toString();
            String after = before.replaceAll("\\s+", " ").trim();
            if (!after.equals(before)) {
                title.setText(after);
                changed++;
            }
        }
        if (creator != null) {
            String before = creator.getText().toString();
            String after = before.replaceAll("\\s+", " ").trim();
            if (!after.equals(before)) {
                creator.setText(after);
                changed++;
            }
        }
        Toast.makeText(this, changed == 0 ? "Aucun espace en trop" : "Titre et créateur nettoyés",
                Toast.LENGTH_SHORT).show();
    }

    private void reuseTitle() {
        final ArrayList<String> titles = new ArrayList<String>();
        List<Recipe> all = Store.all(this);
        for (int i = 0; i < all.size(); i++) {
            Recipe other = all.get(i);
            if (other.id.equals(recipe.id)) continue;
            String value = other.title == null ? "" : other.title.trim();
            if (value.length() == 0 || titles.contains(value)) continue;
            titles.add(value);
        }
        if (titles.isEmpty()) {
            Ui.message(this, "Aucun titre à réutiliser", "Aucune autre recette n'a de titre enregistré.");
            return;
        }
        Collections.sort(titles, String.CASE_INSENSITIVE_ORDER);
        final String[] items = titles.toArray(new String[titles.size()]);
        new AlertDialog.Builder(this)
                .setTitle("Réutiliser un titre")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        applyReusedTitle(titles.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void applyReusedTitle(final String value) {
        if (title.getText().toString().trim().length() > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Remplacer le titre ?")
                    .setMessage("Le titre actuel sera remplacé par « " + value + " ».")
                    .setPositiveButton("Remplacer", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            title.setText(value);
                            Toast.makeText(EditActivity.this, "Titre repris", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
            return;
        }
        title.setText(value);
        Toast.makeText(this, "Titre repris", Toast.LENGTH_SHORT).show();
    }

    private void capitalizeTitleField() {
        if (title == null) return;
        String before = title.getText().toString();
        if (before.trim().length() == 0) {
            Toast.makeText(this, "Titre vide", Toast.LENGTH_SHORT).show();
            return;
        }
        String after = capitalizeFirst(before);
        if (after.equals(before)) {
            Toast.makeText(this, "Titre déjà corrigé", Toast.LENGTH_SHORT).show();
            return;
        }
        title.setText(after);
        Toast.makeText(this, "Titre corrigé", Toast.LENGTH_SHORT).show();
    }

    private void capitalizeCreatorField() {
        if (creator == null) return;
        String before = creator.getText().toString();
        if (before.trim().length() == 0) {
            Toast.makeText(this, "Créateur vide", Toast.LENGTH_SHORT).show();
            return;
        }
        String after = capitalizeFirst(before);
        if (after.equals(before)) {
            Toast.makeText(this, "Créateur déjà corrigé", Toast.LENGTH_SHORT).show();
            return;
        }
        creator.setText(after);
        Toast.makeText(this, "Créateur corrigé", Toast.LENGTH_SHORT).show();
    }

    private void checkCreatorLength() {
        if (creator == null) return;
        String value = creator.getText().toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Créateur vide", "Aucun créateur saisi.");
            return;
        }
        if (value.length() > 50) {
            Ui.message(this, "Créateur très long", "Le créateur comporte " + value.length()
                    + " caractères, ce qui dépasse 50 caractères.");
        } else {
            Ui.message(this, "Créateur très long", "Le créateur comporte " + value.length()
                    + (value.length() > 1 ? " caractères" : " caractère")
                    + ", ce qui est de longueur raisonnable.");
        }
    }

    private void capitalizeNoteField() {
        if (note == null) return;
        String before = note.getText().toString();
        if (before.trim().length() == 0) {
            Toast.makeText(this, "Note vide", Toast.LENGTH_SHORT).show();
            return;
        }
        String after = capitalizeFirst(before);
        if (after.equals(before)) {
            Toast.makeText(this, "Note déjà corrigée", Toast.LENGTH_SHORT).show();
            return;
        }
        note.setText(after);
        Toast.makeText(this, "Note corrigée", Toast.LENGTH_SHORT).show();
    }

    private void showStepsStartingUppercase() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            char first = s.charAt(0);
            if (!Character.isLetter(first) || !Character.isUpperCase(first)) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Étape " + n + " : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Étapes en minuscule", "Aucune étape ne commence par une majuscule.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes qui commencent par une majuscule")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void countStepsStartingUppercase() {
        if (steps == null) return;
        int total = 0;
        int upper = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            char first = s.charAt(0);
            if (Character.isLetter(first) && Character.isUpperCase(first)) upper++;
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        Ui.message(this, "Étapes en majuscule", upper + (upper > 1 ? " étapes commencent par une majuscule sur "
                : " étape commence par une majuscule sur ") + total + (total > 1 ? " étapes." : " étape."));
    }

    private void countIngredientsStartingLowercase() {
        if (ingredients == null) return;
        int total = 0;
        int lower = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            total++;
            char first = s.charAt(0);
            if (Character.isLetter(first) && Character.isLowerCase(first)) lower++;
        }
        if (total == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        if (lower == 0) {
            Ui.message(this, "Ingrédients en minuscule",
                    "Tous les ingrédients commencent par une majuscule sur " + total
                            + (total > 1 ? " ingrédients." : " ingrédient."));
            return;
        }
        Ui.message(this, "Ingrédients en minuscule", lower + (lower > 1 ? " ingrédients commencent par une minuscule sur "
                : " ingrédient commence par une minuscule sur ") + total + (total > 1 ? " ingrédients." : " ingrédient."));
    }

    private void countLongIngredients() {
        if (ingredients == null) return;
        int total = 0;
        int longOnes = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            total++;
            if (s.length() > 100) longOnes++;
        }
        if (total == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        if (longOnes == 0) {
            Ui.message(this, "Ingrédients très longs", "Aucun ingrédient ne dépasse 100 caractères sur " + total
                    + (total > 1 ? " ingrédients." : " ingrédient."));
            return;
        }
        Ui.message(this, "Ingrédients très longs", longOnes + (longOnes > 1 ? " ingrédients dépassent 100 caractères sur "
                : " ingrédient dépasse 100 caractères sur ") + total + (total > 1 ? " ingrédients." : " ingrédient."));
    }

    private void countStepsWithoutFinalDot() {
        if (steps == null) return;
        int total = 0;
        int missing = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            char last = s.charAt(s.length() - 1);
            if (last == '.' || last == '!' || last == '?' || last == '…') continue;
            missing++;
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        if (missing == 0) {
            Ui.message(this, "Étapes sans point final",
                    "Toutes les étapes se terminent par un point sur " + total + (total > 1 ? " étapes." : " étape."));
            return;
        }
        Ui.message(this, "Étapes sans point final", missing + (missing > 1 ? " étapes n'ont pas de point final sur "
                : " étape n'a pas de point final sur ") + total + (total > 1 ? " étapes." : " étape."));
    }

    private void countLongSteps() {
        if (steps == null) return;
        int total = 0;
        int longOnes = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            if (s.length() > 300) longOnes++;
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        if (longOnes == 0) {
            Ui.message(this, "Étapes très longues", "Aucune étape ne dépasse 300 caractères sur " + total
                    + (total > 1 ? " étapes." : " étape."));
            return;
        }
        Ui.message(this, "Étapes très longues", longOnes + (longOnes > 1 ? " étapes dépassent 300 caractères sur "
                : " étape dépasse 300 caractères sur ") + total + (total > 1 ? " étapes." : " étape."));
    }

    private void countStepsWithDuration() {
        if (steps == null) return;
        int total = 0;
        int withDuration = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            if (hasMinutesDuration(s)) withDuration++;
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        if (withDuration == 0) {
            Ui.message(this, "Étapes avec une durée", "Aucune étape ne contient de durée en minutes sur " + total
                    + (total > 1 ? " étapes." : " étape."));
            return;
        }
        Ui.message(this, "Étapes avec une durée", withDuration + (withDuration > 1 ? " étapes contiennent une durée sur "
                : " étape contient une durée sur ") + total + (total > 1 ? " étapes." : " étape."));
    }

    private void countIngredientsWithoutQuantity() {
        if (ingredients == null) return;
        int total = 0;
        int missing = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            total++;
            char ch = s.charAt(0);
            if (ch >= '0' && ch <= '9') continue;
            missing++;
        }
        if (total == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        if (missing == 0) {
            Ui.message(this, "Ingrédients sans quantité",
                    "Tous les ingrédients ont une quantité sur " + total + (total > 1 ? " ingrédients." : " ingrédient."));
            return;
        }
        Ui.message(this, "Ingrédients sans quantité", missing + (missing > 1 ? " ingrédients sans quantité sur "
                : " ingrédient sans quantité sur ") + total + (total > 1 ? " ingrédients." : " ingrédient."));
    }

    private void countIngredientsWithQuantity() {
        if (ingredients == null) return;
        int total = 0;
        int withQuantity = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            total++;
            char ch = s.charAt(0);
            if (ch >= '0' && ch <= '9') withQuantity++;
        }
        if (total == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        if (withQuantity == 0) {
            Ui.message(this, "Ingrédients avec une quantité",
                    "Aucun ingrédient ne commence par un nombre sur " + total
                            + (total > 1 ? " ingrédients." : " ingrédient."));
            return;
        }
        Ui.message(this, "Ingrédients avec une quantité", withQuantity + (withQuantity > 1 ? " ingrédients ont une quantité sur "
                : " ingrédient a une quantité sur ") + total + (total > 1 ? " ingrédients." : " ingrédient."));
    }

    private void countIngredientWords() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        int total = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            n++;
            int words = s.split("\\s+").length;
            total += words;
            items.add("- Ingrédient " + n + " : " + words + (words > 1 ? " mots" : " mot"));
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucun ingrédient", "La recette n'a aucun ingrédient.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        sb.append("\n\nTotal : ").append(total).append(total > 1 ? " mots" : " mot");
        new AlertDialog.Builder(this)
                .setTitle("Mots des ingrédients")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void countIngredientCharacters() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        int total = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            n++;
            total += s.length();
            items.add("- Ingrédient " + n + " : " + s.length() + (s.length() > 1 ? " caractères" : " caractère"));
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucun ingrédient", "La recette n'a aucun ingrédient.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        sb.append("\n\nTotal : ").append(total).append(total > 1 ? " caractères" : " caractère");
        new AlertDialog.Builder(this)
                .setTitle("Caractères des ingrédients")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void countStepsWithFinalDot() {
        if (steps == null) return;
        int total = 0;
        int withDot = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            char last = s.charAt(s.length() - 1);
            if (last == '.' || last == '!' || last == '?' || last == '…') withDot++;
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        if (withDot == 0) {
            Ui.message(this, "Étapes avec un point final", "Aucune étape ne se termine par un point sur " + total
                    + (total > 1 ? " étapes." : " étape."));
            return;
        }
        Ui.message(this, "Étapes avec un point final", withDot + (withDot > 1 ? " étapes se terminent par un point sur "
                : " étape se termine par un point sur ") + total + (total > 1 ? " étapes." : " étape."));
    }

    private void countStepsStartingLowercase() {
        if (steps == null) return;
        int total = 0;
        int lower = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            total++;
            char first = s.charAt(0);
            if (Character.isLetter(first) && Character.isLowerCase(first)) lower++;
        }
        if (total == 0) {
            Ui.message(this, "Aucune étape", "Cette recette n'a aucune étape.");
            return;
        }
        if (lower == 0) {
            Ui.message(this, "Étapes en minuscule",
                    "Toutes les étapes commencent par une majuscule sur " + total
                            + (total > 1 ? " étapes." : " étape."));
            return;
        }
        Ui.message(this, "Étapes en minuscule", lower + (lower > 1 ? " étapes commencent par une minuscule sur "
                : " étape commence par une minuscule sur ") + total + (total > 1 ? " étapes." : " étape."));
    }

    private void countIngredientSections() {
        if (ingredients == null) return;
        int total = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            if (rowText(ingredients.getChildAt(i)).trim().length() > 0) total++;
        }
        int sections = countSections(ingredients);
        if (sections == 0) {
            Ui.message(this, "Sections d'ingrédients", "Aucune section d'ingrédients dans cette recette.");
            return;
        }
        Ui.message(this, "Sections d'ingrédients", sections + (sections > 1 ? " sections d'ingrédients sur "
                : " section d'ingrédients sur ") + total + (total > 1 ? " lignes d'ingrédients." : " ligne d'ingrédients."));
    }

    private void countEditableRows() {
        if (ingredients == null || steps == null) return;
        int ing = ingredients.getChildCount();
        int st = steps.getChildCount();
        int total = ing + st;
        if (total == 0) {
            Ui.message(this, "Lignes modifiables", "Aucune ligne modifiable dans cette recette.");
            return;
        }
        int filled = 0;
        for (int i = 0; i < ing; i++) {
            if (rowText(ingredients.getChildAt(i)).trim().length() > 0) filled++;
        }
        for (int i = 0; i < st; i++) {
            if (rowText(steps.getChildAt(i)).trim().length() > 0) filled++;
        }
        Ui.message(this, "Lignes modifiables", total + (total > 1 ? " lignes modifiables" : " ligne modifiable")
                + " dont " + filled + (filled > 1 ? " remplies" : " remplie")
                + " (" + ing + (ing > 1 ? " ingrédients" : " ingrédient") + " et "
                + st + (st > 1 ? " étapes" : " étape") + ").");
    }

    private void frenchDecimals() {
        if (ingredients == null) return;
        int changed = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = frenchDecimalsLine(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        Toast.makeText(this, changed == 0 ? "Décimales déjà à la française"
                : changed + (changed > 1 ? " lignes modifiées" : " ligne modifiée"), Toast.LENGTH_SHORT).show();
    }

    private static String frenchDecimalsLine(String s) {
        if (s == null) return null;
        int i = 0;
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        if (i + 1 < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '•') && Character.isWhitespace(s.charAt(i + 1))) {
            i += 2;
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        }
        int numStart = i;
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        if (i == numStart || i >= s.length() || s.charAt(i) != '.') return s;
        int fracStart = i + 1;
        int j = fracStart;
        while (j < s.length() && s.charAt(j) >= '0' && s.charAt(j) <= '9') j++;
        if (j == fracStart) return s;
        return s.substring(0, i) + "," + s.substring(fracStart);
    }

    private void convertFractions() {
        if (ingredients == null) return;
        int changed = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = convertFractionLine(before);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        Toast.makeText(this, changed == 0 ? "Aucune fraction"
                : changed + (changed > 1 ? " lignes modifiées" : " ligne modifiée"), Toast.LENGTH_SHORT).show();
    }

    private static String convertFractionLine(String s) {
        if (s == null) return null;
        int i = 0;
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        if (i + 1 < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '•') && Character.isWhitespace(s.charAt(i + 1))) {
            i += 2;
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        }
        int aStart = i;
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        if (i == aStart || i >= s.length() || s.charAt(i) != '/') return s;
        int bStart = i + 1;
        int j = bStart;
        while (j < s.length() && s.charAt(j) >= '0' && s.charAt(j) <= '9') j++;
        if (j == bStart) return s;
        try {
            int num = Integer.parseInt(s.substring(aStart, i));
            int den = Integer.parseInt(s.substring(bStart, j));
            if (den == 0) return s;
            double value = (double) num / den;
            String out;
            if (value == Math.floor(value) && !Double.isInfinite(value)) {
                out = String.valueOf((long) value);
            } else {
                out = String.format(Locale.US, "%.2f", value);
                while (out.endsWith("0")) out = out.substring(0, out.length() - 1);
                if (out.endsWith(".")) out = out.substring(0, out.length() - 1);
                out = out.replace('.', ',');
            }
            return s.substring(0, aStart) + out + s.substring(j);
        } catch (Exception e) {
            return s;
        }
    }

    private void showLongIngredients() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            if (s.endsWith(":") || s.length() <= 100) continue;
            String shortText = s.length() > 60 ? s.substring(0, 60) + "…" : s;
            items.add("- Ingrédient " + n + " (" + s.length() + " caractères) : " + shortText);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucun ingrédient très long", "Aucun ingrédient ne dépasse 100 caractères.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients très longs")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void cleanSpaces() {
        int changed = cleanBox(ingredients) + cleanBox(steps);
        if (changed == 0) {
            Toast.makeText(this, "Aucun espace en trop", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, changed + (changed > 1 ? " lignes nettoyées" : " ligne nettoyée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private int cleanBox(LinearLayout box) {
        int changed = 0;
        for (int i = 0; i < box.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) box.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = before.replaceAll("\\s+", " ").trim();
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        return changed;
    }

    private void askReplace() {
        LinearLayout box = Ui.column(this);
        final EditText from = Ui.field(this, "Mot à chercher", false);
        final EditText to = Ui.field(this, "Remplacer par", false);
        box.addView(from, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        box.addView(to, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Remplacer un mot")
                .setView(box)
                .setPositiveButton("Remplacer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String search = from.getText().toString();
                if (search.length() == 0) {
                    from.setError("Entrez un mot");
                    return;
                }
                String replacement = to.getText().toString();
                int changed = replaceIn(ingredients, search, replacement)
                        + replaceIn(steps, search, replacement);
                String currentNote = note.getText().toString();
                String newNote = currentNote.replace(search, replacement);
                if (!newNote.equals(currentNote)) {
                    note.setText(newNote);
                    changed++;
                }
                dialog.dismiss();
                if (changed == 0) {
                    Toast.makeText(EditActivity.this, "Aucune ligne modifiée", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(EditActivity.this,
                            changed + (changed > 1 ? " lignes modifiées" : " ligne modifiée"),
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private int replaceIn(LinearLayout box, String from, String to) {
        int changed = 0;
        for (int i = 0; i < box.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) box.getChildAt(i)).getChildAt(0);
            String before = e.getText().toString();
            String after = before.replace(from, to);
            if (!after.equals(before)) {
                e.setText(after);
                changed++;
            }
        }
        return changed;
    }

    private void pasteIngredients() {
        String clip = Ui.clipboard(this);
        if (clip == null || clip.trim().length() == 0) {
            Ui.message(this, "Rien à coller", "Copiez d'abord des ingrédients dans le presse-papiers.");
            return;
        }
        String[] lines = clip.split("\\r?\\n");
        int added = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.startsWith("- ")) line = line.substring(2).trim();
            if (line.length() == 0) continue;
            addRow(ingredients, line, false);
            added++;
        }
        if (added == 0) {
            Toast.makeText(this, "Aucune ligne à coller", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, added + (added > 1 ? " ingrédients collés" : " ingrédient collé"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void copyCurrentIngredients() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim();
            if (s.length() == 0) continue;
            if (s.endsWith(":")) sb.append(s).append("\n");
            else sb.append("- ").append(s).append("\n");
        }
        String value = sb.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun ingrédient", "Ajoutez d'abord des ingrédients.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Ingrédients copiés", Toast.LENGTH_SHORT).show();
    }

    private void copyCurrentSteps() {
        StringBuilder sb = new StringBuilder();
        int n = 1;
        for (int i = 0; i < steps.getChildCount(); i++) {
            EditText e = (EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0);
            String s = e.getText().toString().trim();
            if (s.length() == 0) continue;
            sb.append(n).append(". ").append(s).append("\n");
            n++;
        }
        String value = sb.toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucune étape", "Ajoutez d'abord des étapes.");
            return;
        }
        Ui.copy(this, value);
        Toast.makeText(this, "Étapes copiées", Toast.LENGTH_SHORT).show();
    }

    private void confirmInvertSteps() {
        if (steps == null || steps.getChildCount() < 2) {
            Ui.message(this, "Rien à inverser", "Il faut au moins deux étapes.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Inverser l'ordre des étapes ?")
                .setMessage("La dernière étape deviendra la première.")
                .setPositiveButton("Inverser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        ArrayList<View> rows = new ArrayList<View>();
                        for (int i = 0; i < steps.getChildCount(); i++) rows.add(steps.getChildAt(i));
                        steps.removeAllViews();
                        for (int i = rows.size() - 1; i >= 0; i--) steps.addView(rows.get(i));
                        Toast.makeText(EditActivity.this, "Étapes inversées", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void removeEmptyRows() {
        int removed = removeEmptyIn(ingredients) + removeEmptyIn(steps);
        updateCounts();
        if (removed == 0) {
            Toast.makeText(this, "Aucune ligne vide", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, removed + (removed > 1 ? " lignes vides supprimées" : " ligne vide supprimée"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private int removeEmptyIn(LinearLayout box) {
        int removed = 0;
        for (int i = box.getChildCount() - 1; i >= 0; i--) {
            EditText e = (EditText) ((LinearLayout) box.getChildAt(i)).getChildAt(0);
            if (e.getText().toString().trim().length() == 0) {
                box.removeViewAt(i);
                removed++;
            }
        }
        return removed;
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
        int empty = countEmpty(ingredients) + countEmpty(steps);
        String label = ing + (ing > 1 ? " ingrédients" : " ingrédient")
                + "  ·  " + st + (st > 1 ? " étapes" : " étape");
        if (empty > 0) label += "  ·  " + empty + (empty > 1 ? " lignes vides" : " ligne vide");
        int sections = countSections(ingredients);
        if (sections > 0) label += "  ·  " + sections + (sections > 1 ? " sections" : " section");
        int dups = duplicatesCount();
        if (dups > 0) label += "  ·  " + dups + (dups > 1 ? " doublons" : " doublon");
        countsLabel.setText(label);
    }

    private static int countSections(LinearLayout box) {
        if (box == null) return 0;
        int sections = 0;
        for (int i = 0; i < box.getChildCount(); i++) {
            if (rowText(box.getChildAt(i)).trim().endsWith(":")) sections++;
        }
        return sections;
    }

    private int duplicatesCount() {
        if (ingredients == null || steps == null) return 0;
        return duplicateRows().size() + duplicateStepRows().size();
    }

    private void showLongSteps() {
        if (steps == null) return;
        ArrayList<String> longOnes = new ArrayList<String>();
        int n = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0)).getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            if (s.length() > 300) longOnes.add("Étape " + n + " : " + s.length() + " caractères");
        }
        if (longOnes.isEmpty()) {
            Ui.message(this, "Aucune étape très longue", "Toutes les étapes font 300 caractères ou moins.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < longOnes.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append("- ").append(longOnes.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Étapes très longues")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void countStepCharacters() {
        if (steps == null) return;
        ArrayList<String> items = new ArrayList<String>();
        int n = 0;
        int total = 0;
        for (int i = 0; i < steps.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) steps.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0) continue;
            n++;
            total += s.length();
            items.add("- Étape " + n + " : " + s.length() + (s.length() > 1 ? " caractères" : " caractère"));
        }
        if (items.isEmpty()) {
            Ui.message(this, "Aucune étape", "La recette n'a aucune étape.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        sb.append("\n\nTotal : ").append(total).append(total > 1 ? " caractères" : " caractère");
        new AlertDialog.Builder(this)
                .setTitle("Caractères des étapes")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void showIngredientsWithoutQuantity() {
        if (ingredients == null) return;
        ArrayList<String> items = new ArrayList<String>();
        for (int i = 0; i < ingredients.getChildCount(); i++) {
            String s = ((EditText) ((LinearLayout) ingredients.getChildAt(i)).getChildAt(0))
                    .getText().toString().trim();
            if (s.length() == 0 || s.endsWith(":")) continue;
            char ch = s.charAt(0);
            if (ch >= '0' && ch <= '9') continue;
            items.add("- " + s);
        }
        if (items.isEmpty()) {
            Ui.message(this, "Tous les ingrédients ont une quantité", "Chaque ingrédient commence par un nombre.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(items.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Ingrédients sans quantité")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void confirmClearDetails() {
        new AlertDialog.Builder(this)
                .setTitle("Effacer les détails ?")
                .setMessage("Les portions, la préparation, la cuisson et la catégorie seront effacés.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        servings.setText("");
                        prepMinutes.setText("");
                        cookMinutes.setText("");
                        category = "";
                        categoryValue.setText(categoryText());
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private static int countEmpty(LinearLayout box) {
        if (box == null) return 0;
        int empty = 0;
        for (int i = 0; i < box.getChildCount(); i++) {
            if (rowText(box.getChildAt(i)).trim().length() == 0) empty++;
        }
        return empty;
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
        recipe.favorite = favoriteBox != null && favoriteBox.isChecked();
    }

    private void showPhoto() {
        photo.set(Images.full(this, recipe));
    }

    private File capture() {
        if (Build.VERSION.SDK_INT >= 24) return new File(ShareProvider.dir(this), "capture.jpg");
        File dir = getExternalFilesDir(null);
        return dir == null ? null : new File(dir, "capture.jpg");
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
