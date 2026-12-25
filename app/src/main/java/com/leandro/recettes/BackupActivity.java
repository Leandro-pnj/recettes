package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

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

    private TextView status;
    private TextView summary;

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
        TextView deleteAll = Ui.link(this, "Supprimer toutes les sauvegardes");
        deleteAll.setTextColor(Ui.GREY);
        deleteAll.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmDeleteAll();
            }
        });
        content.addView(deleteAll, Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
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
        ArrayList<File> files = backups();
        if (files.isEmpty()) {
            summary.setText("Aucune sauvegarde dans Téléchargements");
            return;
        }
        long total = 0;
        for (int i = 0; i < files.size(); i++) total += files.get(i).length();
        summary.setText(files.size() + (files.size() > 1 ? " sauvegardes dans Téléchargements" : " sauvegarde dans Téléchargements")
                + "  ·  " + size(total) + " au total");
    }

    private static File downloads() {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
    }

    private File writeBackup(String prefix) throws Exception {
        File dir = downloads();
        dir.mkdirs();
        String name = prefix + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".zip";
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
        return out;
    }

    private void exportAll() {
        try {
            File out = writeBackup(EXPORT_PREFIX);
            List<Recipe> all = Store.all(this);
            status.setText(all.size() + " recette(s) enregistrée(s) dans :\nTéléchargements / " + out.getName());
        } catch (Exception e) {
            status.setText("Export impossible : " + e.getMessage());
        }
        updateSummary();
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
            labels[i] = format.format(new Date(f.lastModified())) + "  ·  " + size(f.length()) + "  ·  " + f.getName();
        }
        return labels;
    }

    private void chooseFile() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Placez un fichier Recettes-sauvegarde....zip dans le dossier Download.");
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

    private void verifyAndChoose(final File file) {
        int count;
        int photos;
        try {
            String json = null;
            photos = 0;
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
            count = Store.fromJsonText(json).size();
        } catch (Exception e) {
            Ui.message(this, "Sauvegarde illisible", "Impossible de lire cette sauvegarde : " + e.getMessage());
            return;
        }
        final int total = count;
        final int photoCount = photos;
        new AlertDialog.Builder(this)
                .setTitle("Sauvegarde vérifiée")
                .setMessage(total + " recette(s) et " + photoCount + " photo(s) trouvée(s).\n\n"
                        + "« Fusionner » garde vos recettes actuelles et ajoute celles du fichier. "
                        + "« Remplacer tout » remplace toute votre liste ; une sauvegarde de sécurité sera créée avant.")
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
            status.setText((replace ? "Recettes remplacées : " : "Recettes importées : ")
                    + recipes.size() + "\nSauvegarde de sécurité : Téléchargements / " + safety.getName());
        } catch (Exception e) {
            status.setText("Import impossible : " + e.getMessage());
        }
        updateSummary();
    }

    private void chooseDelete() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucun fichier Recettes....zip dans le dossier Download.");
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
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucun fichier Recettes....zip dans le dossier Download.");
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
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/zip");
        send.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(file));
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
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucun fichier Recettes....zip dans le dossier Download.");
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

    private void confirmDeleteAll() {
        final ArrayList<File> files = backups();
        if (files.isEmpty()) {
            Ui.message(this, "Aucune sauvegarde", "Il n'y a aucun fichier Recettes....zip dans le dossier Download.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Supprimer toutes les sauvegardes ?")
                .setMessage(files.size() + " fichier(s) Recettes...zip seront supprimés de Téléchargements.\n\n"
                        + "Les recettes de l'application ne sont pas modifiées.")
                .setPositiveButton("Supprimer tout", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int deleted = 0;
                        for (int i = 0; i < files.size(); i++) {
                            if (files.get(i).delete()) deleted++;
                        }
                        status.setText(deleted + " sauvegarde(s) supprimée(s).");
                        updateSummary();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }
}
