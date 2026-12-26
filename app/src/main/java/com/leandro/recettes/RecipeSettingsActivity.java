package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;

/** Reglages d'une recette : lien TikTok et ouverture directe. */
public class RecipeSettingsActivity extends Screen {
    private Recipe recipe;
    private EditText link;
    private Switch direct;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        recipe = Store.get(this, getIntent().getStringExtra("id"));
        if (recipe == null) {
            finish();
            return;
        }
        build("Réglages");
        content.addView(Ui.text(this, recipe.title, 19, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        StringBuilder summary = new StringBuilder();
        if (recipe.servings > 0) {
            summary.append("Pour ").append(recipe.servings).append(recipe.servings > 1 ? " personnes" : " personne");
        }
        if (recipe.prepMinutes > 0) {
            if (summary.length() > 0) summary.append("  ·  ");
            summary.append("Préparation : ").append(recipe.prepMinutes).append(" min");
        }
        if (recipe.cookMinutes > 0) {
            if (summary.length() > 0) summary.append("  ·  ");
            summary.append("Cuisson : ").append(recipe.cookMinutes).append(" min");
        }
        if (recipe.category != null && recipe.category.length() > 0) {
            if (summary.length() > 0) summary.append("  ·  ");
            summary.append("Catégorie : ").append(recipe.category);
        }
        if (summary.length() > 0) {
            content.addView(Ui.text(this, summary.toString(), 16, Ui.GREY), Ui.lp(this, Ui.MATCH, Ui.WRAP, 4));
        }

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
