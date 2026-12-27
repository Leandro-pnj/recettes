package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.media.MediaScannerConnection;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Exporter / importer toutes les recettes (dossier Telechargements). */
public class BackupActivity extends Screen {
    private TextView status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        build("Sauvegarde");
        content.addView(Ui.text(this, "Le fichier est rangé dans le dossier Téléchargements (Download) de la tablette.",
                18, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 10));
        Button export = Ui.button(this, "Exporter mes recettes", true);
        export.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportAll();
            }
        });
        content.addView(export, Ui.lp(this, Ui.MATCH, Ui.WRAP, 24));
        Button load = Ui.button(this, "Importer une sauvegarde", false);
        load.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseFile();
            }
        });
        content.addView(load, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12));
        status = Ui.text(this, "", 18, Ui.INK);
        content.addView(status, Ui.lp(this, Ui.MATCH, Ui.WRAP, 20));
    }

    private static File downloads() {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
    }

    private void exportAll() {
        try {
            File dir = downloads();
            dir.mkdirs();
            String name = "Recettes-sauvegarde-"
                    + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".zip";
            File out = new File(dir, name);
            List<Recipe> all = Store.all(this);
            ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out));
            try {
                zip.putNextEntry(new ZipEntry("recipes.json"));
                zip.write(Store.toJsonText(all).getBytes("UTF-8"));
                zip.closeEntry();
                ArrayList<String> done = new ArrayList<String>();
                for (Recipe r : all) {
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
            status.setText(all.size() + " recette(s) enregistrée(s) dans :\nTéléchargements / " + name);
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
    }

    private void chooseFile() {
        final ArrayList<String> names = new ArrayList<String>();
        String[] all = downloads().list();
        if (all != null) {
            for (String n : all) {
                String low = n.toLowerCase(Locale.US);
                if (low.startsWith("recettes") && low.endsWith(".zip")) names.add(n);
            }
        }
        if (names.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Placez un fichier Recettes-sauvegarde....zip dans le dossier Download.");
            return;
        }
        String[] sorted = names.toArray(new String[names.size()]);
        Arrays.sort(sorted, Collections.reverseOrder());
        final String[] choices = sorted;
        new AlertDialog.Builder(this)
                .setTitle("Quelle sauvegarde ?")
                .setItems(choices, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        importFile(new File(downloads(), choices[which]));
                    }
                })
                .show();
    }

    private void importFile(File file) {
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
            if (!Store.merge(this, recipes)) throw new Exception("enregistrement refusé");
            status.setText(recipes.size() + " recette(s) importée(s). Vos autres recettes sont conservées.");
        } catch (Exception e) {
            status.setText("Import impossible : " + e.getMessage());
        }
    }
}
