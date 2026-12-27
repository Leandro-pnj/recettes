package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Exporter / importer toutes les recettes (dossier Telechargements). */
public class BackupActivity extends Screen {
    private static final String EXPORT_PREFIX = "Recettes-sauvegarde-";
    private static final String SAFETY_PREFIX = "Recettes-avant-import-";
    private static final int PICK_ZIP = 1;

    private TextView status;
    private TextView summary;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        build("Sauvegarde");
        content.addView(Ui.text(this, "Le fichier est enregistré dans le dossier Téléchargements de la tablette.",
                18, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        Button export = Ui.button(this, "Exporter mes recettes", true);
        export.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportAll();
            }
        });
        content.addView(export, Ui.lp(this, Ui.MATCH, Ui.WRAP, 24));
        Button exportText = Ui.button(this, "Exporter en texte lisible", false);
        exportText.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportText();
            }
        });
        content.addView(exportText, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportFavorites = Ui.button(this, "Exporter les favoris seulement", false);
        exportFavorites.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportFavorites();
            }
        });
        content.addView(exportFavorites, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportCategory = Ui.button(this, "Exporter une catégorie", false);
        exportCategory.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseExportCategory();
            }
        });
        content.addView(exportCategory, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoPhotos = Ui.button(this, "Exporter sans les photos", false);
        exportNoPhotos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNoPhotos();
            }
        });
        content.addView(exportNoPhotos, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNotes = Ui.button(this, "Exporter les recettes avec note", false);
        exportNotes.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNotes();
            }
        });
        content.addView(exportNotes, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportCreator = Ui.button(this, "Exporter un créateur", false);
        exportCreator.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseExportCreator();
            }
        });
        content.addView(exportCreator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportQuick = Ui.button(this, "Exporter les recettes rapides", false);
        exportQuick.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportQuick();
            }
        });
        content.addView(exportQuick, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoCategory = Ui.button(this, "Exporter les recettes sans catégorie", false);
        exportNoCategory.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNoCategory();
            }
        });
        content.addView(exportNoCategory, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportWithPhoto = Ui.button(this, "Exporter les recettes avec photo", false);
        exportWithPhoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportWithPhoto();
            }
        });
        content.addView(exportWithPhoto, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportRecent = Ui.button(this, "Exporter les recettes de moins de 30 jours", false);
        exportRecent.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportRecent();
            }
        });
        content.addView(exportRecent, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportModified = Ui.button(this, "Exporter les recettes modifiées", false);
        exportModified.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportModified();
            }
        });
        content.addView(exportModified, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportLong = Ui.button(this, "Exporter les recettes de plus d'une heure", false);
        exportLong.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportLong();
            }
        });
        content.addView(exportLong, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoCreator = Ui.button(this, "Exporter les recettes sans créateur", false);
        exportNoCreator.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNoCreator();
            }
        });
        content.addView(exportNoCreator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportWithCreator = Ui.button(this, "Exporter les recettes avec créateur", false);
        exportWithCreator.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportWithCreator();
            }
        });
        content.addView(exportWithCreator, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoNote = Ui.button(this, "Exporter les recettes sans note", false);
        exportNoNote.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNoNote();
            }
        });
        content.addView(exportNoNote, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportVeryQuick = Ui.button(this, "Exporter les recettes de 15 minutes ou moins", false);
        exportVeryQuick.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportVeryQuick();
            }
        });
        content.addView(exportVeryQuick, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoSteps = Ui.button(this, "Exporter les recettes sans étape", false);
        exportNoSteps.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNoSteps();
            }
        });
        content.addView(exportNoSteps, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportWithSteps = Ui.button(this, "Exporter les recettes avec étape", false);
        exportWithSteps.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportWithSteps();
            }
        });
        content.addView(exportWithSteps, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportFinished = Ui.button(this, "Exporter les recettes terminées", false);
        exportFinished.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportFinished();
            }
        });
        content.addView(exportFinished, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoIngredient = Ui.button(this, "Exporter les recettes sans ingrédient", false);
        exportNoIngredient.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNoIngredient();
            }
        });
        content.addView(exportNoIngredient, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportInProgress = Ui.button(this, "Exporter les recettes en cours", false);
        exportInProgress.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportInProgress();
            }
        });
        content.addView(exportInProgress, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNeverModified = Ui.button(this, "Exporter les recettes jamais modifiées", false);
        exportNeverModified.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportNeverModified();
            }
        });
        content.addView(exportNeverModified, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportChecked = Ui.button(this, "Exporter les recettes avec ingrédients cochés", false);
        exportChecked.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportChecked();
            }
        });
        content.addView(exportChecked, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportPortions = Ui.button(this, "Exporter les recettes avec portions", false);
        exportPortions.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportPortions();
            }
        });
        content.addView(exportPortions, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportCooking = Ui.button(this, "Exporter les recettes avec cuisson", false);
        exportCooking.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportCooking();
            }
        });
        content.addView(exportCooking, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportVideo = Ui.button(this, "Exporter les recettes avec lien vidéo", false);
        exportVideo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportWithVideo();
            }
        });
        content.addView(exportVideo, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportNoVideo = Ui.button(this, "Exporter les recettes sans lien vidéo", false);
        exportNoVideo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportWithoutVideo();
            }
        });
        content.addView(exportNoVideo, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button exportCategorized = Ui.button(this, "Exporter les recettes classées", false);
        exportCategorized.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportCategorizedRecipes();
            }
        });
        content.addView(exportCategorized, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button load = Ui.button(this, "Importer une sauvegarde", false);
        load.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseFile();
            }
        });
        content.addView(load, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        Button other = Ui.button(this, "Importer un autre fichier", false);
        other.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickOtherFile();
            }
        });
        content.addView(other, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        TextView delete = Ui.link(this, "Supprimer une sauvegarde");
        delete.setTextColor(Ui.GREY);
        delete.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseDelete();
            }
        });
        content.addView(delete, Ui.lp(this, Ui.MATCH, Ui.WRAP, 14));
        TextView share = Ui.link(this, "Partager une sauvegarde");
        share.setTextColor(Ui.GREY);
        share.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseShare();
            }
        });
        content.addView(share, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView rename = Ui.link(this, "Renommer une sauvegarde");
        rename.setTextColor(Ui.GREY);
        rename.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseRename();
            }
        });
        content.addView(rename, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView copy = Ui.link(this, "Copier une sauvegarde");
        copy.setTextColor(Ui.GREY);
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseCopy();
            }
        });
        content.addView(copy, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView deleteAll = Ui.link(this, "Supprimer toutes les sauvegardes");
        deleteAll.setTextColor(Ui.GREY);
        deleteAll.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteAll();
            }
        });
        content.addView(deleteAll, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView deleteOld = Ui.link(this, "Supprimer les vieilles sauvegardes");
        deleteOld.setTextColor(Ui.GREY);
        deleteOld.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteOld();
            }
        });
        content.addView(deleteOld, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView deleteRecent = Ui.link(this, "Supprimer les sauvegardes de plus de 7 jours");
        deleteRecent.setTextColor(Ui.GREY);
        deleteRecent.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteRecent();
            }
        });
        content.addView(deleteRecent, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView deleteVeryOld = Ui.link(this, "Supprimer les sauvegardes de plus de 90 jours");
        deleteVeryOld.setTextColor(Ui.GREY);
        deleteVeryOld.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteVeryOld();
            }
        });
        content.addView(deleteVeryOld, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView deleteEmpty = Ui.link(this, "Supprimer les sauvegardes sans recette");
        deleteEmpty.setTextColor(Ui.GREY);
        deleteEmpty.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteEmpty();
            }
        });
        content.addView(deleteEmpty, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView deleteUnreadable = Ui.link(this, "Supprimer les sauvegardes illisibles");
        deleteUnreadable.setTextColor(Ui.GREY);
        deleteUnreadable.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteUnreadable();
            }
        });
        content.addView(deleteUnreadable, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView compare = Ui.link(this, "Comparer une sauvegarde");
        compare.setTextColor(Ui.GREY);
        compare.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseCompare();
            }
        });
        content.addView(compare, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView compareTwo = Ui.link(this, "Comparer deux sauvegardes");
        compareTwo.setTextColor(Ui.GREY);
        compareTwo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseCompareTwo();
            }
        });
        content.addView(compareTwo, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView listBackup = Ui.link(this, "Lister les recettes d'une sauvegarde");
        listBackup.setTextColor(Ui.GREY);
        listBackup.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseListAll();
            }
        });
        content.addView(listBackup, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView verify = Ui.link(this, "Vérifier une sauvegarde");
        verify.setTextColor(Ui.GREY);
        verify.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseVerify();
            }
        });
        content.addView(verify, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView verifyAll = Ui.link(this, "Vérifier toutes les sauvegardes");
        verifyAll.setTextColor(Ui.GREY);
        verifyAll.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                verifyAll();
            }
        });
        content.addView(verifyAll, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView verifyLatest = Ui.link(this, "Vérifier la dernière sauvegarde");
        verifyLatest.setTextColor(Ui.GREY);
        verifyLatest.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                verifyLatest();
            }
        });
        content.addView(verifyLatest, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView verifyOldest = Ui.link(this, "Vérifier la plus ancienne sauvegarde");
        verifyOldest.setTextColor(Ui.GREY);
        verifyOldest.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                verifyOldest();
            }
        });
        content.addView(verifyOldest, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView missing = Ui.link(this, "Recettes absentes d'une sauvegarde");
        missing.setTextColor(Ui.GREY);
        missing.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseMissing();
            }
        });
        content.addView(missing, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        TextView inventory = Ui.link(this, "Enregistrer l'inventaire des sauvegardes");
        inventory.setTextColor(Ui.GREY);
        inventory.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportInventory();
            }
        });
        content.addView(inventory, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        summary = Ui.text(this, "", 17, Ui.GREY);
        content.addView(summary, Ui.lp(this, Ui.MATCH, Ui.WRAP, 20));
        status = Ui.text(this, "", 18, Ui.INK);
        content.addView(status, Ui.lp(this, Ui.MATCH, Ui.WRAP, 8));
        updateSummary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSummary();
    }

    private void updateSummary() {
        if (summary == null) return;
        List<Recipe> all = Store.all(this);
        ArrayList<String> seenPhotos = new ArrayList<String>();
        int photoCount = 0;
        for (Recipe r : all) {
            if (r.photo.length() > 0 && !seenPhotos.contains(r.photo) && Images.file(this, r.photo).isFile()) {
                seenPhotos.add(r.photo);
                photoCount++;
            }
        }
        int favoriteCount = 0;
        int noteCount = 0;
        int videoCount = 0;
        int categoryCount = 0;
        int noStepCount = 0;
        int noIngredientCount = 0;
        int doneCount = 0;
        int checkedCount = 0;
        int inProgressCount = 0;
        int portionsCount = 0;
        int totalMinutes = 0;
        ArrayList<String> creators = new ArrayList<String>();
        for (Recipe r : all) {
            if (r.favorite) favoriteCount++;
            if (r.note != null && r.note.trim().length() > 0) noteCount++;
            if (r.link != null && r.link.trim().length() > 0) videoCount++;
            if (r.category != null && r.category.trim().length() > 0) categoryCount++;
            if (r.steps.isEmpty()) noStepCount++;
            if (r.ingredients.isEmpty()) noIngredientCount++;
            if (allStepsDone(r)) doneCount++;
            if (hasCheckedIngredients(r)) checkedCount++;
            if (!r.steps.isEmpty() && !allStepsDone(r) && !doneStepTexts(r).isEmpty()) inProgressCount++;
            if (r.servings > 0) portionsCount++;
            if (r.prepMinutes + r.cookMinutes > 0) totalMinutes += r.prepMinutes + r.cookMinutes;
            String creator = r.creator == null ? "" : r.creator.trim();
            if (creator.length() == 0) continue;
            boolean known = false;
            for (int i = 0; i < creators.size(); i++) {
                if (creators.get(i).equalsIgnoreCase(creator)) {
                    known = true;
                    break;
                }
            }
            if (!known) creators.add(creator);
        }
        String appLine = "Dans l'application : " + count(all.size(), "recette", "recettes")
                + ", " + count(photoCount, "photo", "photos");
        if (favoriteCount > 0) {
            appLine += ", " + count(favoriteCount, "favorite", "favorites");
        }
        if (noteCount > 0) {
            appLine += ", " + noteCount + " avec note";
        }
        if (videoCount > 0) {
            appLine += ", " + videoCount + " avec vidéo";
        }
        if (categoryCount > 0) {
            appLine += ", " + categoryCount + " classées";
        }
        if (creators.size() > 0) {
            appLine += ", " + count(creators.size(), "créateur", "créateurs");
        }
        if (noStepCount > 0) {
            appLine += ", " + noStepCount + " sans étape";
        }
        if (noIngredientCount > 0) {
            appLine += ", " + noIngredientCount + " sans ingrédient";
        }
        if (doneCount > 0) {
            appLine += ", " + count(doneCount, "terminée", "terminées");
        }
        if (checkedCount > 0) {
            appLine += ", " + checkedCount + " avec ingrédients cochés";
        }
        if (inProgressCount > 0) {
            appLine += ", " + inProgressCount + " en cours";
        }
        if (portionsCount > 0) {
            appLine += ", " + portionsCount + " avec portions";
        }
        if (totalMinutes > 0) {
            appLine += ", temps total " + summaryDuration(totalMinutes);
        }
        ArrayList<File> files = backups();
        if (files.isEmpty()) {
            summary.setText("Aucune sauvegarde dans Téléchargements\n" + appLine);
            return;
        }
        long total = 0;
        for (int i = 0; i < files.size(); i++) total += files.get(i).length();
        long newest = files.get(0).lastModified();
        long limit = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L;
        int oldCount = 0;
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).lastModified() < limit) oldCount++;
        }
        long limit7 = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L;
        int old7Count = 0;
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).lastModified() < limit7) old7Count++;
        }
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
        StringBuilder text = new StringBuilder();
        text.append(count(files.size(), "sauvegarde dans Téléchargements", "sauvegardes dans Téléchargements"))
                .append(", ").append(size(total)).append(" au total");
        if (oldCount > 0) {
            text.append(", dont ").append(oldCount).append(" de plus de 30 jours");
        }
        if (old7Count > 0) {
            text.append(", dont ").append(old7Count).append(" de plus de 7 jours");
        }
        text.append("\nDernière : ").append(format.format(new Date(newest)))
                .append(", ").append(files.get(0).getName())
                .append(", ").append(size(files.get(0).length()));
        if (files.size() > 1) {
            text.append("\nPlus ancienne : ").append(new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
                    .format(new Date(files.get(files.size() - 1).lastModified())));
        }
        long days = (System.currentTimeMillis() - newest) / (24L * 60L * 60L * 1000L);
        if (days > 7) {
            text.append("\nDernière sauvegarde il y a ").append(days).append(" jours : pensez à exporter à nouveau.");
        }
        text.append("\n").append(appLine);
        summary.setText(text.toString());
    }

    private boolean hasCheckedIngredients(Recipe r) {
        String raw = getSharedPreferences("coches", MODE_PRIVATE).getString(r.id, "");
        if (raw.length() == 0) return false;
        try {
            return new JSONArray(raw).length() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static String summaryDuration(int minutes) {
        if (minutes < 60) return minutes + " min";
        int hours = minutes / 60;
        int rest = minutes % 60;
        return hours + " h" + (rest > 0 ? " " + rest + " min" : "");
    }

    private static String count(int n, String one, String many) {
        return n + " " + (n > 1 ? many : one);
    }

    private static File downloads() {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
    }

    private File writeBackup(String prefix) throws Exception {
        return writeBackup(prefix, Store.all(this));
    }

    private File writeBackup(String prefix, List<Recipe> all) throws Exception {
        return writeBackup(prefix, all, true);
    }

    private File writeBackup(String prefix, List<Recipe> all, boolean includePhotos) throws Exception {
        File dir = downloads();
        dir.mkdirs();
        String name = prefix + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".zip";
        File out = new File(dir, name);
        ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out));
        try {
            zip.putNextEntry(new ZipEntry("recipes.json"));
            zip.write(Store.toJsonText(all).getBytes("UTF-8"));
            zip.closeEntry();
            ArrayList<String> done = new ArrayList<String>();
            for (Recipe r : all) {
                if (!includePhotos) break;
                File photo = Images.file(this, r.photo);
                if (r.photo.length() == 0 || !photo.isFile() || done.contains(r.photo)) continue;
                done.add(r.photo);
                zip.putNextEntry(new ZipEntry("photos/" + r.photo));
                InputStream in = new FileInputStream(photo);
                try {
                    Io.copy(in, zip, 20L * 1024 * 1024);
                } finally {
                    in.close();
                }
                zip.closeEntry();
            }
        } finally {
            zip.close();
        }
        // pour que le fichier apparaisse sur le PC par le cable USB
        MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()}, null, null);
        return out;
    }

    private void exportAll() {
        try {
            File out = writeBackup(EXPORT_PREFIX);
            List<Recipe> all = Store.all(this);
            status.setText(count(all.size(), "recette enregistrée", "recettes enregistrées")
                    + " dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void exportFavorites() {
        List<Recipe> all = Store.all(this);
        List<Recipe> favorites = new ArrayList<Recipe>();
        for (Recipe r : all) {
            if (r.favorite) favorites.add(r);
        }
        if (favorites.isEmpty()) {
            Ui.message(this, "Aucun favori", "Ajoutez d'abord des recettes aux favoris.");
            return;
        }
        try {
            File out = writeBackup("Recettes-favoris-", favorites);
            status.setText(count(favorites.size(), "recette favorite exportée", "recettes favorites exportées")
                    + " dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void exportNoPhotos() {
        List<Recipe> all = Store.all(this);
        if (all.isEmpty()) {
            Ui.message(this, "Aucune recette", "Ajoutez d'abord une recette.");
            return;
        }
        try {
            File out = writeBackup("Recettes-sans-photo-", all, false);
            status.setText(count(all.size(), "recette exportée sans photo", "recettes exportées sans photo")
                    + " dans Téléchargements :\n" + out.getName() + ", " + size(out.length()));
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void exportNotes() {
        List<Recipe> all = Store.all(this);
        List<Recipe> noted = new ArrayList<Recipe>();
        for (Recipe r : all) {
            if (r.note != null && r.note.trim().length() > 0) noted.add(r);
        }
        if (noted.isEmpty()) {
            Ui.message(this, "Aucune note", "Aucune recette n'a de note enregistrée.");
            return;
        }
        try {
            File out = writeBackup("Recettes-notes-", noted);
            status.setText(count(noted.size(), "recette avec note exportée", "recettes avec note exportées")
                    + " dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void exportQuick() {
        List<Recipe> all = Store.all(this);
        List<Recipe> quick = new ArrayList<Recipe>();
        for (Recipe r : all) {
            int time = r.prepMinutes + r.cookMinutes;
            if (time > 0 && time <= 30) quick.add(r);
        }
        if (quick.isEmpty()) {
            Ui.message(this, "Aucune recette rapide", "Aucune recette n'a un temps total de 30 minutes ou moins.");
            return;
        }
        try {
            File out = writeBackup("Recettes-rapides-", quick);
            status.setText(count(quick.size(), "recette rapide exportée", "recettes rapides exportées")
                    + " dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void exportSubset(String prefix, String description, String emptyTitle, String emptyMessage,
                              List<Recipe> chosen) {
        if (chosen.isEmpty()) {
            Ui.message(this, emptyTitle, emptyMessage);
            return;
        }
        try {
            File out = writeBackup(prefix, chosen);
            boolean invariant = description.startsWith("sans ") || description.startsWith("avec ")
                    || description.startsWith("de ") || description.startsWith("en ");
            String singular = description;
            if (!invariant && description.endsWith("s")) {
                singular = description.substring(0, description.length() - 1);
            }
            String phrase = chosen.size() + (chosen.size() > 1 ? " recettes " + description : " recette " + singular);
            status.setText(phrase + " dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void exportNoCategory() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.category == null || r.category.length() == 0) chosen.add(r);
        }
        exportSubset("Recettes-sans-categorie-", "sans catégorie", "Aucune recette sans catégorie",
                "Toutes les recettes ont une catégorie.", chosen);
    }

    private void exportWithPhoto() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.photo != null && r.photo.length() > 0) chosen.add(r);
        }
        exportSubset("Recettes-avec-photo-", "avec photo", "Aucune recette avec photo",
                "Aucune recette n'a de photo enregistrée.", chosen);
    }

    private void exportRecent() {
        List<Recipe> all = Store.all(this);
        long limit = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L;
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.created > limit) chosen.add(r);
        }
        exportSubset("Recettes-recentes-", "récentes", "Aucune recette récente",
                "Aucune recette n'a été ajoutée ces 30 derniers jours.", chosen);
    }

    private void exportModified() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.updated > 0) chosen.add(r);
        }
        exportSubset("Recettes-modifiees-", "modifiées", "Aucune recette modifiée",
                "Aucune recette n'a été modifiée depuis son ajout.", chosen);
    }

    private void exportLong() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.prepMinutes + r.cookMinutes > 60) chosen.add(r);
        }
        exportSubset("Recettes-longues-", "de plus d'une heure", "Aucune recette longue",
                "Aucune recette ne dépasse une heure au total.", chosen);
    }

    private void exportNoCreator() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.creator == null || r.creator.trim().length() == 0) chosen.add(r);
        }
        exportSubset("Recettes-sans-createur-", "sans créateur", "Aucune recette sans créateur",
                "Toutes les recettes ont un créateur.", chosen);
    }

    private void exportWithCreator() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.creator != null && r.creator.trim().length() > 0) chosen.add(r);
        }
        exportSubset("Recettes-avec-createur-", "avec créateur", "Aucune recette avec créateur",
                "Aucune recette n'a de créateur enregistré.", chosen);
    }

    private void exportNoNote() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.note == null || r.note.trim().length() == 0) chosen.add(r);
        }
        exportSubset("Recettes-sans-note-", "sans note", "Aucune recette sans note",
                "Toutes les recettes ont une note.", chosen);
    }

    private void exportVeryQuick() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            int time = r.prepMinutes + r.cookMinutes;
            if (time > 0 && time <= 15) chosen.add(r);
        }
        exportSubset("Recettes-15-min-", "de 15 minutes ou moins", "Aucune recette de 15 minutes ou moins",
                "Aucune recette n'a un temps total de 15 minutes ou moins.", chosen);
    }

    private void exportNoSteps() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.steps.isEmpty()) chosen.add(r);
        }
        exportSubset("Recettes-sans-etape-", "sans étape", "Aucune recette sans étape",
                "Toutes les recettes ont au moins une étape.", chosen);
    }

    private void exportNoIngredient() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.ingredients.isEmpty()) chosen.add(r);
        }
        exportSubset("Recettes-sans-ingredient-", "sans ingrédient", "Aucune recette sans ingrédient",
                "Toutes les recettes ont au moins un ingrédient.", chosen);
    }

    private void exportWithSteps() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            if (!all.get(i).steps.isEmpty()) chosen.add(all.get(i));
        }
        exportSubset("Recettes-avec-etape-", "avec étape", "Aucune recette avec étape",
                "Aucune recette n'a d'étape enregistrée.", chosen);
    }

    private void exportInProgress() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.steps.isEmpty() || allStepsDone(r)) continue;
            if (!doneStepTexts(r).isEmpty()) chosen.add(r);
        }
        exportSubset("Recettes-en-cours-", "en cours", "Aucune recette en cours",
                "Aucune recette n'a de progression en cours.", chosen);
    }

    private void exportNeverModified() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.updated <= 0) chosen.add(r);
        }
        exportSubset("Recettes-jamais-modifiees-", "jamais modifiées", "Aucune recette jamais modifiée",
                "Toutes les recettes ont déjà été modifiées après leur ajout.", chosen);
    }

    private void exportChecked() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            String raw = getSharedPreferences("coches", MODE_PRIVATE).getString(r.id, "");
            if (raw.length() == 0) continue;
            try {
                JSONArray a = new JSONArray(raw);
                if (a.length() > 0) chosen.add(r);
            } catch (Exception e) {
                // ignore
            }
        }
        exportSubset("Recettes-coches-", "avec ingrédients cochés", "Aucune recette avec ingrédients cochés",
                "Aucune recette n'a d'ingrédients cochés enregistrés.", chosen);
    }

    private void exportPortions() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.servings > 0) chosen.add(r);
        }
        exportSubset("Recettes-portions-", "avec portions", "Aucune recette avec portions",
                "Aucune recette n'a de nombre de portions renseigné.", chosen);
    }

    private void exportCooking() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.cookMinutes > 0) chosen.add(r);
        }
        exportSubset("Recettes-cuisson-", "avec temps de cuisson", "Aucune recette avec cuisson",
                "Aucune recette n'a de temps de cuisson renseigné.", chosen);
    }

    private void exportWithVideo() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.link != null && r.link.trim().length() > 0) chosen.add(r);
        }
        exportSubset("Recettes-video-", "avec lien vidéo", "Aucune recette avec lien vidéo",
                "Aucune recette n'a de lien de vidéo.", chosen);
    }

    private void exportWithoutVideo() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.link == null || r.link.trim().length() == 0) chosen.add(r);
        }
        exportSubset("Recettes-sans-video-", "sans lien vidéo", "Aucune recette sans lien vidéo",
                "Toutes les recettes ont un lien de vidéo.", chosen);
    }

    private void exportCategorizedRecipes() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            Recipe r = all.get(i);
            if (r.category != null && r.category.trim().length() > 0) chosen.add(r);
        }
        exportSubset("Recettes-classees-", "classées", "Aucune recette classée",
                "Aucune recette n'a de catégorie.", chosen);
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

    private boolean allStepsDone(Recipe r) {
        if (r.steps.isEmpty()) return false;
        ArrayList<String> done = doneStepTexts(r);
        if (done.isEmpty()) return false;
        for (int i = 0; i < r.steps.size(); i++) {
            if (!done.contains(r.steps.get(i))) return false;
        }
        return true;
    }

    private void exportFinished() {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            if (allStepsDone(all.get(i))) chosen.add(all.get(i));
        }
        exportSubset("Recettes-terminees-", "terminées", "Aucune recette terminée",
                "Aucune recette n'a toutes ses étapes faites.", chosen);
    }

    private ArrayList<File> backups() {
        ArrayList<File> files = new ArrayList<File>();
        File dir = downloads();
        File[] all = dir.listFiles();
        if (all != null) {
            for (int i = 0; i < all.length; i++) {
                File f = all[i];
                String low = f.getName().toLowerCase(Locale.US);
                if (f.isFile() && low.startsWith("recettes") && low.endsWith(".zip")) files.add(f);
            }
        }
        Collections.sort(files, new Comparator<File>() {
            public int compare(File a, File b) {
                if (a.lastModified() != b.lastModified()) return a.lastModified() > b.lastModified() ? -1 : 1;
                return b.getName().compareTo(a.getName());
            }
        });
        return files;
    }

    private static String size(long bytes) {
        if (bytes < 1024) return bytes + " o";
        if (bytes < 1024L * 1024L) return Math.round(bytes / 1024.0) + " Ko";
        return String.format(Locale.FRANCE, "%.1f Mo", bytes / (1024.0 * 1024.0));
    }

    private static String[] labels(List<File> files) {
        String[] labels = new String[files.size()];
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE);
        for (int i = 0; i < files.size(); i++) {
            File f = files.get(i);
            labels[i] = format.format(new Date(f.lastModified())) + ", " + size(f.length()) + ", " + f.getName();
        }
        return labels;
    }

    private void chooseFile() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Placez une sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        verifyAndChoose(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private static class BackupInfo {
        int recipes;
        int photos;
        int favorites;
        int notes;
        List<String> titles = new ArrayList<String>();
        List<String> ids = new ArrayList<String>();
    }

    private static String backupSummary(BackupInfo info) {
        String text = count(info.recipes, "recette", "recettes") + " et " + count(info.photos, "photo trouvée", "photos trouvées");
        if (info.favorites > 0) {
            text += " dont " + info.favorites + (info.favorites > 1 ? " favorites" : " favorite");
        }
        if (info.notes > 0) {
            text += " dont " + info.notes + " avec note";
        }
        return text;
    }

    private static String titlesText(List<String> titles) {
        if (titles.isEmpty()) return "";
        StringBuilder text = new StringBuilder("\n\nRecettes :\n");
        int max = Math.min(titles.size(), 10);
        for (int i = 0; i < max; i++) {
            String t = titles.get(i);
            if (t == null || t.trim().length() == 0) t = "(sans titre)";
            if (t.length() > 60) t = t.substring(0, 60) + "…";
            text.append("- ").append(t).append("\n");
        }
        if (titles.size() > max) {
            text.append("… et ").append(count(titles.size() - max, "autre", "autres"));
        }
        return text.toString();
    }

    private BackupInfo readBackup(File file) throws Exception {
        String json = null;
        int photos = 0;
        ZipInputStream zip = new ZipInputStream(new FileInputStream(file));
        try {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String n = entry.getName();
                if (n.equals("recipes.json")) {
                    json = new String(Io.bytes(zip, 20 * 1024 * 1024), "UTF-8");
                } else if (n.startsWith("photos/") && n.substring(7).matches("[A-Za-z0-9\\-]+\\.jpg")) {
                    photos++;
                }
            }
        } finally {
            zip.close();
        }
        if (json == null) throw new Exception("ce fichier n'est pas une sauvegarde");
        List<Recipe> list = Store.fromJsonText(json);
        BackupInfo info = new BackupInfo();
        info.recipes = list.size();
        info.photos = photos;
        for (Recipe r : list) {
            info.titles.add(r.title);
            info.ids.add(r.id);
            if (r.favorite) info.favorites++;
            if (r.note != null && r.note.trim().length() > 0) info.notes++;
        }
        return info;
    }

    private void verifyAndChoose(final File file) {
        final BackupInfo info;
        try {
            info = readBackup(file);
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible", "Impossible de lire cette sauvegarde : " + e.getMessage());
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Sauvegarde vérifiée")
                .setMessage(backupSummary(info) + "."
                        + titlesText(info.titles) + "\n\n"
                        + "« Fusionner » garde vos recettes actuelles et ajoute celles du fichier. "
                        + "« Remplacer tout » remplace toute votre liste. Une sauvegarde de sécurité sera créée avant.")
                .setPositiveButton("Fusionner", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        importFile(file, false);
                    }
                })
                .setNeutralButton("Remplacer tout", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        confirmReplace(file);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void chooseVerify() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Vérifier quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        verifyOnly(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void verifyOnly(File file) {
        try {
            BackupInfo info = readBackup(file);
            SimpleDateFormat when = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
            Ui.message(this, "Sauvegarde lisible", backupSummary(info)
                    + ".\n\n" + file.getName()
                    + "\n" + when.format(new Date(file.lastModified()))
                    + ", " + size(file.length())
                    + titlesText(info.titles));
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible", "Impossible de lire cette sauvegarde : " + e.getMessage());
        }
    }

    private void confirmReplace(final File file) {
        new AlertDialog.Builder(this)
                .setTitle("Remplacer toutes les recettes ?")
                .setMessage("Les recettes actuelles seront remplacées par celles de la sauvegarde.")
                .setPositiveButton("Remplacer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        importFile(file, true);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void importFile(File file, boolean replace) {
        File safety;
        try {
            safety = writeBackup(SAFETY_PREFIX);
        } catch (Exception e) {
            Ui.message(this, "Import annulé", "Impossible de créer la sauvegarde de sécurité : " + e.getMessage());
            return;
        }
        try {
            String json = null;
            ZipInputStream zip = new ZipInputStream(new FileInputStream(file));
            try {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    String n = entry.getName();
                    if (n.equals("recipes.json")) {
                        json = new String(Io.bytes(zip, 20 * 1024 * 1024), "UTF-8");
                    } else if (n.startsWith("photos/") && n.substring(7).matches("[A-Za-z0-9\\-]+\\.jpg")) {
                        File target = Images.file(this, n.substring(7));
                        if (target.exists()) continue;
                        File part = new File(getCacheDir(), "import-photo");
                        OutputStream out = new FileOutputStream(part);
                        try {
                            Io.copy(zip, out, 20L * 1024 * 1024);
                        } finally {
                            out.close();
                        }
                        part.renameTo(target);
                    }
                }
            } finally {
                zip.close();
            }
            if (json == null) throw new Exception("ce fichier n'est pas une sauvegarde");
            List<Recipe> recipes = Store.fromJsonText(json);
            boolean ok = replace ? Store.restore(this, recipes) : Store.merge(this, recipes);
            if (!ok) throw new Exception("enregistrement refusé");
            status.setText((replace ? count(recipes.size(), "recette remplacée", "recettes remplacées")
                    : count(recipes.size(), "recette importée", "recettes importées"))
                    + "\nSauvegarde de sécurité dans Téléchargements :\n" + safety.getName());
        } catch (Exception e) {
            status.setText("Import impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void verifyAll() {
        ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        int ok = 0;
        int bad = 0;
        int total = 0;
        int totalPhotos = 0;
        int totalFavorites = 0;
        int totalNotes = 0;
        long totalSize = 0;
        for (int i = 0; i < files.size(); i++) {
            try {
                BackupInfo info = readBackup(files.get(i));
                ok++;
                total += info.recipes;
                totalPhotos += info.photos;
                totalFavorites += info.favorites;
                totalNotes += info.notes;
                totalSize += files.get(i).length();
            } catch (Exception e) {
                bad++;
            }
        }
        String message = ok + (ok > 1 ? " sauvegardes lisibles" : " sauvegarde lisible")
                + (bad > 0 ? ", " + bad + (bad > 1 ? " illisibles" : " illisible") : "")
                + ".\n\n" + count(total, "recette trouvée", "recettes trouvées") + " au total."
                + "\n" + count(totalPhotos, "photo trouvée", "photos trouvées") + " au total.";
        if (totalFavorites > 0) {
            message += "\n" + count(totalFavorites, "favorite trouvée", "favorites trouvées") + " au total.";
        }
        if (totalNotes > 0) {
            message += "\n" + totalNotes + " avec note au total.";
        }
        if (ok > 0) {
            message += "\nTaille totale : " + size(totalSize) + ".";
        }
        Ui.message(this, "Vérification terminée", message);
    }

    private void verifyLatest() {
        ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        File file = files.get(0);
        try {
            BackupInfo info = readBackup(file);
            SimpleDateFormat when = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
            Ui.message(this, "Dernière sauvegarde lisible", backupSummary(info)
                    + ".\n\n" + file.getName()
                    + "\n" + when.format(new Date(file.lastModified()))
                    + ", " + size(file.length())
                    + titlesText(info.titles));
        } catch (Exception e) {
            Ui.message(this, "Dernière sauvegarde illisible",
                    file.getName() + ". Impossible de lire cette sauvegarde. " + e.getMessage());
        }
    }

    private void verifyOldest() {
        ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        File file = files.get(files.size() - 1);
        try {
            BackupInfo info = readBackup(file);
            SimpleDateFormat when = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
            Ui.message(this, "Plus ancienne sauvegarde lisible", backupSummary(info)
                    + ".\n\n" + file.getName()
                    + "\n" + when.format(new Date(file.lastModified()))
                    + ", " + size(file.length())
                    + titlesText(info.titles));
        } catch (Exception e) {
            Ui.message(this, "Plus ancienne sauvegarde illisible",
                    file.getName() + ". Impossible de lire cette sauvegarde. " + e.getMessage());
        }
    }

    private void chooseMissing() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        showMissingFromBackup(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void showMissingFromBackup(File file) {
        final BackupInfo info;
        try {
            info = readBackup(file);
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible", "Impossible de lire cette sauvegarde : " + e.getMessage());
            return;
        }
        ArrayList<String> backupIds = new ArrayList<String>();
        ArrayList<String> backupTitles = new ArrayList<String>();
        for (int i = 0; i < info.recipes; i++) {
            String id = i < info.ids.size() && info.ids.get(i) != null ? info.ids.get(i) : "";
            if (id.length() > 0) backupIds.add(id);
            String rawTitle = i < info.titles.size() && info.titles.get(i) != null ? info.titles.get(i) : "";
            String title = rawTitle.trim().toLowerCase(Locale.FRENCH);
            if (title.length() > 0) backupTitles.add(title);
        }
        List<Recipe> current = Store.all(this);
        ArrayList<String> missing = new ArrayList<String>();
        for (int i = 0; i < current.size(); i++) {
            Recipe r = current.get(i);
            if (r.id != null && backupIds.contains(r.id)) continue;
            String title = r.title == null ? "" : r.title.trim();
            if (title.length() > 0 && backupTitles.contains(title.toLowerCase(Locale.FRENCH))) continue;
            missing.add(title);
        }
        StringBuilder message = new StringBuilder();
        message.append("Sauvegarde : ").append(file.getName())
                .append("\n\n");
        if (missing.isEmpty()) {
            message.append("Aucune recette absente : toutes les recettes de l'application sont dans cette sauvegarde.");
        } else {
            message.append(missing.size())
                    .append(missing.size() > 1 ? " recettes de l'application absentes de cette sauvegarde :\n"
                            : " recette de l'application absente de cette sauvegarde :\n");
            int max = Math.min(missing.size(), 10);
            for (int i = 0; i < max; i++) {
                String t = missing.get(i);
                if (t == null || t.trim().length() == 0) t = "(sans titre)";
                if (t.length() > 60) t = t.substring(0, 60) + "…";
                message.append("- ").append(t).append("\n");
            }
            if (missing.size() > max) {
                message.append("… et ").append(count(missing.size() - max, "autre", "autres"));
            }
        }
        Ui.message(this, "Recettes absentes de la sauvegarde", message.toString());
    }

    private void chooseExportCategory() {
        List<Recipe> all = Store.all(this);
        ArrayList<String> categories = new ArrayList<String>();
        boolean hasNone = false;
        for (int i = 0; i < all.size(); i++) {
            String cat = all.get(i).category;
            if (cat == null || cat.length() == 0) hasNone = true;
            else if (!categories.contains(cat)) categories.add(cat);
        }
        if (categories.isEmpty() && !hasNone) {
            Ui.message(this, "Aucune catégorie", "Aucune recette n'a de catégorie enregistrée.");
            return;
        }
        Collections.sort(categories, String.CASE_INSENSITIVE_ORDER);
        if (hasNone) categories.add("Sans catégorie");
        final String[] items = categories.toArray(new String[categories.size()]);
        new AlertDialog.Builder(this)
                .setTitle("Exporter quelle catégorie ?")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        exportCategory(items[which]);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void exportCategory(String category) {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        boolean noCategory = "Sans catégorie".equals(category);
        for (int i = 0; i < all.size(); i++) {
            String cat = all.get(i).category;
            if (noCategory) {
                if (cat == null || cat.length() == 0) chosen.add(all.get(i));
            } else if (category.equals(cat)) {
                chosen.add(all.get(i));
            }
        }
        if (chosen.isEmpty()) {
            Ui.message(this, "Aucune recette", noCategory
                    ? "Aucune recette n'est sans catégorie." : "Aucune recette n'est dans cette catégorie.");
            return;
        }
        try {
            if (noCategory) {
                File out = writeBackup("Recettes-sans-categorie-", chosen);
                status.setText(count(chosen.size(), "recette sans catégorie exportée", "recettes sans catégorie exportées")
                        + " dans Téléchargements :\n" + out.getName());
            } else {
                File out = writeBackup("Recettes-" + safeName(category) + "-", chosen);
                status.setText(count(chosen.size(), "recette exportée", "recettes exportées")
                        + " de la catégorie « " + category + " » dans Téléchargements :\n" + out.getName());
            }
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private static String safeName(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')) {
                out.append(ch);
            } else if (ch == 'é' || ch == 'è' || ch == 'ê') {
                out.append('e');
            } else if (ch == ' ') {
                out.append('-');
            }
        }
        return out.length() == 0 ? "categorie" : out.toString();
    }

    private void chooseDelete() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        confirmDelete(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDelete(final File file) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer cette sauvegarde ?")
                .setMessage(file.getName() + "\n\nLes recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (file.delete()) status.setText("Sauvegarde supprimée : " + file.getName());
                        else status.setText("Suppression impossible : " + file.getName());
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void chooseShare() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Partager quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        share(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void share(File file) {
        Uri stream = Build.VERSION.SDK_INT >= 24 ? ShareProvider.sharedUri(this, file) : Uri.fromFile(file);
        if (stream == null) {
            Ui.message(this, "Partage impossible", "Impossible de préparer ce fichier.");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/zip");
        send.putExtra(Intent.EXTRA_STREAM, stream);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.putExtra(Intent.EXTRA_SUBJECT, file.getName());
        try {
            startActivity(Intent.createChooser(send, "Partager la sauvegarde"));
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Partage impossible", "Aucune application ne peut recevoir ce fichier.");
        }
    }

    private void chooseRename() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Renommer quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        promptRename(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void promptRename(final File file) {
        final EditText field = Ui.field(this, "Nouveau nom", false);
        field.setText(file.getName());
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Renommer la sauvegarde")
                .setView(field)
                .setPositiveButton("Renommer", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String name = field.getText().toString().trim();
                if (name.length() == 0) {
                    field.setError("Nom vide");
                    return;
                }
                if (!name.toLowerCase(Locale.US).endsWith(".zip")) name = name + ".zip";
                if (!name.toLowerCase(Locale.US).startsWith("recettes")) name = "Recettes-" + name;
                File target = new File(downloads(), name);
                if (target.exists() && !target.getAbsolutePath().equals(file.getAbsolutePath())) {
                    field.setError("Ce nom existe déjà");
                    return;
                }
                if (file.renameTo(target)) {
                    status.setText("Sauvegarde renommée : " + target.getName());
                    dialog.dismiss();
                    updateSummary();
                } else {
                    field.setError("Renommage impossible");
                }
            }
        });
    }

    private void chooseCopy() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Copier quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        copyBackup(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void copyBackup(File file) {
        try {
            String name = file.getName();
            String base = name.toLowerCase(Locale.US).endsWith(".zip")
                    ? name.substring(0, name.length() - 4) : name;
            File target = new File(downloads(), base + "-copie.zip");
            int n = 2;
            while (target.exists()) {
                target = new File(downloads(), base + "-copie" + n + ".zip");
                n++;
            }
            InputStream in = new FileInputStream(file);
            OutputStream out = new FileOutputStream(target);
            try {
                Io.copy(in, out, 30L * 1024 * 1024);
            } finally {
                out.close();
                in.close();
            }
            MediaScannerConnection.scanFile(this, new String[]{target.getAbsolutePath()}, null, null);
            status.setText("Sauvegarde copiée : " + target.getName());
            updateSummary();
        } catch (Exception e) {
            status.setText("Copie impossible : " + e.getMessage());
        }
    }

    private void confirmDeleteAll() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer toutes les sauvegardes ?")
                .setMessage("Suppression de " + count(files.size(), "fichier", "fichiers") + " de Téléchargements.\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer tout", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < files.size(); i++) {
                            if (files.get(i).delete()) deleted++;
                        }
                        status.setText(count(deleted, "sauvegarde supprimée", "sauvegardes supprimées") + ".");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDeleteOld() {
        final ArrayList<File> old = new ArrayList<File>();
        long limit = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L;
        ArrayList<File> files = backups();
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).lastModified() < limit) old.add(files.get(i));
        }
        if (old.isEmpty()) {
            Ui.message(this, "Aucune vieille sauvegarde",
                    "Aucune sauvegarde ne date de plus de 30 jours.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les vieilles sauvegardes ?")
                .setMessage("Suppression des sauvegardes de plus de 30 jours, " + count(old.size(), "fichier", "fichiers") + ".\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < old.size(); i++) {
                            if (old.get(i).delete()) deleted++;
                        }
                        status.setText(count(deleted, "sauvegarde supprimée", "sauvegardes supprimées") + ".");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDeleteRecent() {
        final ArrayList<File> old = new ArrayList<File>();
        long limit = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L;
        ArrayList<File> files = backups();
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).lastModified() < limit) old.add(files.get(i));
        }
        if (old.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde ancienne",
                    "Aucune sauvegarde ne date de plus de 7 jours.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les sauvegardes de plus de 7 jours ?")
                .setMessage("Suppression des sauvegardes de plus de 7 jours, " + count(old.size(), "fichier", "fichiers") + ".\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < old.size(); i++) {
                            if (old.get(i).delete()) deleted++;
                        }
                        status.setText(count(deleted, "sauvegarde supprimée", "sauvegardes supprimées") + ".");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDeleteUnreadable() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        final ArrayList<File> bad = new ArrayList<File>();
        for (int i = 0; i < files.size(); i++) {
            try {
                readBackup(files.get(i));
            } catch (Exception e) {
                bad.add(files.get(i));
            }
        }
        if (bad.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde illisible",
                    "Toutes les sauvegardes de Téléchargements peuvent être lues.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les sauvegardes illisibles ?")
                .setMessage("Suppression des sauvegardes illisibles, " + count(bad.size(), "fichier", "fichiers") + ".\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < bad.size(); i++) {
                            if (bad.get(i).delete()) deleted++;
                        }
                        status.setText(count(deleted, "sauvegarde illisible supprimée", "sauvegardes illisibles supprimées") + ".");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDeleteEmpty() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        final ArrayList<File> empty = new ArrayList<File>();
        for (int i = 0; i < files.size(); i++) {
            try {
                BackupInfo info = readBackup(files.get(i));
                if (info.recipes == 0) empty.add(files.get(i));
            } catch (Exception e) {
                // les sauvegardes illisibles ont leur propre lien
            }
        }
        if (empty.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde vide",
                    "Toutes les sauvegardes lisibles contiennent au moins une recette.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les sauvegardes sans recette ?")
                .setMessage("Suppression des sauvegardes sans recette, " + count(empty.size(), "fichier", "fichiers") + ".\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < empty.size(); i++) {
                            if (empty.get(i).delete()) deleted++;
                        }
                        status.setText(count(deleted, "sauvegarde vide supprimée", "sauvegardes vides supprimées") + ".");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDeleteVeryOld() {
        final ArrayList<File> old = new ArrayList<File>();
        long limit = System.currentTimeMillis() - 90L * 24L * 60L * 60L * 1000L;
        ArrayList<File> files = backups();
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).lastModified() < limit) old.add(files.get(i));
        }
        if (old.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde très ancienne",
                    "Aucune sauvegarde ne date de plus de 90 jours.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer les sauvegardes de plus de 90 jours ?")
                .setMessage("Suppression des sauvegardes de plus de 90 jours, " + count(old.size(), "fichier", "fichiers") + ".\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < old.size(); i++) {
                            if (old.get(i).delete()) deleted++;
                        }
                        status.setText(count(deleted, "sauvegarde supprimée", "sauvegardes supprimées") + ".");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void chooseListAll() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Lister quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        listBackupTitles(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void listBackupTitles(File file) {
        try {
            BackupInfo info = readBackup(file);
            StringBuilder sb = new StringBuilder();
            sb.append(info.recipes).append(info.recipes > 1 ? " recettes dans " : " recette dans ")
                    .append(file.getName()).append(" :\n\n");
            if (info.titles.isEmpty()) {
                sb.append("(aucune recette)");
            } else {
                for (int i = 0; i < info.titles.size(); i++) {
                    String t = info.titles.get(i);
                    if (t == null || t.trim().length() == 0) t = "(sans titre)";
                    sb.append(i + 1).append(". ").append(t.trim()).append("\n");
                }
            }
            Ui.message(this, "Recettes de la sauvegarde", sb.toString().trim());
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible", "Impossible de lire cette sauvegarde : " + e.getMessage());
        }
    }

    private void chooseCompareTwo() {
        final ArrayList<File> files = backups();
        if (files.size() < 2) {
            Ui.message(this, "Pas assez de sauvegardes",
                    "Il faut au moins deux sauvegardes dans Téléchargements pour les comparer.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Comparer : première sauvegarde")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        chooseCompareSecond(files, which);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void chooseCompareSecond(final ArrayList<File> files, final int first) {
        ArrayList<File> others = new ArrayList<File>();
        for (int i = 0; i < files.size(); i++) {
            if (i != first) others.add(files.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Comparer : deuxième sauvegarde")
                .setItems(labels(others), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        compareTwoBackups(files.get(first), others.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private static void addFileIdentity(BackupInfo info, ArrayList<String> ids, ArrayList<String> titles) {
        for (int i = 0; i < info.titles.size(); i++) {
            String title = info.titles.get(i) == null ? "" : info.titles.get(i).trim().toLowerCase(Locale.FRENCH);
            titles.add(title);
            String id = i < info.ids.size() && info.ids.get(i) != null ? info.ids.get(i) : "";
            ids.add(id);
        }
    }

    private static boolean containsRecipe(String id, String title, ArrayList<String> ids, ArrayList<String> titles) {
        if (id != null && id.length() > 0 && ids.contains(id)) return true;
        return title != null && title.length() > 0 && titles.contains(title);
    }

    private static void appendTitlePreview(StringBuilder message, String heading, ArrayList<String> titles) {
        if (titles.isEmpty()) return;
        message.append("\n\n").append(heading).append(" :\n");
        int max = Math.min(titles.size(), 10);
        for (int i = 0; i < max; i++) {
            String t = titles.get(i);
            if (t == null || t.trim().length() == 0) t = "(sans titre)";
            if (t.length() > 60) t = t.substring(0, 60) + "…";
            message.append("- ").append(t).append("\n");
        }
        if (titles.size() > max) {
            message.append("… et ").append(count(titles.size() - max, "autre", "autres"));
        }
    }

    private void compareTwoBackups(File firstFile, File secondFile) {
        final BackupInfo first;
        final BackupInfo second;
        try {
            first = readBackup(firstFile);
            second = readBackup(secondFile);
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible",
                    "Impossible de lire une des sauvegardes : " + e.getMessage());
            return;
        }
        ArrayList<String> firstIds = new ArrayList<String>();
        ArrayList<String> firstTitles = new ArrayList<String>();
        ArrayList<String> secondIds = new ArrayList<String>();
        ArrayList<String> secondTitles = new ArrayList<String>();
        addFileIdentity(first, firstIds, firstTitles);
        addFileIdentity(second, secondIds, secondTitles);
        int common = 0;
        ArrayList<String> onlyFirst = new ArrayList<String>();
        ArrayList<String> onlySecond = new ArrayList<String>();
        for (int i = 0; i < firstTitles.size(); i++) {
            String id = i < firstIds.size() ? firstIds.get(i) : "";
            String raw = i < first.titles.size() ? first.titles.get(i) : "";
            String title = firstTitles.get(i);
            if (containsRecipe(id, title, secondIds, secondTitles)) common++;
            else onlyFirst.add(raw);
        }
        for (int i = 0; i < secondTitles.size(); i++) {
            String id = i < secondIds.size() ? secondIds.get(i) : "";
            String raw = i < second.titles.size() ? second.titles.get(i) : "";
            String title = secondTitles.get(i);
            if (!containsRecipe(id, title, firstIds, firstTitles)) onlySecond.add(raw);
        }
        StringBuilder message = new StringBuilder();
        message.append("Première : ").append(firstFile.getName())
                .append(", ").append(count(first.recipes, "recette", "recettes")).append("\n");
        message.append("Deuxième : ").append(secondFile.getName())
                .append(", ").append(count(second.recipes, "recette", "recettes")).append("\n\n");
        message.append(count(common, "recette commune", "recettes communes")).append(".\n");
        message.append("Seulement dans la première : ").append(onlyFirst.size()).append(".\n");
        message.append("Seulement dans la deuxième : ").append(onlySecond.size()).append(".");
        appendTitlePreview(message, "Dans la première seulement", onlyFirst);
        appendTitlePreview(message, "Dans la deuxième seulement", onlySecond);
        Ui.message(this, "Comparaison des deux sauvegardes", message.toString());
    }

    private void exportInventory() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        try {
            File dir = downloads();
            dir.mkdirs();
            String name = "Recettes-inventaire-"
                    + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".txt";
            File out = new File(dir, name);
            SimpleDateFormat when = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
            StringBuilder text = new StringBuilder();
            text.append("Inventaire des sauvegardes\n\n");
            long total = 0;
            for (int i = 0; i < files.size(); i++) {
                File f = files.get(i);
                total += f.length();
                String count = "illisible";
                try {
                    BackupInfo info = readBackup(f);
                    count = info.recipes + (info.recipes > 1 ? " recettes" : " recette");
                } catch (Exception e) {
                    // fichier illisible
                }
                text.append(when.format(new Date(f.lastModified()))).append(", ")
                        .append(size(f.length())).append(", ").append(count)
                        .append("\n").append(f.getName()).append("\n\n");
            }
            text.append(count(files.size(), "sauvegarde", "sauvegardes"))
                    .append(", ").append(size(total)).append(" au total\n");
            FileOutputStream stream = new FileOutputStream(out);
            try {
                stream.write(text.toString().getBytes("UTF-8"));
            } finally {
                stream.close();
            }
            MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()}, null, null);
            status.setText("Inventaire enregistré dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Inventaire impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void chooseCompare() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucune sauvegarde dans le dossier Téléchargements.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Comparer quelle sauvegarde ?")
                .setItems(labels(files), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        compareBackup(files.get(which));
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void compareBackup(File file) {
        final BackupInfo info;
        try {
            info = readBackup(file);
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible", "Impossible de lire cette sauvegarde : " + e.getMessage());
            return;
        }
        List<Recipe> current = Store.all(this);
        ArrayList<String> currentIds = new ArrayList<String>();
        ArrayList<String> currentTitles = new ArrayList<String>();
        for (Recipe r : current) {
            currentIds.add(r.id);
            currentTitles.add(r.title == null ? "" : r.title.trim().toLowerCase(Locale.FRENCH));
        }
        int existing = 0;
        ArrayList<String> newTitles = new ArrayList<String>();
        for (int i = 0; i < info.recipes; i++) {
            String id = i < info.ids.size() ? info.ids.get(i) : "";
            String rawTitle = i < info.titles.size() && info.titles.get(i) != null ? info.titles.get(i) : "";
            String title = rawTitle.trim().toLowerCase(Locale.FRENCH);
            if (id.length() > 0 && currentIds.contains(id)) existing++;
            else if (title.length() > 0 && currentTitles.contains(title)) existing++;
            else newTitles.add(rawTitle);
        }
        int fresh = info.recipes - existing;
        SimpleDateFormat when = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
        StringBuilder message = new StringBuilder();
        message.append("Sauvegarde : ").append(file.getName())
                .append("\n").append(when.format(new Date(file.lastModified())))
                .append(", ").append(size(file.length()))
                .append("\n\n")
                .append(count(info.recipes, "recette dans la sauvegarde", "recettes dans la sauvegarde")).append(".\n")
                .append(existing).append(" déjà dans l'application.\n")
                .append(count(fresh, "nouvelle recette", "nouvelles recettes")).append(".");
        if (info.favorites > 0) {
            message.append("\nDont ").append(info.favorites).append(info.favorites > 1 ? " favorites." : " favorite.");
        }
        if (newTitles.isEmpty()) {
            message.append("\nAucune nouvelle recette.");
        } else {
            message.append("\n\nNouvelles recettes :\n");
            int max = Math.min(newTitles.size(), 10);
            for (int i = 0; i < max; i++) {
                String t = newTitles.get(i);
                if (t == null || t.trim().length() == 0) t = "(sans titre)";
                if (t.length() > 60) t = t.substring(0, 60) + "…";
                message.append("- ").append(t).append("\n");
            }
            if (newTitles.size() > max) {
                message.append("… et ").append(count(newTitles.size() - max, "autre", "autres"));
            }
        }
        Ui.message(this, "Comparaison de la sauvegarde", message.toString());
    }

    private void chooseExportCreator() {
        List<Recipe> all = Store.all(this);
        ArrayList<String> creators = new ArrayList<String>();
        for (int i = 0; i < all.size(); i++) {
            String creator = all.get(i).creator == null ? "" : all.get(i).creator.trim();
            if (creator.length() == 0) continue;
            boolean known = false;
            for (int j = 0; j < creators.size(); j++) {
                if (creators.get(j).equalsIgnoreCase(creator)) {
                    known = true;
                    break;
                }
            }
            if (!known) creators.add(creator);
        }
        if (creators.isEmpty()) {
            Ui.message(this, "Aucun créateur", "Aucune recette n'a de créateur enregistré.");
            return;
        }
        Collections.sort(creators, String.CASE_INSENSITIVE_ORDER);
        final String[] items = creators.toArray(new String[creators.size()]);
        new AlertDialog.Builder(this)
                .setTitle("Exporter quel créateur ?")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        exportCreator(items[which]);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void exportCreator(String creator) {
        List<Recipe> all = Store.all(this);
        List<Recipe> chosen = new ArrayList<Recipe>();
        for (int i = 0; i < all.size(); i++) {
            String name = all.get(i).creator == null ? "" : all.get(i).creator.trim();
            if (name.equalsIgnoreCase(creator)) chosen.add(all.get(i));
        }
        if (chosen.isEmpty()) {
            Ui.message(this, "Aucune recette", "Aucune recette n'est de ce créateur.");
            return;
        }
        try {
            File out = writeBackup("Recettes-" + safeName(creator) + "-", chosen);
            status.setText(count(chosen.size(), "recette exportée", "recettes exportées")
                    + " du créateur « " + creator + " » dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void pickOtherFile() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Choisir une sauvegarde"), PICK_ZIP);
        } catch (ActivityNotFoundException e) {
            Ui.message(this, "Impossible", "Aucune application de fichiers n'est disponible.");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_ZIP || result != RESULT_OK || data == null || data.getData() == null) return;
        File tmp = new File(getCacheDir(), "import-externe.zip");
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            if (in == null) throw new Exception("fichier introuvable");
            OutputStream out = new FileOutputStream(tmp);
            try {
                Io.copy(in, out, 30L * 1024 * 1024);
            } finally {
                out.close();
                in.close();
            }
            verifyAndChoose(tmp);
        } catch (Exception e) {
            Ui.message(this, "Fichier illisible", "Impossible de lire le fichier choisi : " + e.getMessage());
        }
    }

    private void exportText() {
        try {
            File dir = downloads();
            dir.mkdirs();
            String name = "Recettes-texte-"
                    + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".txt";
            File out = new File(dir, name);
            List<Recipe> all = Store.all(this);
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < all.size(); i++) {
                Recipe r = all.get(i);
                if (i > 0) text.append("\n\n------------------------------\n\n");
                text.append(r.title).append("\n\n");
                StringBuilder details = new StringBuilder();
                if (r.creator != null && r.creator.length() > 0) {
                    details.append("Recette de @").append(r.creator);
                }
                if (r.servings > 0) {
                    if (details.length() > 0) details.append("  ·  ");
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
                    for (int j = 0; j < r.ingredients.size(); j++) {
                        String s = r.ingredients.get(j);
                        if (s.endsWith(":")) text.append(s).append("\n");
                        else text.append("- ").append(s).append("\n");
                    }
                    text.append("\n");
                }
                if (!r.steps.isEmpty()) {
                    text.append("Étapes :\n");
                    for (int j = 0; j < r.steps.size(); j++) {
                        text.append(j + 1).append(". ").append(r.steps.get(j)).append("\n");
                    }
                }
                if (r.link != null && r.link.length() > 0) text.append("\nVidéo : ").append(r.link).append("\n");
                if (r.note.length() > 0) text.append("\nNote : ").append(r.note).append("\n");
            }
            FileOutputStream stream = new FileOutputStream(out);
            try {
                stream.write(text.toString().getBytes("UTF-8"));
            } finally {
                stream.close();
            }
            MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()}, null, null);
            status.setText(count(all.size(), "recette exportée", "recettes exportées")
                    + " dans Téléchargements :\n" + out.getName());
        } catch (Exception e) {
            status.setText("Export texte impossible : " + e.getMessage());
        }
    }
}
