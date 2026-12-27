package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Reglages d'une recette : lien TikTok et ouverture directe. */
public class RecipeSettingsActivity extends Screen {
    private Recipe recipe;
    private EditText link;
    private Switch direct;
    private TextView photoInfoView;
    private TextView photoShareLink;
    private TextView photoSaveLink;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        recipe = Store.get(this, getIntent().getStringExtra("id"));
        if (recipe == null) {
            finish();
            return;
        }
        build("Réglages");
        final TextView titleView = Ui.text(this, recipe.title, 19, Ui.GREY);
        content.addView(titleView, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView rename = Ui.link(this, "Renommer la recette");
        rename.setTextColor(Ui.GREY);
        rename.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                renameRecipe(titleView);
            }
        });
        content.addView(rename, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        final TextView summaryView = Ui.text(this, summaryText(recipe), 16, Ui.GREY);
        summaryView.setVisibility(summaryText(recipe).length() > 0 ? View.VISIBLE : View.GONE);
        content.addView(summaryView, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        final TextView creatorLink = Ui.link(this, "Créateur : "
                + (recipe.creator != null && recipe.creator.length() > 0 ? recipe.creator : "Aucun"));
        creatorLink.setTextColor(Ui.GREY);
        creatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                changeCreator(creatorLink);
            }
        });
        content.addView(creatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyCreatorLink = Ui.link(this, "Copier le créateur");
        copyCreatorLink.setTextColor(Ui.GREY);
        copyCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String name = recipe.creator == null ? "" : recipe.creator.trim();
                if (name.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun créateur", "Cette recette n'a pas de créateur.");
                    return;
                }
                Ui.copy(RecipeSettingsActivity.this, "@" + name);
                Ui.message(RecipeSettingsActivity.this, "Créateur copié", "Le créateur est dans le presse-papiers.");
            }
        });
        content.addView(copyCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView clearCreatorLink = Ui.link(this, "Effacer le créateur");
        clearCreatorLink.setTextColor(Ui.GREY);
        clearCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearCreator(creatorLink);
            }
        });
        content.addView(clearCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        final TextView categoryLink = Ui.link(this, "Catégorie : "
                + (recipe.category != null && recipe.category.length() > 0 ? recipe.category : "Aucune"));
        categoryLink.setTextColor(Ui.GREY);
        categoryLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseCategory(categoryLink, summaryView);
            }
        });
        content.addView(categoryLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        int ingredientCount = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) ingredientCount++;
        }
        int stepCount = recipe.steps.size();
        content.addView(Ui.text(this, ingredientCount + (ingredientCount > 1 ? " ingrédients" : " ingrédient")
                + "  ·  " + stepCount + (stepCount > 1 ? " étapes" : " étape"), 16, Ui.GREY),
                Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        if (stepCount > 0) {
            int doneCount = settingsDoneStepsCount();
            String doneLine = doneCount == 0 ? "Aucune étape faite sur " + stepCount
                    : doneCount + (doneCount > 1 ? " étapes faites sur " : " étape faite sur ") + stepCount;
            content.addView(Ui.text(this, doneLine, 15, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        }
        final TextView favoriteLink = Ui.link(this, "Favori : " + (recipe.favorite ? "oui" : "non"));
        favoriteLink.setTextColor(Ui.GREY);
        favoriteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current == null) return;
                current.favorite = !current.favorite;
                Store.save(RecipeSettingsActivity.this, current);
                recipe.favorite = current.favorite;
                favoriteLink.setText("Favori : " + (recipe.favorite ? "oui" : "non"));
            }
        });
        content.addView(favoriteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView portionsLink = Ui.link(this, "Portions");
        portionsLink.setTextColor(Ui.GREY);
        portionsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                changeServings(summaryView);
            }
        });
        content.addView(portionsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView timesLink = Ui.link(this, "Temps");
        timesLink.setTextColor(Ui.GREY);
        timesLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                changeTimes(summaryView);
            }
        });
        content.addView(timesLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        final TextView removePhotoLink = Ui.link(this, "Retirer la photo");
        removePhotoLink.setTextColor(Ui.GREY);
        removePhotoLink.setVisibility(recipe.photo != null && recipe.photo.length() > 0 ? View.VISIBLE : View.GONE);
        removePhotoLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current != null) {
                    current.photo = "";
                    Store.save(RecipeSettingsActivity.this, current);
                }
                recipe.photo = "";
                removePhotoLink.setVisibility(View.GONE);
                if (photoInfoView != null) photoInfoView.setVisibility(View.GONE);
                if (photoShareLink != null) photoShareLink.setVisibility(View.GONE);
                if (photoSaveLink != null) photoSaveLink.setVisibility(View.GONE);
                Ui.message(RecipeSettingsActivity.this, "Photo retirée", "La photo a été retirée de la recette.");
            }
        });
        content.addView(removePhotoLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        boolean hasPhoto = photoFile() != null;
        photoInfoView = Ui.text(this, photoInfoText(), 15, Ui.GREY);
        photoInfoView.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        content.addView(photoInfoView, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        photoShareLink = Ui.link(this, "Partager la photo");
        photoShareLink.setTextColor(Ui.GREY);
        photoShareLink.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        photoShareLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sharePhoto();
            }
        });
        content.addView(photoShareLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        photoSaveLink = Ui.link(this, "Enregistrer dans la galerie");
        photoSaveLink.setTextColor(Ui.GREY);
        photoSaveLink.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        photoSaveLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                savePhotoToGallery();
            }
        });
        content.addView(photoSaveLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView clearDetails = Ui.link(this, "Effacer portions et temps");
        clearDetails.setTextColor(Ui.GREY);
        clearDetails.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmClearDetails(summaryView);
            }
        });
        content.addView(clearDetails, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyTitle = Ui.link(this, "Copier le titre");
        copyTitle.setTextColor(Ui.GREY);
        copyTitle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Ui.copy(RecipeSettingsActivity.this, recipe.title);
                Ui.message(RecipeSettingsActivity.this, "Titre copié", "Le titre est dans le presse-papiers.");
            }
        });
        content.addView(copyTitle, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView countTitleLink = Ui.link(this, "Compter les caractères du titre");
        countTitleLink.setTextColor(Ui.GREY);
        countTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showTitleCount();
            }
        });
        content.addView(countTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyIngredientsLink = Ui.link(this, "Copier les ingrédients");
        copyIngredientsLink.setTextColor(Ui.GREY);
        copyIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsIngredientsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
                } else {
                    Ui.copy(RecipeSettingsActivity.this, value);
                    Ui.message(RecipeSettingsActivity.this, "Ingrédients copiés", "Les ingrédients sont dans le presse-papiers.");
                }
            }
        });
        content.addView(copyIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyStepsLink = Ui.link(this, "Copier les étapes");
        copyStepsLink.setTextColor(Ui.GREY);
        copyStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsStepsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucune étape", "Cette recette n'a aucune étape.");
                } else {
                    Ui.copy(RecipeSettingsActivity.this, value);
                    Ui.message(RecipeSettingsActivity.this, "Étapes copiées", "Les étapes sont dans le presse-papiers.");
                }
            }
        });
        content.addView(copyStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyDoneStepsLink = Ui.link(this, "Copier les étapes faites");
        copyDoneStepsLink.setTextColor(Ui.GREY);
        copyDoneStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsDoneStepsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucune étape faite",
                            "Aucune étape de cette recette n'est marquée comme faite.");
                } else {
                    Ui.copy(RecipeSettingsActivity.this, value);
                    Ui.message(RecipeSettingsActivity.this, "Étapes faites copiées",
                            "Les étapes faites sont dans le presse-papiers.");
                }
            }
        });
        content.addView(copyDoneStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView resetDoneStepsLink = Ui.link(this, "Réinitialiser les étapes faites");
        resetDoneStepsLink.setTextColor(Ui.GREY);
        resetDoneStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetDoneSteps();
            }
        });
        content.addView(resetDoneStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView resetChecksLink = Ui.link(this, "Réinitialiser les coches");
        resetChecksLink.setTextColor(Ui.GREY);
        resetChecksLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmResetChecks();
            }
        });
        content.addView(resetChecksLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView countCheckedLink = Ui.link(this, "Compter les ingrédients cochés");
        countCheckedLink.setTextColor(Ui.GREY);
        countCheckedLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showCheckedIngredientsCount();
            }
        });
        content.addView(countCheckedLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        if (checkedIngredientsCount() > 0) {
            TextView copyRemainingIngredientsLink = Ui.link(this, "Copier les ingrédients restants");
            copyRemainingIngredientsLink.setTextColor(Ui.GREY);
            copyRemainingIngredientsLink.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String value = settingsRemainingIngredientsText();
                    if (value.length() == 0) {
                        Ui.message(RecipeSettingsActivity.this, "Tous les ingrédients sont cochés",
                                "Aucun ingrédient restant dans cette recette.");
                    } else {
                        Ui.copy(RecipeSettingsActivity.this, value);
                        Ui.message(RecipeSettingsActivity.this, "Ingrédients restants copiés",
                                "Les ingrédients restants sont dans le presse-papiers.");
                    }
                }
            });
            content.addView(copyRemainingIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
            TextView copyCheckedIngredientsLink = Ui.link(this, "Copier les ingrédients cochés");
            copyCheckedIngredientsLink.setTextColor(Ui.GREY);
            copyCheckedIngredientsLink.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String value = settingsCheckedIngredientsText();
                    if (value.length() == 0) {
                        Ui.message(RecipeSettingsActivity.this, "Aucun ingrédient coché",
                                "Aucun ingrédient de cette recette n'est coché.");
                    } else {
                        Ui.copy(RecipeSettingsActivity.this, value);
                        Ui.message(RecipeSettingsActivity.this, "Ingrédients cochés copiés",
                                "Les ingrédients cochés sont dans le presse-papiers.");
                    }
                }
            });
            content.addView(copyCheckedIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
            TextView shareRemainingIngredientsLink = Ui.link(this, "Partager les ingrédients restants");
            shareRemainingIngredientsLink.setTextColor(Ui.GREY);
            shareRemainingIngredientsLink.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String value = settingsRemainingIngredientsText();
                    if (value.length() == 0) {
                        Ui.message(RecipeSettingsActivity.this, "Tous les ingrédients sont cochés",
                                "Aucun ingrédient restant dans cette recette.");
                    } else {
                        shareText(recipe.title + "\n\n" + value, "Partager les ingrédients restants");
                    }
                }
            });
            content.addView(shareRemainingIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        }
        TextView shareIngredientsLink = Ui.link(this, "Partager les ingrédients");
        shareIngredientsLink.setTextColor(Ui.GREY);
        shareIngredientsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsIngredientsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
                } else {
                    shareText(recipe.title + "\n\n" + value, "Partager les ingrédients");
                }
            }
        });
        content.addView(shareIngredientsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareStepsLink = Ui.link(this, "Partager les étapes");
        shareStepsLink.setTextColor(Ui.GREY);
        shareStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsStepsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucune étape", "Cette recette n'a aucune étape.");
                } else {
                    shareText(recipe.title + "\n\n" + value, "Partager les étapes");
                }
            }
        });
        content.addView(shareStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyRemainingStepsLink = Ui.link(this, "Copier les étapes restantes");
        copyRemainingStepsLink.setTextColor(Ui.GREY);
        copyRemainingStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsRemainingStepsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Toutes les étapes sont faites",
                            "Aucune étape restante dans cette recette.");
                } else {
                    Ui.copy(RecipeSettingsActivity.this, value);
                    Ui.message(RecipeSettingsActivity.this, "Étapes restantes copiées",
                            "Les étapes restantes sont dans le presse-papiers.");
                }
            }
        });
        content.addView(copyRemainingStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareDoneStepsLink = Ui.link(this, "Partager les étapes faites");
        shareDoneStepsLink.setTextColor(Ui.GREY);
        shareDoneStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsDoneStepsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucune étape faite",
                            "Aucune étape de cette recette n'est marquée comme faite.");
                } else {
                    shareText(recipe.title + "\n\n" + value, "Partager les étapes faites");
                }
            }
        });
        content.addView(shareDoneStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareRemainingStepsLink = Ui.link(this, "Partager les étapes restantes");
        shareRemainingStepsLink.setTextColor(Ui.GREY);
        shareRemainingStepsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = settingsRemainingStepsText();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Toutes les étapes sont faites",
                            "Aucune étape restante dans cette recette.");
                } else {
                    shareText(recipe.title + "\n\n" + value, "Partager les étapes restantes");
                }
            }
        });
        content.addView(shareRemainingStepsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareTitleLink = Ui.link(this, "Partager le titre");
        shareTitleLink.setTextColor(Ui.GREY);
        shareTitleLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                shareText(recipe.title, "Partager le titre");
            }
        });
        content.addView(shareTitleLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copyDetailsLink = Ui.link(this, "Copier les détails");
        copyDetailsLink.setTextColor(Ui.GREY);
        copyDetailsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = summaryText(recipe);
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun détail",
                            "Cette recette n'a ni portions, ni temps, ni catégorie.");
                } else {
                    Ui.copy(RecipeSettingsActivity.this, value);
                    Ui.message(RecipeSettingsActivity.this, "Détails copiés", "Les détails sont dans le presse-papiers.");
                }
            }
        });
        content.addView(copyDetailsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareDetailsLink = Ui.link(this, "Partager les détails");
        shareDetailsLink.setTextColor(Ui.GREY);
        shareDetailsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = summaryText(recipe);
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun détail",
                            "Cette recette n'a ni portions, ni temps, ni catégorie.");
                } else {
                    shareText(recipe.title + "\n\n" + value, "Partager les détails");
                }
            }
        });
        content.addView(shareDetailsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView copySummaryLink = Ui.link(this, "Copier le résumé");
        copySummaryLink.setTextColor(Ui.GREY);
        copySummaryLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copySummary();
            }
        });
        content.addView(copySummaryLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareSummaryLink = Ui.link(this, "Partager le résumé");
        shareSummaryLink.setTextColor(Ui.GREY);
        shareSummaryLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                shareSummary();
            }
        });
        content.addView(shareSummaryLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView countSectionsLink = Ui.link(this, "Compter les sections d'ingrédients");
        countSectionsLink.setTextColor(Ui.GREY);
        countSectionsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showIngredientSectionsCount();
            }
        });
        content.addView(countSectionsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView shareCreatorLink = Ui.link(this, "Partager le créateur");
        shareCreatorLink.setTextColor(Ui.GREY);
        shareCreatorLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String name = recipe.creator == null ? "" : recipe.creator.trim();
                if (name.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun créateur", "Cette recette n'a pas de créateur.");
                } else {
                    shareText("@" + name, "Partager le créateur");
                }
            }
        });
        content.addView(shareCreatorLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView countWordsLink = Ui.link(this, "Compter les mots");
        countWordsLink.setTextColor(Ui.GREY);
        countWordsLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showRecipeWordsCount();
            }
        });
        content.addView(countWordsLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        if (recipe.created > 0) {
            content.addView(Ui.text(this, "Ajoutée le "
                    + new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(recipe.created)), 16, Ui.GREY),
                    Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        }
        if (recipe.updated > 0) {
            String createdDay = recipe.created > 0
                    ? new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(recipe.created)) : "";
            String updatedDay = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(recipe.updated));
            if (!updatedDay.equals(createdDay)) {
                content.addView(Ui.text(this, "Modifiée le " + updatedDay, 16, Ui.GREY),
                        Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
            }
        }
        final TextView noteTitle = Ui.text(this, "Note", 17, Ui.INK);
        final TextView noteView = Ui.text(this, recipe.note == null ? "" : recipe.note, 17, Ui.GREY);
        final TextView noteWords = Ui.text(this, wordCountText(recipe.note), 15, Ui.GREY);
        content.addView(noteTitle, Ui.lp(this, Ui.MATCH, Ui.WRAP, 16));
        content.addView(noteView, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        content.addView(noteWords, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        final TextView copyNoteLink = Ui.link(this, "Copier la note");
        copyNoteLink.setTextColor(Ui.GREY);
        copyNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = recipe.note == null ? "" : recipe.note.trim();
                if (value.length() == 0) return;
                Ui.copy(RecipeSettingsActivity.this, value);
                Ui.message(RecipeSettingsActivity.this, "Note copiée", "La note est dans le presse-papiers.");
            }
        });
        content.addView(copyNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        final TextView shareNoteLink = Ui.link(this, "Partager la note");
        shareNoteLink.setTextColor(Ui.GREY);
        shareNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = recipe.note == null ? "" : recipe.note.trim();
                if (value.length() == 0) return;
                shareText(recipe.title + "\n\n" + value, "Partager la note");
            }
        });
        content.addView(shareNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        final TextView eraseNoteLink = Ui.link(this, "Effacer la note");
        eraseNoteLink.setTextColor(Ui.GREY);
        eraseNoteLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmEraseNote(noteTitle, noteView, noteWords, copyNoteLink, shareNoteLink, eraseNoteLink);
            }
        });
        content.addView(eraseNoteLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView editNote = Ui.link(this, "Modifier la note");
        editNote.setTextColor(Ui.GREY);
        editNote.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                changeNote(noteTitle, noteView, noteWords, copyNoteLink, shareNoteLink, eraseNoteLink);
            }
        });
        content.addView(editNote, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView noteCharsCountLink = Ui.link(this, "Compter les caractères de la note");
        noteCharsCountLink.setTextColor(Ui.GREY);
        noteCharsCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showNoteCharsCount();
            }
        });
        content.addView(noteCharsCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        TextView noteLinesCountLink = Ui.link(this, "Compter les lignes de la note");
        noteLinesCountLink.setTextColor(Ui.GREY);
        noteLinesCountLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showNoteLinesCount();
            }
        });
        content.addView(noteLinesCountLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        updateNoteViews(recipe.note, noteTitle, noteView, noteWords, copyNoteLink, shareNoteLink, eraseNoteLink);

        content.addView(Ui.text(this, "Lien TikTok", 17, Ui.INK), Ui.lp(this, Ui.MATCH, Ui.WRAP, 28));
        link = Ui.field(this, "https://vm.tiktok.com/...", false);
        link.setText(recipe.link);
        content.addView(link, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        TextView clearLink = Ui.link(this, "Effacer le lien");
        clearLink.setTextColor(Ui.GREY);
        clearLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                link.setText("");
                link.requestFocus();
            }
        });
        content.addView(clearLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 2));
        Button paste = Ui.button(this, "Coller", false);
        paste.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String s = Ui.clipboard(RecipeSettingsActivity.this);
                String found = TikTok.extractLink(s);
                link.setText(found != null ? found : s.trim());
            }
        });
        content.addView(paste, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        Button copyLink = Ui.button(this, "Copier le lien", false);
        copyLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = link.getText().toString().trim();
                if (value.length() == 0) {
                    Ui.message(RecipeSettingsActivity.this, "Aucun lien à copier",
                            "Collez d'abord un lien TikTok dans le champ.");
                } else {
                    Ui.copy(RecipeSettingsActivity.this, value);
                    Ui.message(RecipeSettingsActivity.this, "Lien copié",
                            "Le lien est dans le presse-papiers.");
                }
            }
        });
        content.addView(copyLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        Button openLink = Ui.button(this, "Ouvrir le lien", false);
        openLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openLink();
            }
        });
        content.addView(openLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        Button shareLink = Ui.button(this, "Partager le lien", false);
        shareLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                shareVideoLink();
            }
        });
        content.addView(shareLink, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));

        direct = new Switch(this);
        direct.setText("Directement ouvrir dans TikTok");
        direct.setTextSize(19);
        direct.setTextColor(Ui.INK);
        direct.setChecked(recipe.openDirect && recipe.link.length() > 0);
        content.addView(direct, Ui.lp(this, Ui.MATCH, Ui.WRAP, 28));
        direct.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                if (on && link.getText().toString().trim().length() == 0) askLink();
            }
        });

        Button done = Ui.button(this, "Terminé", true);
        done.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onBackPressed();
            }
        });
        content.addView(done, Ui.lp(this, Ui.MATCH, Ui.WRAP, 28));

        Button modify = Ui.button(this, "Modifier la recette", false);
        modify.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(RecipeSettingsActivity.this, EditActivity.class)
                        .putExtra("id", recipe.id));
            }
        });
        content.addView(modify, Ui.lp(this, Ui.MATCH, Ui.WRAP, 14));
        Button duplicate = Ui.button(this, "Dupliquer la recette", false);
        duplicate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                duplicateRecipe();
            }
        });
        content.addView(duplicate, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button shareRecipeButton = Ui.button(this, "Partager la recette", false);
        shareRecipeButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                shareRecipe();
            }
        });
        content.addView(shareRecipeButton, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));

        Button remove = Ui.button(this, "Supprimer la recette", false);
        remove.setTextColor(0xFFB00020);
        remove.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDelete();
            }
        });
        content.addView(remove, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));

        TextView backup = Ui.link(this, "Sauvegarde de mes recettes");
        backup.setTextColor(Ui.GREY);
        backup.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(RecipeSettingsActivity.this, BackupActivity.class));
            }
        });
        content.addView(backup, Ui.lp(this, Ui.MATCH, Ui.WRAP, 30));
    }

    private static String summaryText(Recipe r) {
        StringBuilder summary = new StringBuilder();
        if (r.servings > 0) {
            summary.append("Pour ").append(r.servings).append(r.servings > 1 ? " personnes" : " personne");
        }
        if (r.prepMinutes > 0) {
            if (summary.length() > 0) summary.append("  ·  ");
            summary.append("Préparation : ").append(r.prepMinutes).append(" min");
        }
        if (r.cookMinutes > 0) {
            if (summary.length() > 0) summary.append("  ·  ");
            summary.append("Cuisson : ").append(r.cookMinutes).append(" min");
        }
        if (r.category != null && r.category.length() > 0) {
            if (summary.length() > 0) summary.append("  ·  ");
            summary.append("Catégorie : ").append(r.category);
        }
        return summary.toString();
    }

    private String settingsCheckedIngredientsText() {
        String raw = getSharedPreferences("coches", MODE_PRIVATE).getString(recipe.id, "");
        if (raw.length() == 0) return "";
        JSONArray a;
        try {
            a = new JSONArray(raw);
        } catch (Exception e) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) continue;
            for (int j = 0; j < a.length(); j++) {
                if (s.equals(a.optString(j, ""))) {
                    if (text.length() > 0) text.append("\n");
                    text.append("- ").append(s);
                    break;
                }
            }
        }
        return text.toString();
    }

    private String settingsRemainingIngredientsText() {
        String raw = getSharedPreferences("coches", MODE_PRIVATE).getString(recipe.id, "");
        JSONArray a = null;
        if (raw.length() > 0) {
            try {
                a = new JSONArray(raw);
            } catch (Exception e) {
                a = null;
            }
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) continue;
            boolean isChecked = false;
            if (a != null) {
                for (int j = 0; j < a.length(); j++) {
                    if (s.equals(a.optString(j, ""))) {
                        isChecked = true;
                        break;
                    }
                }
            }
            if (isChecked) continue;
            if (text.length() > 0) text.append("\n");
            text.append("- ").append(s);
        }
        return text.toString();
    }

    private String settingsIngredientsText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) text.append(s).append("\n");
            else text.append("- ").append(s).append("\n");
        }
        return text.toString().trim();
    }

    private String settingsStepsText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.steps.size(); i++) {
            text.append(i + 1).append(". ").append(recipe.steps.get(i)).append("\n");
        }
        return text.toString().trim();
    }

    private String settingsDoneStepsText() {
        String raw = getSharedPreferences("etapesfaites", MODE_PRIVATE).getString(recipe.id, "");
        if (raw.length() == 0) return "";
        JSONArray a;
        try {
            a = new JSONArray(raw);
        } catch (Exception e) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.steps.size(); i++) {
            String step = recipe.steps.get(i);
            boolean isDone = false;
            for (int j = 0; j < a.length(); j++) {
                if (step.equals(a.optString(j, ""))) {
                    isDone = true;
                    break;
                }
            }
            if (!isDone) continue;
            if (text.length() > 0) text.append("\n");
            text.append(i + 1).append(". ").append(step);
        }
        return text.toString();
    }

    private int settingsDoneStepsCount() {
        String raw = getSharedPreferences("etapesfaites", MODE_PRIVATE).getString(recipe.id, "");
        if (raw.length() == 0) return 0;
        JSONArray a;
        try {
            a = new JSONArray(raw);
        } catch (Exception e) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < recipe.steps.size(); i++) {
            String step = recipe.steps.get(i);
            for (int j = 0; j < a.length(); j++) {
                if (step.equals(a.optString(j, ""))) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    private String settingsRemainingStepsText() {
        String raw = getSharedPreferences("etapesfaites", MODE_PRIVATE).getString(recipe.id, "");
        JSONArray a = null;
        if (raw.length() > 0) {
            try {
                a = new JSONArray(raw);
            } catch (Exception e) {
                a = null;
            }
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.steps.size(); i++) {
            String step = recipe.steps.get(i);
            boolean isDone = false;
            if (a != null) {
                for (int j = 0; j < a.length(); j++) {
                    if (step.equals(a.optString(j, ""))) {
                        isDone = true;
                        break;
                    }
                }
            }
            if (isDone) continue;
            if (text.length() > 0) text.append("\n");
            text.append(i + 1).append(". ").append(step);
        }
        return text.toString();
    }

    private void confirmResetDoneSteps() {
        if (settingsDoneStepsText().length() == 0) {
            Ui.message(this, "Aucune étape faite", "Aucune étape de cette recette n'est marquée comme faite.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les étapes faites ?")
                .setMessage("La progression de cette recette sera effacée.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        getSharedPreferences("etapesfaites", MODE_PRIVATE).edit().remove(recipe.id).apply();
                        Ui.message(RecipeSettingsActivity.this, "Étapes faites effacées",
                                "La progression de cette recette est remise à zéro.");
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private int checkedIngredientsCount() {
        String raw = getSharedPreferences("coches", MODE_PRIVATE).getString(recipe.id, "");
        if (raw.length() == 0) return 0;
        JSONArray a;
        try {
            a = new JSONArray(raw);
        } catch (Exception e) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String ing = recipe.ingredients.get(i);
            if (ing.endsWith(":")) continue;
            for (int j = 0; j < a.length(); j++) {
                if (ing.equals(a.optString(j, ""))) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    private void confirmResetChecks() {
        if (checkedIngredientsCount() == 0) {
            Ui.message(this, "Aucun ingrédient coché", "Aucun ingrédient de cette recette n'est coché.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser les coches ?")
                .setMessage("Les ingrédients cochés de cette recette seront décochés.")
                .setPositiveButton("Réinitialiser", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        getSharedPreferences("coches", MODE_PRIVATE).edit().remove(recipe.id).apply();
                        Ui.message(RecipeSettingsActivity.this, "Ingrédients décochés",
                                "Les coches de cette recette sont effacées.");
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void showCheckedIngredientsCount() {
        int total = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) total++;
        }
        if (total == 0) {
            Ui.message(this, "Aucun ingrédient", "Cette recette n'a aucun ingrédient.");
            return;
        }
        int checked = checkedIngredientsCount();
        int remaining = total - checked;
        Ui.message(this, "Ingrédients cochés", checked
                + (checked > 1 ? " ingrédients cochés sur " : " ingrédient coché sur ") + total
                + "  ·  " + remaining + (remaining > 1 ? " restants" : " restant"));
    }

    private void showIngredientSectionsCount() {
        int sections = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (recipe.ingredients.get(i).endsWith(":")) sections++;
        }
        if (sections == 0) {
            Ui.message(this, "Aucune section", "Cette recette n'a aucune section d'ingrédients.");
            return;
        }
        Ui.message(this, "Sections d'ingrédients", sections
                + (sections > 1 ? " sections dans les ingrédients." : " section dans les ingrédients."));
    }

    private void showRecipeWordsCount() {
        int words = countWords(recipe.title);
        for (int i = 0; i < recipe.ingredients.size(); i++) words += countWords(recipe.ingredients.get(i));
        for (int i = 0; i < recipe.steps.size(); i++) words += countWords(recipe.steps.get(i));
        words += countWords(recipe.note);
        Ui.message(this, "Nombre de mots", "Cette recette contient " + words
                + (words > 1 ? " mots." : " mot."));
    }

    private static int countWords(String s) {
        String value = s == null ? "" : s.trim();
        if (value.length() == 0) return 0;
        return value.split("\\s+").length;
    }

    private void copySummary() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title);
        if (recipe.creator != null && recipe.creator.length() > 0) {
            text.append("\nRecette de @").append(recipe.creator);
        }
        String details = summaryText(recipe);
        if (details.length() > 0) text.append("\n").append(details);
        int ingredientCount = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) ingredientCount++;
        }
        int stepCount = recipe.steps.size();
        text.append("\n").append(ingredientCount).append(ingredientCount > 1 ? " ingrédients" : " ingrédient")
                .append("  ·  ").append(stepCount).append(stepCount > 1 ? " étapes" : " étape");
        Ui.copy(this, text.toString());
        Ui.message(this, "Résumé copié", "Le résumé est dans le presse-papiers.");
    }

    private void shareSummary() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title);
        if (recipe.creator != null && recipe.creator.length() > 0) {
            text.append("\nRecette de @").append(recipe.creator);
        }
        String details = summaryText(recipe);
        if (details.length() > 0) text.append("\n").append(details);
        int ingredientCount = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) ingredientCount++;
        }
        int stepCount = recipe.steps.size();
        text.append("\n").append(ingredientCount).append(ingredientCount > 1 ? " ingrédients" : " ingrédient")
                .append("  ·  ").append(stepCount).append(stepCount > 1 ? " étapes" : " étape");
        shareText(text.toString(), "Partager le résumé");
    }

    private void duplicateRecipe() {
        Recipe source = Store.get(this, recipe.id);
        if (source == null) source = recipe;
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
        if (Store.save(this, copy)) {
            Ui.message(this, "Recette dupliquée", "Une copie « " + copy.title + " » a été créée.");
        } else {
            Ui.message(this, "Enregistrement impossible", "La mémoire de la tablette est peut-être pleine.");
        }
    }

    private void renameRecipe(final TextView titleView) {
        final EditText field = Ui.field(this, "Titre de la recette", false);
        field.setText(recipe.title == null ? "" : recipe.title);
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
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current != null) {
                    current.title = name;
                    Store.save(RecipeSettingsActivity.this, current);
                }
                recipe.title = name;
                titleView.setText(name);
                dialog.dismiss();
            }
        });
    }

    private void updateSummaryView(TextView summaryView) {
        String text = summaryText(recipe);
        summaryView.setText(text);
        summaryView.setVisibility(text.length() > 0 ? View.VISIBLE : View.GONE);
    }

    private static int intValue(EditText field) {
        String value = field.getText().toString().trim();
        if (value.length() == 0) return 0;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            field.setError("Nombre invalide");
            return -1;
        }
    }

    private void changeServings(final TextView summaryView) {
        final EditText field = Ui.field(this, "Portions", false);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setText(recipe.servings > 0 ? String.valueOf(recipe.servings) : "");
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Portions")
                .setView(field)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int value = intValue(field);
                if (value < 0) return;
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current != null) {
                    current.servings = value;
                    Store.save(RecipeSettingsActivity.this, current);
                }
                recipe.servings = value;
                updateSummaryView(summaryView);
                dialog.dismiss();
            }
        });
    }

    private void changeTimes(final TextView summaryView) {
        LinearLayout box = Ui.column(this);
        final EditText prep = Ui.field(this, "Préparation (min)", false);
        prep.setInputType(InputType.TYPE_CLASS_NUMBER);
        prep.setText(recipe.prepMinutes > 0 ? String.valueOf(recipe.prepMinutes) : "");
        final EditText cook = Ui.field(this, "Cuisson (min)", false);
        cook.setInputType(InputType.TYPE_CLASS_NUMBER);
        cook.setText(recipe.cookMinutes > 0 ? String.valueOf(recipe.cookMinutes) : "");
        box.addView(prep, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0));
        box.addView(cook, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Temps")
                .setView(box)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int prepValue = intValue(prep);
                if (prepValue < 0) return;
                int cookValue = intValue(cook);
                if (cookValue < 0) return;
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current != null) {
                    current.prepMinutes = prepValue;
                    current.cookMinutes = cookValue;
                    Store.save(RecipeSettingsActivity.this, current);
                }
                recipe.prepMinutes = prepValue;
                recipe.cookMinutes = cookValue;
                updateSummaryView(summaryView);
                dialog.dismiss();
            }
        });
    }

    private void changeNote(final TextView noteTitle, final TextView noteView, final TextView noteWords,
                            final TextView copyNote, final TextView shareNote, final TextView eraseNote) {
        final EditText field = Ui.field(this, "Note (facultatif)", true);
        field.setText(recipe.note == null ? "" : recipe.note);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Modifier la note")
                .setView(field)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String text = field.getText().toString().trim();
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current != null) {
                    current.note = text;
                    Store.save(RecipeSettingsActivity.this, current);
                }
                recipe.note = text;
                noteView.setText(text);
                noteWords.setText(wordCountText(text));
                updateNoteViews(text, noteTitle, noteView, noteWords, copyNote, shareNote, eraseNote);
                dialog.dismiss();
            }
        });
    }

    private static void updateNoteViews(String note, TextView title, TextView view, TextView words,
                                        TextView copy, TextView share, TextView erase) {
        boolean has = note != null && note.length() > 0;
        int visibility = has ? View.VISIBLE : View.GONE;
        title.setVisibility(visibility);
        view.setVisibility(visibility);
        words.setVisibility(visibility);
        copy.setVisibility(visibility);
        share.setVisibility(visibility);
        erase.setVisibility(visibility);
    }

    private void confirmEraseNote(final TextView noteTitle, final TextView noteView, final TextView noteWords,
                                  final TextView copyNote, final TextView shareNote, final TextView eraseNote) {
        if (recipe.note == null || recipe.note.trim().length() == 0) return;
        new AlertDialog.Builder(this)
                .setTitle("Effacer la note ?")
                .setMessage("Le texte de la note sera effacé.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                        if (current != null) {
                            current.note = "";
                            Store.save(RecipeSettingsActivity.this, current);
                        }
                        recipe.note = "";
                        noteView.setText("");
                        noteWords.setText(wordCountText(""));
                        updateNoteViews("", noteTitle, noteView, noteWords, copyNote, shareNote, eraseNote);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmClearCreator(final TextView creatorLink) {
        String name = recipe.creator == null ? "" : recipe.creator.trim();
        if (name.length() == 0) {
            Ui.message(this, "Aucun créateur", "Cette recette n'a pas de créateur.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Effacer le créateur ?")
                .setMessage("Le créateur « " + name + " » sera effacé de la recette.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                        if (current != null) {
                            current.creator = "";
                            Store.save(RecipeSettingsActivity.this, current);
                        }
                        recipe.creator = "";
                        creatorLink.setText("Créateur : Aucun");
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void showNoteCharsCount() {
        String note = recipe.note == null ? "" : recipe.note;
        if (note.trim().length() == 0) {
            Ui.message(this, "Note vide", "Cette recette n'a pas de note.");
            return;
        }
        int chars = note.length();
        int words = note.trim().split("\\s+").length;
        Ui.message(this, "Caractères de la note", "La note comporte " + chars
                + (chars > 1 ? " caractères" : " caractère") + " et " + words + (words > 1 ? " mots." : " mot."));
    }

    private void showTitleCount() {
        String title = recipe.title == null ? "" : recipe.title.trim();
        if (title.length() == 0) {
            Ui.message(this, "Titre vide", "Cette recette n'a pas de titre.");
            return;
        }
        int chars = title.length();
        int words = countWords(title);
        Ui.message(this, "Caractères du titre", "Le titre comporte " + chars
                + (chars > 1 ? " caractères" : " caractère") + " et " + words + (words > 1 ? " mots." : " mot."));
    }

    private void showNoteLinesCount() {
        String note = recipe.note == null ? "" : recipe.note;
        if (note.trim().length() == 0) {
            Ui.message(this, "Note vide", "Cette recette n'a pas de note.");
            return;
        }
        String[] lines = note.split("\\r?\\n");
        int nonEmpty = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().length() > 0) nonEmpty++;
        }
        Ui.message(this, "Lignes de la note", "La note comporte " + lines.length
                + (lines.length > 1 ? " lignes" : " ligne") + ", dont " + nonEmpty
                + (nonEmpty > 1 ? " non vides." : " non vide."));
    }

    private void shareText(String text, String chooser) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        send.putExtra(Intent.EXTRA_TEXT, text);
        try {
            startActivity(Intent.createChooser(send, chooser));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private static String wordCountText(String s) {
        String value = s == null ? "" : s.trim();
        if (value.length() == 0) return "";
        int words = value.split("\\s+").length;
        return words + (words > 1 ? " mots" : " mot");
    }

    private void confirmClearDetails(final TextView summaryView) {
        new AlertDialog.Builder(this)
                .setTitle("Effacer portions et temps ?")
                .setMessage("Les portions, la préparation et la cuisson seront effacées.")
                .setPositiveButton("Effacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                        if (current != null) {
                            current.servings = 0;
                            current.prepMinutes = 0;
                            current.cookMinutes = 0;
                            Store.save(RecipeSettingsActivity.this, current);
                        }
                        recipe.servings = 0;
                        recipe.prepMinutes = 0;
                        recipe.cookMinutes = 0;
                        updateSummaryView(summaryView);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void shareRecipe() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title).append("\n\n");
        if (recipe.creator != null && recipe.creator.length() > 0) {
            text.append("Recette de @").append(recipe.creator).append("\n\n");
        }
        String details = summaryText(recipe);
        if (details.length() > 0) text.append(details).append("\n\n");
        if (!recipe.ingredients.isEmpty()) {
            text.append("Ingrédients :\n");
            for (int i = 0; i < recipe.ingredients.size(); i++) {
                text.append("- ").append(recipe.ingredients.get(i)).append("\n");
            }
            text.append("\n");
        }
        if (!recipe.steps.isEmpty()) {
            text.append("Étapes :\n");
            for (int i = 0; i < recipe.steps.size(); i++) {
                text.append(i + 1).append(". ").append(recipe.steps.get(i)).append("\n");
            }
        }
        if (recipe.link != null && recipe.link.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Vidéo : ").append(recipe.link);
        }
        if (recipe.note != null && recipe.note.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Note : ").append(recipe.note);
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        send.putExtra(Intent.EXTRA_TEXT, text.toString());
        try {
            startActivity(Intent.createChooser(send, "Partager la recette"));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void chooseCategory(final TextView categoryLink, final TextView summaryView) {
        final String[] options = {"Aucune", "Entrée", "Plat", "Dessert", "Boisson", "Autre"};
        int current = 0;
        for (int i = 1; i < options.length; i++) {
            if (options[i].equals(recipe.category)) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Catégorie")
                .setSingleChoiceItems(options, current, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Recipe currentRecipe = Store.get(RecipeSettingsActivity.this, recipe.id);
                        if (currentRecipe != null) {
                            currentRecipe.category = which == 0 ? "" : options[which];
                            Store.save(RecipeSettingsActivity.this, currentRecipe);
                        }
                        recipe.category = which == 0 ? "" : options[which];
                        categoryLink.setText("Catégorie : " + (recipe.category.length() > 0 ? recipe.category : "Aucune"));
                        String text = summaryText(recipe);
                        summaryView.setText(text);
                        summaryView.setVisibility(text.length() > 0 ? View.VISIBLE : View.GONE);
                        d.dismiss();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la recette ?")
                .setMessage(recipe.title + "\n\nCette action est définitive.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Store.delete(RecipeSettingsActivity.this, recipe.id);
                        recipe = null;
                        setResult(RESULT_OK);
                        finish();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void changeCreator(final TextView creatorLink) {
        final EditText field = Ui.field(this, "Nom du créateur", false);
        field.setText(recipe.creator == null ? "" : recipe.creator);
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
                Recipe current = Store.get(RecipeSettingsActivity.this, recipe.id);
                if (current != null) {
                    current.creator = name;
                    Store.save(RecipeSettingsActivity.this, current);
                }
                recipe.creator = name;
                creatorLink.setText("Créateur : " + (name.length() > 0 ? name : "Aucun"));
                dialog.dismiss();
            }
        });
    }

    private void shareVideoLink() {
        String value = link == null ? "" : link.getText().toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun lien à partager", "Collez d'abord un lien TikTok dans le champ.");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, recipe == null ? "" : recipe.title);
        send.putExtra(Intent.EXTRA_TEXT, value);
        try {
            startActivity(Intent.createChooser(send, "Partager le lien"));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void openLink() {
        String value = link == null ? "" : link.getText().toString().trim();
        if (value.length() == 0) {
            Ui.message(this, "Aucun lien à ouvrir", "Collez d'abord un lien TikTok dans le champ.");
            return;
        }
        if (!value.startsWith("http://") && !value.startsWith("https://")) value = "https://" + value;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(value)));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Ouverture impossible", "Aucune application ne peut ouvrir ce lien.");
        } catch (Exception e) {
            Ui.message(this, "Ouverture impossible", "Ce lien n'est pas valide.");
        }
    }

    private void askLink() {
        final EditText field = Ui.field(this, "Collez le lien TikTok", false);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Quel est le lien TikTok ?")
                .setView(field)
                .setPositiveButton("Valider", null)
                .setNegativeButton("Annuler", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        direct.setChecked(false);
                    }
                })
                .setNeutralButton("Coller", null)
                .create();
        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            public void onCancel(DialogInterface d) {
                direct.setChecked(false);
            }
        });
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                field.setText(Ui.clipboard(RecipeSettingsActivity.this));
            }
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String found = TikTok.extractLink(field.getText().toString());
                if (found == null) {
                    field.setError("Lien TikTok non reconnu");
                } else {
                    link.setText(found);
                    dialog.dismiss();
                }
            }
        });
    }

    /** Enregistre. Renvoie false si le lien saisi n'est pas un lien TikTok. */
    private File photoFile() {
        if (recipe.photo == null || recipe.photo.length() == 0) return null;
        File f = Images.file(this, recipe.photo);
        return f.isFile() ? f : null;
    }

    private static String photoSize(long bytes) {
        if (bytes < 1024) return bytes + " o";
        if (bytes < 1024L * 1024L) return Math.round(bytes / 1024.0) + " Ko";
        return String.format(Locale.FRANCE, "%.1f Mo", bytes / (1024.0 * 1024.0));
    }

    private String photoInfoText() {
        File f = photoFile();
        if (f == null) return "";
        String dims = "";
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        if (o.outWidth > 0 && o.outHeight > 0) dims = o.outWidth + " × " + o.outHeight + " pixels";
        String date = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(f.lastModified()));
        StringBuilder sb = new StringBuilder("Photo : ").append(photoSize(f.length()));
        if (dims.length() > 0) sb.append("  ·  ").append(dims);
        sb.append("  ·  ").append(date);
        return sb.toString();
    }

    private void sharePhoto() {
        File f = photoFile();
        if (f == null) {
            Ui.message(this, "Aucune photo", "Cette recette n'a pas de photo à partager.");
            return;
        }
        Uri stream = Build.VERSION.SDK_INT >= 24 ? ShareProvider.sharedUri(this, f) : Uri.fromFile(f);
        if (stream == null) {
            Ui.message(this, "Partage impossible", "Impossible de préparer cette photo.");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/jpeg");
        send.putExtra(Intent.EXTRA_STREAM, stream);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        try {
            startActivity(Intent.createChooser(send, "Partager la photo"));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut partager cette photo.");
        }
    }

    private void savePhotoToGallery() {
        File src = photoFile();
        if (src == null) {
            Ui.message(this, "Aucune photo", "Cette recette n'a pas de photo à enregistrer.");
            return;
        }
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Recettes");
            if (!dir.exists()) dir.mkdirs();
            String name = "Recette-" + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".jpg";
            File out = new File(dir, name);
            InputStream in = new FileInputStream(src);
            OutputStream os = new FileOutputStream(out);
            try {
                Io.copy(in, os, 20L * 1024 * 1024);
            } finally {
                os.close();
                in.close();
            }
            MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()},
                    new String[]{"image/jpeg"}, null);
            Ui.message(this, "Photo enregistrée", "La photo est dans la galerie, dossier Pictures/Recettes.");
        } catch (Exception e) {
            Ui.message(this, "Enregistrement impossible",
                    "La photo n'a pas pu être enregistrée : " + e.getMessage());
        }
    }

    private boolean save() {
        String typed = link.getText().toString().trim();
        String found = typed.length() == 0 ? "" : TikTok.extractLink(typed);
        if (found == null) return false;
        Recipe current = Store.get(this, recipe.id);
        if (current == null) return true;
        current.link = found;
        current.openDirect = direct.isChecked() && found.length() > 0;
        return Store.save(this, current);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (recipe != null && link != null) save();
    }

    @Override
    public void onBackPressed() {
        if (recipe == null || save()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Lien TikTok non reconnu")
                .setMessage("Le lien n'a pas été enregistré.")
                .setPositiveButton("Corriger", null)
                .setNegativeButton("Quitter", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        finish();
                    }
                })
                .show();
    }
}
