package com.leandro.recettes;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.media.MediaScannerConnection;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.Environment;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** La recette, etape par etape, affichee par-dessus la grille. */
final class RecipeView extends LinearLayout {
    interface Listener {
        void onClose();

        void onVideo(String link);
    }

    static final float TITLE_SP = 28;

    final Recipe recipe;
    final PhotoView photo;
    final TextView title;
    private final Listener listener;
    private final FrameLayout holder;
    private final TextView indicator;
    private final TextView mode;
    private final LinearLayout navigation;
    private final Button previous;
    private final Button next;
    private final TextView stepPosition;
    private final TextView timerLabel;
    private TextView timerPause;
    private TextView timerMore;
    private TextView timerLess;
    private TextView timerMoreFive;
    private TextView timerMoreTen;
    private TextView timerLessFive;
    private TextView timerLessTen;
    private TextView timerStop;
    private TextView timerAgain;
    private TextView clearChecked;
    private TextView checkAll;
    private TextView hideChecked;
    private TextView invertChecked;
    private TextView countCheckedLink;
    private TextView photoToggle;
    private boolean hideCheckedOn;
    private boolean photoHidden;
    private TextView remainingLabel;
    private TextView copyRemaining;
    private TextView shareRemaining;
    private TextView copyChecked;
    private TextView shareChecked;
    private TextView speakRemaining;
    private TextView speakRemainingSlow;
    private TextView speakChecked;
    private TextView speakCheckedSlow;
    private TextToSpeech tts;
    private boolean ttsReady;
    private String pendingSpeech;
    private float pendingRate = 1.0f;
    private CountDownTimer timer;
    private int timerPage = -1;
    private long timerRemaining = 0;
    private boolean timerPaused = false;
    private String timerText = "";
    int page;
    boolean showAll;
    HashSet<Integer> checked = new HashSet<Integer>();
    private final HashSet<Integer> doneSteps = new HashSet<Integer>();
    private float downX, downY;

    RecipeView(Context c, Recipe r, boolean landscape, Listener l) {
        super(c);
        this.recipe = r;
        this.listener = l;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.WHITE);
        setClickable(true);

        LinearLayout top = Ui.row(c);
        top.setPadding(Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 10), Ui.dp(c, 6));
        TextView back = Ui.link(c, "\u2039  Retour");
        back.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                listener.onClose();
            }
        });
        top.addView(back);
        top.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
        if (r.link.length() > 0) {
            TextView video = Ui.link(c, "Voir la vidéo TikTok");
            video.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    listener.onVideo(recipe.link);
                }
            });
            top.addView(video);
        }
        TextView share = Ui.link(c, "Partager");
        share.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                shareRecipe();
            }
        });
        top.addView(share);
        mode = Ui.link(c, "Tout voir");
        mode.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                cancelTimer();
                stopSpeaking();
                showAll = !showAll;
                render();
            }
        });
        top.addView(mode);
        addView(top, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));

        photo = new PhotoView(c, false);
        photo.set(Images.full(c, r));
        title = Ui.text(c, r.title, TITLE_SP, Ui.INK);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setIncludeFontPadding(false);
        TextView creator = Ui.text(c, r.creator.length() > 0 ? "Recette de @" + r.creator : "", 15, Ui.GREY);
        creator.setGravity(Gravity.CENTER_HORIZONTAL);
        if (r.creator.length() == 0) creator.setVisibility(GONE);
        String metaString = metaText(r);
        TextView meta = Ui.text(c, metaString, 14, Ui.GREY);
        meta.setGravity(Gravity.CENTER_HORIZONTAL);
        if (metaString.length() == 0) meta.setVisibility(GONE);

        indicator = Ui.text(c, "", 17, Ui.GREY);
        indicator.setGravity(Gravity.CENTER_HORIZONTAL);
        timerLabel = Ui.link(c, "Minuteur");
        timerLabel.setGravity(Gravity.CENTER_HORIZONTAL);
        timerLabel.setTextColor(Ui.GREY);
        timerLabel.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                chooseTimer();
            }
        });
        timerAgain = Ui.link(c, "");
        timerAgain.setGravity(Gravity.CENTER_HORIZONTAL);
        timerAgain.setTextColor(Ui.GREY);
        timerAgain.setVisibility(GONE);
        timerAgain.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                int minutes = lastTimerMinutes();
                if (minutes > 0) startTimer(minutes);
            }
        });
        timerPause = Ui.link(c, "Pause");
        timerPause.setGravity(Gravity.CENTER_HORIZONTAL);
        timerPause.setTextColor(Ui.GREY);
        timerPause.setVisibility(GONE);
        timerPause.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                toggleTimerPause();
            }
        });
        timerMore = Ui.link(c, "+ 1 minute");
        timerMore.setGravity(Gravity.CENTER_HORIZONTAL);
        timerMore.setTextColor(Ui.GREY);
        timerMore.setVisibility(GONE);
        timerMore.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                addOneMinute();
            }
        });
        timerLess = Ui.link(c, "- 1 minute");
        timerLess.setGravity(Gravity.CENTER_HORIZONTAL);
        timerLess.setTextColor(Ui.GREY);
        timerLess.setVisibility(GONE);
        timerLess.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                removeOneMinute();
            }
        });
        timerMoreFive = Ui.link(c, "+ 5 minutes");
        timerMoreFive.setGravity(Gravity.CENTER_HORIZONTAL);
        timerMoreFive.setTextColor(Ui.GREY);
        timerMoreFive.setVisibility(GONE);
        timerMoreFive.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                addFiveMinutes();
            }
        });
        timerMoreTen = Ui.link(c, "+ 10 minutes");
        timerMoreTen.setGravity(Gravity.CENTER_HORIZONTAL);
        timerMoreTen.setTextColor(Ui.GREY);
        timerMoreTen.setVisibility(GONE);
        timerMoreTen.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                addTenMinutes();
            }
        });
        timerLessFive = Ui.link(c, "- 5 minutes");
        timerLessFive.setGravity(Gravity.CENTER_HORIZONTAL);
        timerLessFive.setTextColor(Ui.GREY);
        timerLessFive.setVisibility(GONE);
        timerLessFive.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                removeFiveMinutes();
            }
        });
        timerLessTen = Ui.link(c, "- 10 minutes");
        timerLessTen.setGravity(Gravity.CENTER_HORIZONTAL);
        timerLessTen.setTextColor(Ui.GREY);
        timerLessTen.setVisibility(GONE);
        timerLessTen.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                removeTenMinutes();
            }
        });
        timerStop = Ui.link(c, "Arrêter");
        timerStop.setGravity(Gravity.CENTER_HORIZONTAL);
        timerStop.setTextColor(Ui.GREY);
        timerStop.setVisibility(GONE);
        timerStop.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                cancelTimer();
            }
        });
        holder = new FrameLayout(c);

        navigation = Ui.row(c);
        previous = Ui.button(c, "Précédent", false);
        next = Ui.button(c, "Suivant", true);
        previous.setTextSize(21);
        next.setTextSize(21);
        previous.setMinHeight(Ui.dp(c, 68));
        next.setMinHeight(Ui.dp(c, 68));
        previous.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                go(-1);
            }
        });
        next.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                if (page >= recipe.steps.size()) listener.onClose();
                else go(1);
            }
        });
        navigation.addView(previous, Ui.weight(c, 0));
        stepPosition = Ui.text(c, "", 17, Ui.GREY);
        stepPosition.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams positionParams = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        positionParams.leftMargin = Ui.dp(c, 6);
        positionParams.rightMargin = Ui.dp(c, 6);
        navigation.addView(stepPosition, positionParams);
        navigation.addView(next, Ui.weight(c, 14));

        int side = Ui.dp(c, 20);
        LinearLayout steps = Ui.column(c);
        steps.addView(indicator, Ui.lp(c, Ui.MATCH, Ui.WRAP, 10));
        steps.addView(timerLabel, Ui.lp(c, Ui.MATCH, Ui.WRAP, 4));
        steps.addView(timerAgain, Ui.lp(c, Ui.MATCH, Ui.WRAP, 2));
        LinearLayout timerTools = Ui.row(c);
        timerTools.addView(timerPause, Ui.weight(c, 0));
        timerTools.addView(timerLess, Ui.weight(c, 0));
        timerTools.addView(timerMore, Ui.weight(c, 0));
        timerTools.addView(timerStop, Ui.weight(c, 0));
        steps.addView(timerTools, Ui.lp(c, Ui.MATCH, Ui.WRAP, 2));
        LinearLayout timerToolsFive = Ui.row(c);
        timerToolsFive.addView(timerLessFive, Ui.weight(c, 0));
        timerToolsFive.addView(timerMoreFive, Ui.weight(c, 0));
        timerToolsFive.addView(timerMoreTen, Ui.weight(c, 0));
        steps.addView(timerToolsFive, Ui.lp(c, Ui.MATCH, Ui.WRAP, 2));
        LinearLayout timerToolsTen = Ui.row(c);
        timerToolsTen.addView(timerLessTen, Ui.weight(c, 0));
        steps.addView(timerToolsTen, Ui.lp(c, Ui.MATCH, Ui.WRAP, 2));
        steps.addView(holder, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));
        steps.addView(navigation, Ui.lp(c, Ui.MATCH, Ui.WRAP, 8));

        LinearLayout head = Ui.column(c);
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        if (landscape) {
            head.addView(photo, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));
        } else {
            head.addView(photo, new LinearLayout.LayoutParams(Ui.MATCH, (int) (screenHeight * 0.30f)));
        }
        head.addView(title, Ui.lp(c, Ui.MATCH, Ui.WRAP, 14));
        head.addView(creator, Ui.lp(c, Ui.MATCH, Ui.WRAP, 4));
        head.addView(meta, Ui.lp(c, Ui.MATCH, Ui.WRAP, 4));
        photoToggle = Ui.link(c, "Masquer la photo");
        photoToggle.setTextSize(13);
        photoToggle.setTextColor(Ui.GREY);
        photoToggle.setGravity(Gravity.CENTER_HORIZONTAL);
        photoToggle.setPadding(Ui.dp(c, 8), Ui.dp(c, 2), Ui.dp(c, 8), Ui.dp(c, 2));
        photoToggle.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                photoHidden = !photoHidden;
                photo.setVisibility(photoHidden ? GONE : VISIBLE);
                photoToggle.setText(photoHidden ? "Afficher la photo" : "Masquer la photo");
            }
        });
        head.addView(photoToggle, Ui.lp(c, Ui.MATCH, Ui.WRAP, 2));

        LinearLayout body = new LinearLayout(c);
        body.setPadding(side, 0, side, side);
        if (landscape) {
            body.setOrientation(HORIZONTAL);
            body.addView(head, new LinearLayout.LayoutParams(0, Ui.MATCH, 4));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.MATCH, 6);
            p.leftMargin = side;
            body.addView(steps, p);
        } else {
            body.setOrientation(VERTICAL);
            body.addView(head, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
            body.addView(steps, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));
        }
        addView(body, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));
        loadChecked();
        loadDone();
        page = savedPage();
        render();
    }

    private SharedPreferences checkedPrefs() {
        return getContext().getSharedPreferences("coches", Context.MODE_PRIVATE);
    }

    private void loadChecked() {
        checked.clear();
        String raw = checkedPrefs().getString(recipe.id, "");
        if (raw.length() == 0) return;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                String value = a.optString(i, "");
                for (int j = 0; j < recipe.ingredients.size(); j++) {
                    if (recipe.ingredients.get(j).equals(value)) {
                        checked.add(j);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            checked.clear();
        }
    }

    private void saveChecked() {
        JSONArray a = new JSONArray();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (checked.contains(i)) a.put(recipe.ingredients.get(i));
        }
        SharedPreferences.Editor editor = checkedPrefs().edit().putString(recipe.id, a.toString());
        editor.apply();
    }

    private SharedPreferences donePrefs() {
        return getContext().getSharedPreferences("etapesfaites", Context.MODE_PRIVATE);
    }

    private void loadDone() {
        doneSteps.clear();
        String raw = donePrefs().getString(recipe.id, "");
        if (raw.length() == 0) return;
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) {
                String value = a.optString(i, "");
                for (int j = 0; j < recipe.steps.size(); j++) {
                    if (recipe.steps.get(j).equals(value)) {
                        doneSteps.add(j);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            doneSteps.clear();
        }
    }

    private void saveDone() {
        JSONArray a = new JSONArray();
        for (int i = 0; i < recipe.steps.size(); i++) {
            if (doneSteps.contains(i)) a.put(recipe.steps.get(i));
        }
        donePrefs().edit().putString(recipe.id, a.toString()).apply();
    }

    private String doneShortSuffix() {
        if (doneSteps.isEmpty()) return "";
        int count = doneSteps.size();
        return "  ·  " + count + (count > 1 ? " faites" : " faite");
    }

    private String detailsLine() {
        StringBuilder sb = new StringBuilder();
        if (recipe.servings > 0) {
            sb.append("Pour ").append(recipe.servings).append(recipe.servings > 1 ? " personnes" : " personne");
        }
        if (recipe.prepMinutes > 0) appendMeta(sb, "Préparation : " + recipe.prepMinutes + " min");
        if (recipe.cookMinutes > 0) appendMeta(sb, "Cuisson : " + recipe.cookMinutes + " min");
        if (recipe.category != null && recipe.category.length() > 0) appendMeta(sb, "Catégorie : " + recipe.category);
        return sb.toString();
    }

    private void shareRecipe() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title).append("\n\n");
        if (recipe.creator != null && recipe.creator.length() > 0) {
            text.append("Recette de @").append(recipe.creator).append("\n\n");
        }
        String details = detailsLine();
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
        if (recipe.link.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Vidéo : ").append(recipe.link);
        }
        if (recipe.note.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Note : ").append(recipe.note);
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        send.putExtra(Intent.EXTRA_TEXT, text.toString());
        try {
            getContext().startActivity(Intent.createChooser(send, "Partager la recette"));
        } catch (ActivityNotFoundException e) {
            Ui.message(getContext(), "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private float sp(float base) {
        int level = getContext().getSharedPreferences("accueil", Context.MODE_PRIVATE).getInt("texte", 1);
        float scale = 1f;
        if (level == 0) scale = 0.85f;
        else if (level == 2) scale = 1.25f;
        else if (level == 3) scale = 1.5f;
        return base * scale;
    }

    private static String metaText(Recipe r) {
        StringBuilder sb = new StringBuilder();
        if (r.servings > 0) {
            sb.append("Pour ").append(r.servings).append(r.servings > 1 ? " personnes" : " personne");
        }
        if (r.prepMinutes > 0) appendMeta(sb, "Préparation : " + r.prepMinutes + " min");
        if (r.cookMinutes > 0) appendMeta(sb, "Cuisson : " + r.cookMinutes + " min");
        if (r.prepMinutes > 0 && r.cookMinutes > 0) {
            appendMeta(sb, "Temps total : " + (r.prepMinutes + r.cookMinutes) + " min");
        }
        if (r.category != null && r.category.length() > 0) appendMeta(sb, r.category);
        if (r.created > 0) {
            appendMeta(sb, "Ajoutée le " + day(r.created));
        }
        if (r.updated > 0) {
            String createdDay = day(r.created);
            String updatedDay = day(r.updated);
            if (!updatedDay.equals(createdDay)) appendMeta(sb, "Modifiée le " + updatedDay);
        }
        return sb.toString();
    }

    private static String day(long time) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date(time));
    }

    private static void appendMeta(StringBuilder sb, String part) {
        if (sb.length() > 0) sb.append("  ·  ");
        sb.append(part);
    }

    private void addExtras(LinearLayout content) {
        addCopyIngredients(content);
        addNote(content);
        addRecipeExtras(content);
    }

    private void addRecipeExtras(LinearLayout content) {
        TextView copyTitle = Ui.link(getContext(), "Copier le titre");
        copyTitle.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                Ui.copy(getContext(), recipe.title);
                Toast.makeText(getContext(), "Titre copié", Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(copyTitle, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView speakTitle = Ui.link(getContext(), "Lire le titre à voix haute");
        speakTitle.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                toggleSpeak(recipe.title, "Lire le titre à voix haute");
            }
        });
        content.addView(speakTitle, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView slowTitle = Ui.link(getContext(), "Lire le titre lentement");
        slowTitle.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                speakSlow(recipe.title);
            }
        });
        content.addView(slowTitle, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView copy = Ui.link(getContext(), "Copier la recette");
        copy.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                copyRecipe();
            }
        });
        content.addView(copy, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView copySummaryLink = Ui.link(getContext(), "Copier le résumé");
        copySummaryLink.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                copySummary();
            }
        });
        content.addView(copySummaryLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView shareSummaryLink = Ui.link(getContext(), "Partager le résumé");
        shareSummaryLink.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                shareSummary();
            }
        });
        content.addView(shareSummaryLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        if (recipe.creator != null && recipe.creator.length() > 0) {
            TextView copyCreator = Ui.link(getContext(), "Copier le créateur");
            copyCreator.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    Ui.copy(getContext(), "@" + recipe.creator);
                    Toast.makeText(getContext(), "Créateur copié", Toast.LENGTH_SHORT).show();
                }
            });
            content.addView(copyCreator, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
        if (recipe.link.length() > 0) {
            TextView copyLink = Ui.link(getContext(), "Copier le lien de la vidéo");
            copyLink.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    Ui.copy(getContext(), recipe.link);
                    Toast.makeText(getContext(), "Lien copié", Toast.LENGTH_SHORT).show();
                }
            });
            content.addView(copyLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
        if (photoFile() != null) {
            TextView sharePhotoLink = Ui.link(getContext(), "Partager la photo");
            sharePhotoLink.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    sharePhoto();
                }
            });
            content.addView(sharePhotoLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
            TextView savePhotoLink = Ui.link(getContext(), "Enregistrer dans la galerie");
            savePhotoLink.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    savePhotoToGallery();
                }
            });
            content.addView(savePhotoLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
        TextView speakSummaryLink = Ui.link(getContext(), "Lire le résumé à voix haute");
        speakSummaryLink.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                toggleSpeak(summarySpeechText(), "Lire le résumé à voix haute");
            }
        });
        content.addView(speakSummaryLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView slowSummaryLink = Ui.link(getContext(), "Lire le résumé lentement");
        slowSummaryLink.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                speakSlow(summarySpeechText());
            }
        });
        content.addView(slowSummaryLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView stopSpeakLink = Ui.link(getContext(), "Arrêter la lecture à voix haute");
        stopSpeakLink.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                if (tts != null && ttsReady && tts.isSpeaking()) {
                    tts.stop();
                    Toast.makeText(getContext(), "Lecture arrêtée", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Aucune lecture en cours", Toast.LENGTH_SHORT).show();
                }
            }
        });
        content.addView(stopSpeakLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    }

    private File photoFile() {
        if (recipe.photo == null || recipe.photo.length() == 0) return null;
        File f = Images.file(getContext(), recipe.photo);
        return f.isFile() ? f : null;
    }

    private void sharePhoto() {
        File f = photoFile();
        if (f == null) {
            Toast.makeText(getContext(), "Photo introuvable", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri stream = Build.VERSION.SDK_INT >= 24 ? ShareProvider.sharedUri(getContext(), f) : Uri.fromFile(f);
        if (stream == null) {
            Ui.message(getContext(), "Partage impossible", "Impossible de préparer cette photo.");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/jpeg");
        send.putExtra(Intent.EXTRA_STREAM, stream);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        try {
            getContext().startActivity(Intent.createChooser(send, "Partager la photo"));
        } catch (ActivityNotFoundException e) {
            Ui.message(getContext(), "Partage impossible", "Aucune application ne peut partager cette photo.");
        }
    }

    private void savePhotoToGallery() {
        File src = photoFile();
        if (src == null) {
            Toast.makeText(getContext(), "Photo introuvable", Toast.LENGTH_SHORT).show();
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
            MediaScannerConnection.scanFile(getContext(), new String[]{out.getAbsolutePath()},
                    new String[]{"image/jpeg"}, null);
            Toast.makeText(getContext(), "Photo enregistrée dans la galerie", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Ui.message(getContext(), "Enregistrement impossible",
                    "La photo n'a pas pu être enregistrée : " + e.getMessage());
        }
    }

    private void addCopyIngredients(LinearLayout content) {
        copyRemaining = null;
        shareRemaining = null;
        copyChecked = null;
        shareChecked = null;
        speakRemaining = null;
        speakRemainingSlow = null;
        speakChecked = null;
        speakCheckedSlow = null;
        if (recipe.ingredients.isEmpty()) return;
        TextView copy = Ui.link(getContext(), "Copier la liste des ingrédients");
        copy.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                copyIngredients();
            }
        });
        content.addView(copy, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView share = Ui.link(getContext(), "Partager les ingrédients");
        share.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                shareIngredients();
            }
        });
        content.addView(share, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        copyRemaining = Ui.link(getContext(), "Copier les ingrédients restants");
        copyRemaining.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = remainingIngredientsText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
                } else {
                    Ui.copy(getContext(), text);
                    Toast.makeText(getContext(), "Ingrédients restants copiés", Toast.LENGTH_SHORT).show();
                }
            }
        });
        content.addView(copyRemaining, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        copyRemaining.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        shareRemaining = Ui.link(getContext(), "Partager les ingrédients restants");
        shareRemaining.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = remainingIngredientsText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
                } else {
                    shareText(recipe.title + "\n\n" + text, "Partager les ingrédients restants");
                }
            }
        });
        content.addView(shareRemaining, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        shareRemaining.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        copyChecked = Ui.link(getContext(), "Copier les ingrédients cochés");
        copyChecked.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = checkedIngredientsText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
                } else {
                    Ui.copy(getContext(), text);
                    Toast.makeText(getContext(), "Ingrédients cochés copiés", Toast.LENGTH_SHORT).show();
                }
            }
        });
        content.addView(copyChecked, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        copyChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        shareChecked = Ui.link(getContext(), "Partager les ingrédients cochés");
        shareChecked.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = checkedIngredientsText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
                } else {
                    shareText(recipe.title + "\n\n" + text, "Partager les ingrédients cochés");
                }
            }
        });
        content.addView(shareChecked, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        shareChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        TextView speakIngredients = Ui.link(getContext(), "Lire les ingrédients à voix haute");
        speakIngredients.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                toggleSpeak(ingredientsSpeechText(), "Lire les ingrédients à voix haute");
            }
        });
        content.addView(speakIngredients, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView slowIngredients = Ui.link(getContext(), "Lire les ingrédients lentement");
        slowIngredients.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                speakSlow(ingredientsSpeechText());
            }
        });
        content.addView(slowIngredients, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        speakRemaining = Ui.link(getContext(), "Lire les ingrédients restants à voix haute");
        speakRemaining.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = remainingIngredientsSpeechText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
                } else {
                    toggleSpeak(text, "Lire les ingrédients restants à voix haute");
                }
            }
        });
        content.addView(speakRemaining, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        speakRemaining.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        speakRemainingSlow = Ui.link(getContext(), "Lire les ingrédients restants lentement");
        speakRemainingSlow.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = remainingIngredientsSpeechText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
                } else {
                    speakSlow(text);
                }
            }
        });
        content.addView(speakRemainingSlow, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        speakRemainingSlow.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        speakChecked = Ui.link(getContext(), "Lire les ingrédients cochés à voix haute");
        speakChecked.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = checkedIngredientsSpeechText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
                } else {
                    toggleSpeak(text, "Lire les ingrédients cochés à voix haute");
                }
            }
        });
        content.addView(speakChecked, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        speakChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        speakCheckedSlow = Ui.link(getContext(), "Lire les ingrédients cochés lentement");
        speakCheckedSlow.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                String text = checkedIngredientsSpeechText();
                if (text.length() == 0) {
                    Toast.makeText(getContext(), "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
                } else {
                    speakSlow(text);
                }
            }
        });
        content.addView(speakCheckedSlow, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        speakCheckedSlow.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
    }

    private String checkedIngredientsSpeechText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!checked.contains(i)) continue;
            String s = recipe.ingredients.get(i);
            if (s == null || s.trim().length() == 0 || s.endsWith(":")) continue;
            if (sb.length() > 0) sb.append(". ");
            sb.append(s.trim());
        }
        if (sb.length() > 0) sb.append(".");
        return sb.toString();
    }

    private String summarySpeechText() {
        StringBuilder sb = new StringBuilder();
        sb.append(recipe.title);
        int ingredients = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) ingredients++;
        }
        sb.append(". ").append(ingredients).append(ingredients > 1 ? " ingrédients" : " ingrédient");
        sb.append(", ").append(recipe.steps.size()).append(recipe.steps.size() > 1 ? " étapes" : " étape");
        int total = recipe.prepMinutes + recipe.cookMinutes;
        if (total > 0) sb.append(", ").append(total).append(" minutes au total");
        if (recipe.category != null && recipe.category.length() > 0) {
            sb.append(", catégorie ").append(recipe.category);
        }
        if (recipe.creator != null && recipe.creator.length() > 0) {
            sb.append(", recette de ").append(recipe.creator);
        }
        sb.append(".");
        return sb.toString();
    }

    private String remainingIngredientsSpeechText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s == null || s.trim().length() == 0 || s.endsWith(":")) continue;
            if (checked.contains(i)) continue;
            if (sb.length() > 0) sb.append(". ");
            sb.append(s.trim());
        }
        if (sb.length() > 0) sb.append(".");
        return sb.toString();
    }

    private String ingredientsSpeechText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s == null || s.trim().length() == 0) continue;
            if (sb.length() > 0) sb.append(". ");
            sb.append(s.trim());
        }
        if (sb.length() > 0) sb.append(".");
        return sb.toString();
    }

    private String checkedIngredientsText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!checked.contains(i)) continue;
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) continue;
            text.append("- ").append(s).append("\n");
        }
        return text.toString().trim();
    }

    private String remainingIngredientsText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) continue;
            if (checked.contains(i)) continue;
            text.append("- ").append(s).append("\n");
        }
        return text.toString().trim();
    }

    private String ingredientsText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) text.append(s).append("\n");
            else text.append("- ").append(s).append("\n");
        }
        return text.toString().trim();
    }

    private void copyIngredients() {
        Ui.copy(getContext(), ingredientsText());
        Toast.makeText(getContext(), "Ingrédients copiés", Toast.LENGTH_SHORT).show();
    }

    private void shareIngredients() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        send.putExtra(Intent.EXTRA_TEXT, recipe.title + "\n\n" + ingredientsText());
        try {
            getContext().startActivity(Intent.createChooser(send, "Partager les ingrédients"));
        } catch (ActivityNotFoundException e) {
            Ui.message(getContext(), "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void copyRecipe() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title).append("\n\n");
        if (recipe.creator != null && recipe.creator.length() > 0) {
            text.append("Recette de @").append(recipe.creator).append("\n\n");
        }
        String details = detailsLine();
        if (details.length() > 0) text.append(details).append("\n\n");
        if (!recipe.ingredients.isEmpty()) {
            text.append("Ingrédients :\n");
            for (int i = 0; i < recipe.ingredients.size(); i++) {
                String s = recipe.ingredients.get(i);
                if (s.endsWith(":")) text.append(s).append("\n");
                else text.append("- ").append(s).append("\n");
            }
            text.append("\n");
        }
        if (!recipe.steps.isEmpty()) {
            text.append("Étapes :\n");
            for (int i = 0; i < recipe.steps.size(); i++) {
                text.append(i + 1).append(". ").append(recipe.steps.get(i)).append("\n");
            }
        }
        if (recipe.note.length() > 0) {
            if (text.length() > 0) text.append("\n");
            text.append("Note : ").append(recipe.note);
        }
        Ui.copy(getContext(), text.toString().trim());
        Toast.makeText(getContext(), "Recette copiée", Toast.LENGTH_SHORT).show();
    }

    private String summaryCounts() {
        int ingredients = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) ingredients++;
        }
        return ingredients + (ingredients > 1 ? " ingrédients" : " ingrédient")
                + "  ·  " + recipe.steps.size() + (recipe.steps.size() > 1 ? " étapes" : " étape");
    }

    private void copySummary() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title);
        if (recipe.creator != null && recipe.creator.length() > 0) {
            text.append("\nRecette de @").append(recipe.creator);
        }
        String details = detailsLine();
        if (details.length() > 0) text.append("\n").append(details);
        text.append("\n").append(summaryCounts());
        Ui.copy(getContext(), text.toString());
        Toast.makeText(getContext(), "Résumé copié", Toast.LENGTH_SHORT).show();
    }

    private void shareSummary() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title).append("\n").append(summaryCounts());
        int total = recipe.prepMinutes + recipe.cookMinutes;
        if (total > 0) text.append("  ·  ").append(total).append(" min");
        if (recipe.category != null && recipe.category.length() > 0) text.append("  ·  ").append(recipe.category);
        if (recipe.creator != null && recipe.creator.length() > 0) text.append("  ·  @").append(recipe.creator);
        shareText(text.toString(), "Partager le résumé");
    }

    private void addNote(LinearLayout content) {
        if (recipe.note.length() == 0) return;
        content.addView(heading("Note"));
        TextView t = Ui.text(getContext(), recipe.note, sp(20), Ui.INK);
        t.setPadding(0, Ui.dp(getContext(), 4), 0, Ui.dp(getContext(), 8));
        content.addView(t);
        TextView copy = Ui.link(getContext(), "Copier la note");
        copy.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                Ui.copy(getContext(), recipe.note);
                Toast.makeText(getContext(), "Note copiée", Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(copy, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView shareNote = Ui.link(getContext(), "Partager la note");
        shareNote.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                shareText(recipe.title + "\n\n" + recipe.note, "Partager la note");
            }
        });
        content.addView(shareNote, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView speakNote = Ui.link(getContext(), "Lire la note à voix haute");
        speakNote.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                toggleSpeak(recipe.note, "Lire la note à voix haute");
            }
        });
        content.addView(speakNote, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView slowNote = Ui.link(getContext(), "Lire la note lentement");
        slowNote.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                speakSlow(recipe.note);
            }
        });
        content.addView(slowNote, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    }

    private String stepsText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recipe.steps.size(); i++) {
            text.append(i + 1).append(". ").append(recipe.steps.get(i)).append("\n");
        }
        return text.toString().trim();
    }

    private void copySteps() {
        Ui.copy(getContext(), stepsText());
        Toast.makeText(getContext(), "Étapes copiées", Toast.LENGTH_SHORT).show();
    }

    private String withVideo(String text) {
        if (recipe.link == null || recipe.link.length() == 0) return text;
        return text + "\nVidéo : " + recipe.link;
    }

    private void shareText(String text, String chooser) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, recipe.title);
        send.putExtra(Intent.EXTRA_TEXT, text);
        try {
            getContext().startActivity(Intent.createChooser(send, chooser));
        } catch (ActivityNotFoundException e) {
            Ui.message(getContext(), "Partage impossible", "Aucune application ne peut partager ce texte.");
        }
    }

    private void toggleSpeak(final String text, String label) {
        if (tts == null) {
            pendingSpeech = text;
            pendingRate = 1.0f;
            ensureTts();
            return;
        }
        if (!ttsReady) {
            pendingSpeech = text;
            pendingRate = 1.0f;
            return;
        }
        if (tts.isSpeaking()) tts.stop();
        else {
            tts.setSpeechRate(1.0f);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    private void speakSlow(final String text) {
        if (tts == null) {
            pendingSpeech = text;
            pendingRate = 0.7f;
            ensureTts();
            return;
        }
        if (!ttsReady) {
            pendingSpeech = text;
            pendingRate = 0.7f;
            return;
        }
        if (tts.isSpeaking()) tts.stop();
        tts.setSpeechRate(0.7f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
    }

    private int lastTimerMinutes() {
        return getContext().getSharedPreferences("minuteur", Context.MODE_PRIVATE).getInt("derniere", 0);
    }

    private void speakSequence(final String text) {
        if (tts == null) {
            pendingSpeech = text;
            pendingRate = 1.0f;
            ensureTts();
            return;
        }
        if (!ttsReady) {
            pendingSpeech = text;
            pendingRate = 1.0f;
            return;
        }
        if (tts.isSpeaking()) tts.stop();
        tts.setSpeechRate(1.0f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
    }

    private void ensureTts() {
        tts = new TextToSpeech(getContext(), new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (tts == null) return;
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true;
                    tts.setLanguage(Locale.FRENCH);
                    String pending = pendingSpeech;
                    pendingSpeech = null;
                    if (pending != null) {
                        tts.setSpeechRate(pendingRate);
                        tts.speak(pending, TextToSpeech.QUEUE_FLUSH, null);
                    }
                } else {
                    Ui.message(getContext(), "Lecture impossible",
                            "La synthèse vocale n'est pas disponible sur cette tablette.");
                }
            }
        });
    }

    private void stopSpeaking() {
        if (tts != null && ttsReady && tts.isSpeaking()) tts.stop();
    }

    private void chooseTimer() {
        if (showAll || page <= 0) return;
        final int[] minutes = {1, 3, 5, 10, 15, 30};
        CharSequence[] choices = new CharSequence[minutes.length + 1];
        for (int i = 0; i < minutes.length; i++) {
            choices[i] = minutes[i] + (minutes[i] > 1 ? " minutes" : " minute");
        }
        choices[minutes.length] = "Autre durée…";
        new AlertDialog.Builder(getContext())
                .setTitle("Minuteur de l'étape")
                .setItems(choices, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (which < minutes.length) startTimer(minutes[which]);
                        else askTimer();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void askTimer() {
        final EditText field = Ui.field(getContext(), "Minutes", false);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        final AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setTitle("Autre durée")
                .setMessage("Minutes, entre 1 et 180 :")
                .setView(field)
                .setPositiveButton("OK", null)
                .setNegativeButton("Annuler", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String value = field.getText().toString().trim();
                try {
                    int minutes = Integer.parseInt(value);
                    if (minutes < 1 || minutes > 180) {
                        field.setError("Entre 1 et 180");
                        return;
                    }
                    startTimer(minutes);
                    dialog.dismiss();
                } catch (NumberFormatException e) {
                    field.setError("Nombre invalide");
                }
            }
        });
    }

    private void startTimer(int minutes) {
        getContext().getSharedPreferences("minuteur", Context.MODE_PRIVATE).edit().putInt("derniere", minutes).apply();
        cancelTimer();
        timerPage = page;
        timerRemaining = minutes * 60L * 1000L;
        timerPaused = false;
        timerText = timerLabelText(timerRemaining);
        timerLabel.setText(timerText);
        if (timerPause != null) {
            timerPause.setVisibility(VISIBLE);
            timerPause.setText("Pause");
        }
        if (timerMore != null) timerMore.setVisibility(VISIBLE);
        if (timerLess != null) timerLess.setVisibility(VISIBLE);
        if (timerMoreFive != null) timerMoreFive.setVisibility(VISIBLE);
        if (timerMoreTen != null) timerMoreTen.setVisibility(VISIBLE);
        if (timerLessFive != null) timerLessFive.setVisibility(VISIBLE);
        if (timerLessTen != null) timerLessTen.setVisibility(VISIBLE);
        if (timerStop != null) timerStop.setVisibility(VISIBLE);
        startCountdown();
    }

    private String timerLabelText(long left) {
        String value = "Minuteur : " + clock(left);
        if (timerPaused) return value + "  (en pause)";
        return value + "  ·  fin " + endClock(left);
    }

    private static String endClock(long left) {
        return new SimpleDateFormat("HH:mm", Locale.FRANCE).format(
                new Date(System.currentTimeMillis() + left));
    }

    private void startCountdown() {
        if (timerRemaining <= 0) return;
        final int forPage = timerPage;
        timer = new CountDownTimer(timerRemaining, 1000) {
            @Override
            public void onTick(long left) {
                timerRemaining = left;
                timerText = timerLabelText(left);
                if (timerPage == forPage) timerLabel.setText(timerText);
            }

            @Override
            public void onFinish() {
                timer = null;
                timerPage = -1;
                timerRemaining = 0;
                timerPaused = false;
                timerText = "";
                if (timerPause != null) timerPause.setVisibility(GONE);
                if (timerMore != null) timerMore.setVisibility(GONE);
                if (timerLess != null) timerLess.setVisibility(GONE);
                if (timerMoreFive != null) timerMoreFive.setVisibility(GONE);
                if (timerMoreTen != null) timerMoreTen.setVisibility(GONE);
                if (timerLessFive != null) timerLessFive.setVisibility(GONE);
                if (timerLessTen != null) timerLessTen.setVisibility(GONE);
                if (timerStop != null) timerStop.setVisibility(GONE);
                if (getWindowToken() == null || getWindowVisibility() != View.VISIBLE) return;
                if (!showAll && page == forPage) timerLabel.setText("C'est prêt !");
                if (getContext().getSharedPreferences("accueil", Context.MODE_PRIVATE)
                        .getBoolean("sonnerie", false)) {
                    playTimerRing();
                }
                announceTimerEnd();
                AlertDialog.Builder finished = new AlertDialog.Builder(getContext())
                        .setTitle("Minuteur terminé")
                        .setMessage("Le temps de l'étape est écoulé.");
                if (!showAll && page == forPage && page < recipe.steps.size()) {
                    finished.setPositiveButton("Étape suivante", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            if (page == forPage) go(1);
                        }
                    });
                    finished.setNegativeButton("Rester", null);
                } else {
                    finished.setPositiveButton("OK", null);
                }
                finished.show();
            }
        }.start();
    }

    private void toggleTimerPause() {
        if (timerPage != page || timerRemaining <= 0) return;
        if (timerPaused) {
            timerPaused = false;
            if (timerPause != null) timerPause.setText("Pause");
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerPaused = true;
            if (timerPause != null) timerPause.setText("Reprendre");
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void addOneMinute() {
        if (timerPage != page || timerRemaining <= 0) return;
        timerRemaining += 60L * 1000L;
        if (!timerPaused) {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void removeOneMinute() {
        if (timerPage != page || timerRemaining <= 0) return;
        timerRemaining -= 60L * 1000L;
        if (timerRemaining <= 0) {
            cancelTimer();
            return;
        }
        if (!timerPaused) {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void addFiveMinutes() {
        if (timerPage != page || timerRemaining <= 0) return;
        timerRemaining += 5 * 60L * 1000L;
        if (!timerPaused) {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void removeFiveMinutes() {
        if (timerPage != page || timerRemaining <= 0) return;
        timerRemaining -= 5 * 60L * 1000L;
        if (timerRemaining <= 0) {
            cancelTimer();
            return;
        }
        if (!timerPaused) {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void addTenMinutes() {
        if (timerPage != page || timerRemaining <= 0) return;
        timerRemaining += 10 * 60L * 1000L;
        if (!timerPaused) {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void removeTenMinutes() {
        if (timerPage != page || timerRemaining <= 0) return;
        timerRemaining -= 10 * 60L * 1000L;
        if (timerRemaining <= 0) {
            cancelTimer();
            return;
        }
        if (!timerPaused) {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
            startCountdown();
        } else {
            timerText = timerLabelText(timerRemaining);
            timerLabel.setText(timerText);
        }
    }

    private void playTimerRing() {
        try {
            Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone ring = RingtoneManager.getRingtone(getContext(), sound);
            if (ring != null) ring.play();
        } catch (Exception e) {
            // pas de sonnerie disponible
        }
    }

    private void announceTimerEnd() {
        String text = "Minuteur terminé";
        if (tts == null) {
            pendingSpeech = text;
            pendingRate = 1.0f;
            ensureTts();
            return;
        }
        if (!ttsReady) {
            pendingSpeech = text;
            pendingRate = 1.0f;
            return;
        }
        if (tts.isSpeaking()) tts.stop();
        tts.setSpeechRate(1.0f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
    }

    private static int parsePositive(String value) {
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private static int stepMinutes(String step) {
        if (step == null) return 0;
        String s = step.toLowerCase(Locale.FRENCH);
        int total = 0;
        boolean found = false;
        Matcher h = Pattern.compile("(\\d+)\\s*(?:h(?![a-z])|heures?\\b)(?:\\s*(\\d+)\\s*(?:min|minutes)?)?")
                .matcher(s);
        StringBuffer rest = new StringBuffer();
        while (h.find()) {
            int hours = parsePositive(h.group(1));
            int mins = h.group(2) == null ? 0 : parsePositive(h.group(2));
            if (hours > 0 || mins > 0) {
                total += hours * 60 + mins;
                found = true;
            }
            h.appendReplacement(rest, " ");
        }
        h.appendTail(rest);
        Matcher m = Pattern.compile("(\\d+)\\s*(?:minutes?|min\\b)").matcher(rest.toString());
        while (m.find()) {
            int mins = parsePositive(m.group(1));
            if (mins > 0) {
                total += mins;
                found = true;
            }
        }
        if (!found || total < 1) return 0;
        return Math.min(total, 180);
    }

    private void cancelTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        timerPage = -1;
        timerRemaining = 0;
        timerPaused = false;
        timerText = "";
        if (timerLabel != null) timerLabel.setText("Minuteur");
        if (timerPause != null) timerPause.setVisibility(GONE);
        if (timerMore != null) timerMore.setVisibility(GONE);
        if (timerLess != null) timerLess.setVisibility(GONE);
        if (timerMoreFive != null) timerMoreFive.setVisibility(GONE);
        if (timerMoreTen != null) timerMoreTen.setVisibility(GONE);
        if (timerLessFive != null) timerLessFive.setVisibility(GONE);
        if (timerLessTen != null) timerLessTen.setVisibility(GONE);
        if (timerStop != null) timerStop.setVisibility(GONE);
    }

    private static String clock(long ms) {
        long total = (ms + 999) / 1000;
        long m = total / 60;
        long s = total % 60;
        return (m < 10 ? "0" : "") + m + ":" + (s < 10 ? "0" : "") + s;
    }

    private void chooseStep() {
        final int total = recipe.steps.size();
        if (total < 2) return;
        CharSequence[] items = new CharSequence[total];
        for (int i = 0; i < total; i++) {
            String s = recipe.steps.get(i);
            if (s.length() > 60) s = s.substring(0, 60) + "…";
            items[i] = (i + 1) + ".  " + s;
        }
        new AlertDialog.Builder(getContext())
                .setTitle("Choisir une étape")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        cancelTimer();
                        stopSpeaking();
                        page = which + 1;
                        savePage(page);
                        render();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void chooseDoneFromStep(final boolean share) {
        final List<Integer> done = new ArrayList<Integer>();
        for (int i = 0; i < recipe.steps.size(); i++) {
            if (doneSteps.contains(i)) done.add(i);
        }
        if (done.isEmpty()) return;
        CharSequence[] items = new CharSequence[done.size()];
        for (int k = 0; k < done.size(); k++) {
            int i = done.get(k);
            String s = recipe.steps.get(i);
            if (s.length() > 60) s = s.substring(0, 60) + "…";
            items[k] = (i + 1) + ".  " + s;
        }
        new AlertDialog.Builder(getContext())
                .setTitle(share ? "Partager depuis une étape" : "Copier depuis une étape")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        int from = done.get(which);
                        StringBuilder sb = new StringBuilder();
                        for (int i = from; i < recipe.steps.size(); i++) {
                            if (!doneSteps.contains(i)) continue;
                            if (sb.length() > 0) sb.append("\n");
                            sb.append(i + 1).append(". ").append(recipe.steps.get(i));
                        }
                        if (share) {
                            shareText(recipe.title + "\n\n" + sb.toString(), "Partager les étapes faites");
                        } else {
                            Ui.copy(getContext(), sb.toString());
                            Toast.makeText(getContext(), "Étapes faites copiées", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    void restore(int page, boolean showAll, HashSet<Integer> checked) {
        this.page = page;
        this.showAll = showAll;
        this.checked = checked;
        render();
    }

    private SharedPreferences readingPrefs() {
        return getContext().getSharedPreferences("lecture", Context.MODE_PRIVATE);
    }

    private int savedPage() {
        int saved = readingPrefs().getInt(recipe.id, 0);
        if (saved < 0 || saved > recipe.steps.size()) return 0;
        return saved;
    }

    private void savePage(int value) {
        if (value <= 0) return;
        readingPrefs().edit().putInt(recipe.id, value).apply();
    }

    private static String remainingSuffix(int page, int total) {
        int rest = total - page;
        if (rest <= 0) return " · dernière";
        return " · " + rest + (rest > 1 ? " restantes" : " restante");
    }

    private void go(int delta) {
        int wanted = Math.max(0, Math.min(recipe.steps.size(), page + delta));
        if (wanted == page) return;
        cancelTimer();
        stopSpeaking();
        page = wanted;
        savePage(page);
        render();
        View v = holder.getChildAt(0);
        if (v != null) {
            v.setTranslationX(delta * Ui.dp(getContext(), 40));
            v.setAlpha(0f);
            v.animate().translationX(0).alpha(1f).setDuration(160).start();
        }
    }

    private void render() {
        Context c = getContext();
        holder.removeAllViews();
        final ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        LinearLayout content = Ui.column(c);
        content.setPadding(Ui.dp(c, 6), Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 10));

        boolean stepPage = !showAll && page > 0;
        if (stepPage) {
            timerLabel.setVisibility(VISIBLE);
            boolean active = timerPage == page && timerRemaining > 0;
            timerLabel.setText(active && timerText.length() > 0 ? timerText : "Minuteur");
            if (timerPause != null) {
                timerPause.setVisibility(active ? VISIBLE : GONE);
                timerPause.setText(timerPaused ? "Reprendre" : "Pause");
            }
            if (timerMore != null) {
                timerMore.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerLess != null) {
                timerLess.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerMoreFive != null) {
                timerMoreFive.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerMoreTen != null) {
                timerMoreTen.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerLessFive != null) {
                timerLessFive.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerLessTen != null) {
                timerLessTen.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerStop != null) {
                timerStop.setVisibility(active ? VISIBLE : GONE);
            }
            if (timerAgain != null) {
                int last = lastTimerMinutes();
                boolean showAgain = !active && last > 0;
                timerAgain.setVisibility(showAgain ? VISIBLE : GONE);
                if (showAgain) timerAgain.setText("Relancer " + last + " min");
            }
        } else {
            timerLabel.setVisibility(GONE);
            if (timerAgain != null) timerAgain.setVisibility(GONE);
            if (timerPause != null) timerPause.setVisibility(GONE);
            if (timerMore != null) timerMore.setVisibility(GONE);
            if (timerLess != null) timerLess.setVisibility(GONE);
            if (timerMoreFive != null) timerMoreFive.setVisibility(GONE);
            if (timerMoreTen != null) timerMoreTen.setVisibility(GONE);
            if (timerLessFive != null) timerLessFive.setVisibility(GONE);
            if (timerLessTen != null) timerLessTen.setVisibility(GONE);
            if (timerStop != null) timerStop.setVisibility(GONE);
        }

        if (showAll) {
            mode.setText("Étape par étape");
            indicator.setText("Toute la recette" + doneShortSuffix());
            navigation.setVisibility(GONE);
            content.addView(heading("Ingrédients"));
            addIngredients(content);
            addExtras(content);
            content.addView(heading("Étapes"));
            for (int i = 0; i < recipe.steps.size(); i++) {
                final int stepIndex = i + 1;
                TextView t = Ui.text(c, (i + 1) + ".  " + recipe.steps.get(i), sp(21),
                        doneSteps.contains(i) ? Ui.GREY : Ui.INK);
                t.setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 8));
                t.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        cancelTimer();
                        stopSpeaking();
                        showAll = false;
                        page = stepIndex;
                        savePage(page);
                        render();
                    }
                });
                content.addView(t);
            }
            if (!recipe.steps.isEmpty()) {
                TextView copySteps = Ui.link(c, "Copier les étapes");
                copySteps.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        copySteps();
                    }
                });
                content.addView(copySteps);
                StringBuilder all = new StringBuilder();
                for (int i = 0; i < recipe.steps.size(); i++) {
                    if (all.length() > 0) all.append(". ");
                    all.append("Étape ").append(i + 1).append(". ").append(recipe.steps.get(i));
                }
                final String allSteps = all.toString();
                TextView readAll = Ui.link(c, "Lire toutes les étapes");
                readAll.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        toggleSpeak(allSteps, "Lire toutes les étapes");
                    }
                });
                content.addView(readAll);
                TextView readAllSlow = Ui.link(c, "Lire toutes les étapes lentement");
                readAllSlow.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        speakSlow(allSteps);
                    }
                });
                content.addView(readAllSlow);
                final String allShare = recipe.title + "\n\n" + stepsText();
                TextView shareAll = Ui.link(c, "Partager les étapes");
                shareAll.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        shareText(allShare, "Partager les étapes");
                    }
                });
                content.addView(shareAll);
                if (!doneSteps.isEmpty()) {
                    TextView copyDoneSteps = Ui.link(c, "Copier les étapes faites");
                    copyDoneSteps.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            StringBuilder doneText = new StringBuilder();
                            for (int i = 0; i < recipe.steps.size(); i++) {
                                if (!doneSteps.contains(i)) continue;
                                if (doneText.length() > 0) doneText.append("\n");
                                doneText.append(i + 1).append(". ").append(recipe.steps.get(i));
                            }
                            Ui.copy(c, doneText.toString());
                            Toast.makeText(c, "Étapes faites copiées", Toast.LENGTH_SHORT).show();
                        }
                    });
                    content.addView(copyDoneSteps);
                    TextView shareDoneSteps = Ui.link(c, "Partager les étapes faites");
                    shareDoneSteps.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            StringBuilder doneShare = new StringBuilder();
                            for (int i = 0; i < recipe.steps.size(); i++) {
                                if (!doneSteps.contains(i)) continue;
                                if (doneShare.length() > 0) doneShare.append("\n");
                                doneShare.append(i + 1).append(". ").append(recipe.steps.get(i));
                            }
                            shareText(recipe.title + "\n\n" + doneShare.toString(), "Partager les étapes faites");
                        }
                    });
                    content.addView(shareDoneSteps);
                    TextView speakDoneSteps = Ui.link(c, "Lire les étapes faites à voix haute");
                    speakDoneSteps.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            StringBuilder doneSpeech = new StringBuilder();
                            for (int i = 0; i < recipe.steps.size(); i++) {
                                if (!doneSteps.contains(i)) continue;
                                if (doneSpeech.length() > 0) doneSpeech.append(". ");
                                doneSpeech.append("Étape ").append(i + 1).append(". ").append(recipe.steps.get(i));
                            }
                            toggleSpeak(doneSpeech.toString(), "Lire les étapes faites à voix haute");
                        }
                    });
                    content.addView(speakDoneSteps);
                    TextView slowDoneSteps = Ui.link(c, "Lire les étapes faites lentement");
                    slowDoneSteps.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            StringBuilder doneSlow = new StringBuilder();
                            for (int i = 0; i < recipe.steps.size(); i++) {
                                if (!doneSteps.contains(i)) continue;
                                if (doneSlow.length() > 0) doneSlow.append(". ");
                                doneSlow.append("Étape ").append(i + 1).append(". ").append(recipe.steps.get(i));
                            }
                            speakSlow(doneSlow.toString());
                        }
                    });
                    content.addView(slowDoneSteps);
                    TextView shareDoneFrom = Ui.link(c, "Partager les étapes faites depuis une étape");
                    shareDoneFrom.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            chooseDoneFromStep(true);
                        }
                    });
                    content.addView(shareDoneFrom);
                    TextView copyDoneFrom = Ui.link(c, "Copier les étapes faites depuis une étape");
                    copyDoneFrom.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            chooseDoneFromStep(false);
                        }
                    });
                    content.addView(copyDoneFrom);
                    TextView resetDoneSteps = Ui.link(c, "Réinitialiser les étapes faites");
                    resetDoneSteps.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            doneSteps.clear();
                            saveDone();
                            render();
                        }
                    });
                    content.addView(resetDoneSteps);
                }
                if (doneSteps.size() < recipe.steps.size()) {
                    StringBuilder restCopy = new StringBuilder();
                    for (int i = 0; i < recipe.steps.size(); i++) {
                        if (doneSteps.contains(i)) continue;
                        if (restCopy.length() > 0) restCopy.append("\n");
                        restCopy.append(i + 1).append(". ").append(recipe.steps.get(i));
                    }
                    final String restCopyText = restCopy.toString();
                    TextView copyRestAll = Ui.link(c, "Copier les étapes restantes");
                    copyRestAll.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            Ui.copy(c, restCopyText);
                            Toast.makeText(c, "Étapes restantes copiées", Toast.LENGTH_SHORT).show();
                        }
                    });
                    content.addView(copyRestAll);
                    TextView shareRestAll = Ui.link(c, "Partager les étapes restantes");
                    shareRestAll.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            shareText(recipe.title + "\n\n" + restCopyText, "Partager les étapes restantes");
                        }
                    });
                    content.addView(shareRestAll);
                    StringBuilder restSpeech = new StringBuilder();
                    for (int i = 0; i < recipe.steps.size(); i++) {
                        if (doneSteps.contains(i)) continue;
                        if (restSpeech.length() > 0) restSpeech.append(". ");
                        restSpeech.append("Étape ").append(i + 1).append(". ").append(recipe.steps.get(i));
                    }
                    final String restSpeechText = restSpeech.toString();
                    TextView speakRestAll = Ui.link(c, "Lire les étapes restantes à voix haute");
                    speakRestAll.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            toggleSpeak(restSpeechText, "Lire les étapes restantes à voix haute");
                        }
                    });
                    content.addView(speakRestAll);
                    TextView markAllDone = Ui.link(c, "Marquer toutes les étapes comme faites");
                    markAllDone.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            for (int i = 0; i < recipe.steps.size(); i++) doneSteps.add(i);
                            saveDone();
                            render();
                        }
                    });
                    content.addView(markAllDone);
                }
            }
            if (!recipe.steps.isEmpty()) {
                TextView countDoneAll = Ui.link(c, "Compter les étapes faites");
                countDoneAll.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        int totalSteps = recipe.steps.size();
                        int doneCount = 0;
                        for (int i = 0; i < totalSteps; i++) {
                            if (doneSteps.contains(i)) doneCount++;
                        }
                        int rest = totalSteps - doneCount;
                        String message = doneCount + (doneCount > 1 ? " étapes faites" : " étape faite")
                                + " sur " + totalSteps + (totalSteps > 1 ? " étapes" : " étape");
                        if (rest > 0) message += ", " + rest + (rest > 1 ? " restantes." : " restante.");
                        else message += ", toutes les étapes sont faites.";
                        Ui.message(c, "Étapes faites", message);
                    }
                });
                content.addView(countDoneAll);
                TextView stepCharsAll = Ui.link(c, "Compter les caractères des étapes");
                stepCharsAll.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        StringBuilder msg = new StringBuilder();
                        int totalChars = 0;
                        for (int i = 0; i < recipe.steps.size(); i++) {
                            String step = recipe.steps.get(i);
                            if (step.trim().length() == 0) continue;
                            if (msg.length() > 0) msg.append("\n");
                            msg.append("Étape ").append(i + 1).append(" : ").append(step.length())
                                    .append(step.length() > 1 ? " caractères" : " caractère");
                            totalChars += step.length();
                        }
                        if (msg.length() == 0) {
                            Ui.message(c, "Caractères des étapes", "Aucune étape saisie dans cette recette.");
                            return;
                        }
                        msg.append("\nTotal : ").append(totalChars).append(totalChars > 1 ? " caractères" : " caractère");
                        Ui.message(c, "Caractères des étapes", msg.toString());
                    }
                });
                content.addView(stepCharsAll);
                TextView stepWordsAll = Ui.link(c, "Compter les mots des étapes");
                stepWordsAll.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        StringBuilder msg = new StringBuilder();
                        int totalWords = 0;
                        for (int i = 0; i < recipe.steps.size(); i++) {
                            String step = recipe.steps.get(i).trim();
                            if (step.length() == 0) continue;
                            int words = step.split("\\s+").length;
                            if (msg.length() > 0) msg.append("\n");
                            msg.append("Étape ").append(i + 1).append(" : ").append(words)
                                    .append(words > 1 ? " mots" : " mot");
                            totalWords += words;
                        }
                        if (msg.length() == 0) {
                            Ui.message(c, "Mots des étapes", "Aucune étape saisie dans cette recette.");
                            return;
                        }
                        msg.append("\nTotal : ").append(totalWords).append(totalWords > 1 ? " mots" : " mot");
                        Ui.message(c, "Mots des étapes", msg.toString());
                    }
                });
                content.addView(stepWordsAll);
            }
            TextView top = Ui.link(c, "Revenir en haut");
            top.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    scroll.fullScroll(View.FOCUS_UP);
                }
            });
            content.addView(top);
        } else {
            mode.setText("Tout voir");
            navigation.setVisibility(VISIBLE);
            int total = recipe.steps.size();
            if (page == 0) {
                indicator.setText(ingredientsIndicator());
                addIngredients(content);
                addExtras(content);
                TextView backTop = Ui.link(c, "Revenir en haut");
                backTop.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        scroll.fullScroll(View.FOCUS_UP);
                    }
                });
                content.addView(backTop);
            } else {
                indicator.setText("Étape " + page + "/" + total + doneShortSuffix());
                String step = recipe.steps.get(page - 1);
                TextView t = Ui.text(c, step, sp(step.length() > 180 ? 26 : 32), Ui.INK);
                t.setGravity(Gravity.CENTER);
                t.setLineSpacing(Ui.dp(c, 6), 1f);
                content.setGravity(Gravity.CENTER);
                content.addView(t, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
                final int suggested = stepMinutes(step);
                if (suggested > 0) {
                    TextView suggestedTimer = Ui.link(c,
                            "Minuteur : " + suggested + " min (d'après l'étape)");
                    suggestedTimer.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            startTimer(suggested);
                        }
                    });
                    content.addView(suggestedTimer);
                }
                final int stepIdx = page - 1;
                boolean stepDone = doneSteps.contains(stepIdx);
                TextView markDone = Ui.link(c, stepDone ? "Étape faite" : "Marquer l'étape comme faite");
                markDone.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (doneSteps.contains(stepIdx)) {
                            doneSteps.remove(stepIdx);
                            Toast.makeText(c, "Étape démarquée", Toast.LENGTH_SHORT).show();
                        } else {
                            doneSteps.add(stepIdx);
                            Toast.makeText(c, "Étape marquée comme faite", Toast.LENGTH_SHORT).show();
                        }
                        saveDone();
                        render();
                    }
                });
                content.addView(markDone);
                if (!doneSteps.isEmpty()) {
                    TextView resetDone = Ui.link(c, "Réinitialiser les étapes faites");
                    resetDone.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            doneSteps.clear();
                            saveDone();
                            render();
                        }
                    });
                    content.addView(resetDone);
                }
                boolean hasNextTodo = false;
                for (int i = page; i < total; i++) {
                    if (!doneSteps.contains(i)) {
                        hasNextTodo = true;
                        break;
                    }
                }
                if (hasNextTodo) {
                    TextView nextTodo = Ui.link(c, "Étape suivante à faire");
                    nextTodo.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            int target = -1;
                            for (int i = page; i < total; i++) {
                                if (!doneSteps.contains(i)) {
                                    target = i + 1;
                                    break;
                                }
                            }
                            if (target < 0) {
                                Toast.makeText(c, "Aucune étape restante à faire", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            cancelTimer();
                            stopSpeaking();
                            page = target;
                            savePage(page);
                            render();
                        }
                    });
                    content.addView(nextTodo);
                }
                for (int i = 0; i < total; i++) {
                    if (doneSteps.contains(i)) continue;
                    final int firstUndone = i + 1;
                    TextView firstTodo = Ui.link(c, "Première étape non faite");
                    firstTodo.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            cancelTimer();
                            stopSpeaking();
                            page = firstUndone;
                            savePage(page);
                            render();
                        }
                    });
                    content.addView(firstTodo);
                    break;
                }
                if (page > 1) {
                    String prevStep = recipe.steps.get(page - 2);
                    if (prevStep.length() > 100) prevStep = prevStep.substring(0, 100) + "…";
                    TextView previewPrev = Ui.text(c, "Avant : " + prevStep, sp(18), Ui.GREY);
                    previewPrev.setGravity(Gravity.CENTER);
                    content.addView(previewPrev, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
                }
                if (page < total) {
                    String nextStep = recipe.steps.get(page);
                    if (nextStep.length() > 100) nextStep = nextStep.substring(0, 100) + "…";
                    TextView preview = Ui.text(c, "Ensuite : " + nextStep, sp(18), Ui.GREY);
                    preview.setGravity(Gravity.CENTER);
                    content.addView(preview, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
                }
                if (recipe.link.length() > 0) {
                    TextView openVideo = Ui.link(c, "Ouvrir la vidéo");
                    openVideo.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            listener.onVideo(recipe.link);
                        }
                    });
                    content.addView(openVideo);
                }
                final String shared = withVideo(recipe.title + "\nÉtape " + page + "/" + total + "\n" + step);
                TextView share = Ui.link(c, "Partager cette étape");
                share.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        shareText(shared, "Partager l'étape");
                    }
                });
                content.addView(share);
                TextView speak = Ui.link(c, "Lire l'étape à voix haute");
                speak.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        toggleSpeak(step, "Lire l'étape à voix haute");
                    }
                });
                content.addView(speak);
                TextView slow = Ui.link(c, "Lire lentement");
                slow.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        speakSlow(step);
                    }
                });
                content.addView(slow);
                TextView copyStep = Ui.link(c, "Copier cette étape");
                copyStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        Ui.copy(c, step);
                        Toast.makeText(c, "Étape copiée", Toast.LENGTH_SHORT).show();
                    }
                });
                content.addView(copyStep);
                TextView copyNumbered = Ui.link(c, "Copier l'étape numérotée");
                copyNumbered.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        Ui.copy(c, "Étape " + page + "/" + total + " : " + step);
                        Toast.makeText(c, "Étape numérotée copiée", Toast.LENGTH_SHORT).show();
                    }
                });
                content.addView(copyNumbered);
                TextView stepWords = Ui.link(c, "Compter les mots de l'étape");
                stepWords.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        String trimmed = step.trim();
                        int words = trimmed.length() == 0 ? 0 : trimmed.split("\\s+").length;
                        Toast.makeText(c, words + (words > 1 ? " mots" : " mot"), Toast.LENGTH_SHORT).show();
                    }
                });
                content.addView(stepWords);
                TextView copyIngredientsStep = Ui.link(c, "Copier les ingrédients");
                copyIngredientsStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (recipe.ingredients.isEmpty()) {
                            Toast.makeText(c, "Aucun ingrédient", Toast.LENGTH_SHORT).show();
                        } else {
                            copyIngredients();
                        }
                    }
                });
                content.addView(copyIngredientsStep);
                TextView shareIngredientsStep = Ui.link(c, "Partager les ingrédients");
                shareIngredientsStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (recipe.ingredients.isEmpty()) {
                            Toast.makeText(c, "Aucun ingrédient", Toast.LENGTH_SHORT).show();
                        } else {
                            shareIngredients();
                        }
                    }
                });
                content.addView(shareIngredientsStep);
                TextView copyRemainingStep = Ui.link(c, "Copier les ingrédients restants");
                copyRemainingStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (recipe.ingredients.isEmpty()) {
                            Toast.makeText(c, "Aucun ingrédient", Toast.LENGTH_SHORT).show();
                        } else {
                            String text = remainingIngredientsText();
                            if (text.length() == 0) {
                                Toast.makeText(c, "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
                            } else {
                                Ui.copy(c, text);
                                Toast.makeText(c, "Ingrédients restants copiés", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                });
                content.addView(copyRemainingStep);
                TextView shareRemainingStep = Ui.link(c, "Partager les ingrédients restants");
                shareRemainingStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (recipe.ingredients.isEmpty()) {
                            Toast.makeText(c, "Aucun ingrédient", Toast.LENGTH_SHORT).show();
                        } else {
                            String text = remainingIngredientsText();
                            if (text.length() == 0) {
                                Toast.makeText(c, "Tous les ingrédients sont cochés", Toast.LENGTH_SHORT).show();
                            } else {
                                shareText(recipe.title + "\n\n" + text, "Partager les ingrédients restants");
                            }
                        }
                    }
                });
                content.addView(shareRemainingStep);
                TextView copyCheckedStep = Ui.link(c, "Copier les ingrédients cochés");
                copyCheckedStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (recipe.ingredients.isEmpty()) {
                            Toast.makeText(c, "Aucun ingrédient", Toast.LENGTH_SHORT).show();
                        } else {
                            String text = checkedIngredientsText();
                            if (text.length() == 0) {
                                Toast.makeText(c, "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
                            } else {
                                Ui.copy(c, text);
                                Toast.makeText(c, "Ingrédients cochés copiés", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                });
                content.addView(copyCheckedStep);
                TextView shareCheckedStep = Ui.link(c, "Partager les ingrédients cochés");
                shareCheckedStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        if (recipe.ingredients.isEmpty()) {
                            Toast.makeText(c, "Aucun ingrédient", Toast.LENGTH_SHORT).show();
                        } else {
                            String text = checkedIngredientsText();
                            if (text.length() == 0) {
                                Toast.makeText(c, "Aucun ingrédient coché", Toast.LENGTH_SHORT).show();
                            } else {
                                shareText(recipe.title + "\n\n" + text, "Partager les ingrédients cochés");
                            }
                        }
                    }
                });
                content.addView(shareCheckedStep);
                TextView copyDetailsStep = Ui.link(c, "Copier les détails");
                copyDetailsStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        String details = detailsLine();
                        if (details.length() == 0) {
                            Toast.makeText(c, "Aucun détail", Toast.LENGTH_SHORT).show();
                        } else {
                            Ui.copy(c, details);
                            Toast.makeText(c, "Détails copiés", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
                content.addView(copyDetailsStep);
                TextView stepChars = Ui.link(c, "Compter les caractères de l'étape");
                stepChars.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        int chars = step.length();
                        Toast.makeText(c, chars + (chars > 1 ? " caractères" : " caractère"), Toast.LENGTH_SHORT).show();
                    }
                });
                content.addView(stepChars);
                TextView stepLines = Ui.link(c, "Compter les lignes de l'étape");
                stepLines.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        int lines = step.split("\\r?\\n").length;
                        Toast.makeText(c, lines + (lines > 1 ? " lignes" : " ligne"), Toast.LENGTH_SHORT).show();
                    }
                });
                content.addView(stepLines);
                TextView viewDetailsStep = Ui.link(c, "Voir les détails");
                viewDetailsStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        String details = detailsLine();
                        if (details.length() == 0) {
                            Toast.makeText(c, "Aucun détail", Toast.LENGTH_SHORT).show();
                        } else {
                            new AlertDialog.Builder(c)
                                    .setTitle("Détails")
                                    .setMessage(details)
                                    .setPositiveButton("Fermer", null)
                                    .show();
                        }
                    }
                });
                content.addView(viewDetailsStep);
                TextView shareDetailsStep = Ui.link(c, "Partager les détails");
                shareDetailsStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        String details = detailsLine();
                        if (details.length() == 0) {
                            Toast.makeText(c, "Aucun détail", Toast.LENGTH_SHORT).show();
                        } else {
                            shareText(recipe.title + "\n\n" + details, "Partager les détails");
                        }
                    }
                });
                content.addView(shareDetailsStep);
                TextView readDetailsStep = Ui.link(c, "Lire les détails à voix haute");
                readDetailsStep.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        String details = detailsLine();
                        if (details.length() == 0) {
                            Toast.makeText(c, "Aucun détail", Toast.LENGTH_SHORT).show();
                        } else {
                            toggleSpeak(details, "Lire les détails à voix haute");
                        }
                    }
                });
                content.addView(readDetailsStep);
                if (page < total) {
                    TextView lastStep = Ui.link(c, "Dernière étape");
                    lastStep.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            cancelTimer();
                            stopSpeaking();
                            page = total;
                            savePage(total);
                            render();
                        }
                    });
                    content.addView(lastStep);
                }
                if (page < total) {
                    StringBuilder rest = new StringBuilder();
                    for (int i = page - 1; i < recipe.steps.size(); i++) {
                        if (rest.length() > 0) rest.append(". ");
                        rest.append("Étape ").append(i + 1).append(". ").append(recipe.steps.get(i));
                    }
                    final String sequence = rest.toString();
                    TextView readRest = Ui.link(c, "Lire la suite");
                    readRest.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            speakSequence(sequence);
                        }
                    });
                    content.addView(readRest);
                    TextView readRestSlow = Ui.link(c, "Lire les étapes restantes lentement");
                    readRestSlow.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            speakSlow(sequence);
                        }
                    });
                    content.addView(readRestSlow);
                }
                StringBuilder restText = new StringBuilder();
                for (int i = page - 1; i < recipe.steps.size(); i++) {
                    restText.append(i + 1).append(". ").append(recipe.steps.get(i)).append("\n");
                }
                final String remainingSteps = restText.toString().trim();
                TextView copyRest = Ui.link(c, "Copier les étapes restantes");
                copyRest.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        Ui.copy(c, remainingSteps);
                        Toast.makeText(c, "Étapes restantes copiées", Toast.LENGTH_SHORT).show();
                    }
                });
                content.addView(copyRest);
                if (page < total) {
                    final String nextStep = recipe.steps.get(page);
                    TextView copyNext = Ui.link(c, "Copier l'étape suivante");
                    copyNext.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            Ui.copy(c, nextStep);
                            Toast.makeText(c, "Étape suivante copiée", Toast.LENGTH_SHORT).show();
                        }
                    });
                    content.addView(copyNext);
                    TextView speakNext = Ui.link(c, "Lire l'étape suivante");
                    speakNext.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            toggleSpeak(nextStep, "Lire l'étape suivante");
                        }
                    });
                    content.addView(speakNext);
                    final String nextShared = withVideo(recipe.title + "\nÉtape " + (page + 1) + "/" + total + "\n" + nextStep);
                    TextView shareNext = Ui.link(c, "Partager l'étape suivante");
                    shareNext.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            shareText(nextShared, "Partager l'étape suivante");
                        }
                    });
                    content.addView(shareNext);
                    TextView slowNext = Ui.link(c, "Lire l'étape suivante lentement");
                    slowNext.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            speakSlow(nextStep);
                        }
                    });
                    content.addView(slowNext);
                }
                if (page > 1) {
                    final String previousStep = recipe.steps.get(page - 2);
                    TextView copyPrev = Ui.link(c, "Copier l'étape précédente");
                    copyPrev.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            Ui.copy(c, previousStep);
                            Toast.makeText(c, "Étape précédente copiée", Toast.LENGTH_SHORT).show();
                        }
                    });
                    content.addView(copyPrev);
                    TextView speakPrev = Ui.link(c, "Lire l'étape précédente");
                    speakPrev.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            toggleSpeak(previousStep, "Lire l'étape précédente");
                        }
                    });
                    content.addView(speakPrev);
                    TextView slowPrev = Ui.link(c, "Lire l'étape précédente lentement");
                    slowPrev.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            speakSlow(previousStep);
                        }
                    });
                    content.addView(slowPrev);
                    final String prevShared = withVideo(recipe.title + "\nÉtape " + (page - 1) + "/" + total + "\n" + previousStep);
                    TextView sharePrevStep = Ui.link(c, "Partager l'étape précédente");
                    sharePrevStep.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            shareText(prevShared, "Partager l'étape précédente");
                        }
                    });
                    content.addView(sharePrevStep);
                    TextView firstStep = Ui.link(c, "Revenir à l'étape 1");
                    firstStep.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            cancelTimer();
                            stopSpeaking();
                            page = 1;
                            savePage(1);
                            render();
                        }
                    });
                    content.addView(firstStep);
                    StringBuilder beforeCopy = new StringBuilder();
                    StringBuilder beforeSpeak = new StringBuilder();
                    for (int i = 0; i < page - 1; i++) {
                        beforeCopy.append(i + 1).append(". ").append(recipe.steps.get(i)).append("\n");
                        if (beforeSpeak.length() > 0) beforeSpeak.append(". ");
                        beforeSpeak.append("Étape ").append(i + 1).append(". ").append(recipe.steps.get(i));
                    }
                    final String previousSteps = beforeCopy.toString().trim();
                    final String previousSequence = beforeSpeak.toString();
                    TextView copyPrevious = Ui.link(c, "Copier les étapes précédentes");
                    copyPrevious.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            Ui.copy(c, previousSteps);
                            Toast.makeText(c, "Étapes précédentes copiées", Toast.LENGTH_SHORT).show();
                        }
                    });
                    content.addView(copyPrevious);
                    TextView sharePrevious = Ui.link(c, "Partager les étapes précédentes");
                    sharePrevious.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            shareText(recipe.title + "\n\n" + previousSteps, "Partager les étapes précédentes");
                        }
                    });
                    content.addView(sharePrevious);
                    TextView speakPrevious = Ui.link(c, "Lire les étapes précédentes");
                    speakPrevious.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            speakSequence(previousSequence);
                        }
                    });
                    content.addView(speakPrevious);
                }
                if (total > 1) {
                    TextView choose = Ui.link(c, "Choisir une étape");
                    choose.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            chooseStep();
                        }
                    });
                    content.addView(choose);
                }
                final String remainingShare = recipe.title + "\n\n" + remainingSteps;
                TextView shareRest = Ui.link(c, "Partager les étapes restantes");
                shareRest.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        shareText(remainingShare, "Partager les étapes restantes");
                    }
                });
                content.addView(shareRest);
                TextView toIngredients = Ui.link(c, "Voir les ingrédients");
                toIngredients.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        cancelTimer();
                        stopSpeaking();
                        page = 0;
                        render();
                    }
                });
                content.addView(toIngredients);
                if (recipe.note.length() > 0) {
                    TextView viewNote = Ui.link(c, "Voir la note");
                    viewNote.setOnClickListener(new OnClickListener() {
                        public void onClick(View v) {
                            new AlertDialog.Builder(c)
                                    .setTitle("Note")
                                    .setMessage(recipe.note)
                                    .setPositiveButton("Fermer", null)
                                    .show();
                        }
                    });
                    content.addView(viewNote);
                }
                TextView seeAll = Ui.link(c, "Tout voir");
                seeAll.setOnClickListener(new OnClickListener() {
                    public void onClick(View v) {
                        cancelTimer();
                        stopSpeaking();
                        showAll = true;
                        render();
                    }
                });
                content.addView(seeAll);
            }
            previous.setEnabled(page > 0);
            previous.setAlpha(page > 0 ? 1f : 0.35f);
            stepPosition.setText(page > 0 ? "Étape " + page + "/" + total + remainingSuffix(page, total) : "");
            next.setText(page >= total ? "Terminer" : "Suivant");
        }
        scroll.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        holder.addView(scroll);
    }

    private TextView heading(String s) {
        TextView t = Ui.text(getContext(), s, sp(19), Ui.GREY);
        t.setPadding(0, Ui.dp(getContext(), 14), 0, Ui.dp(getContext(), 6));
        return t;
    }

    private void addIngredients(LinearLayout content) {
        Context c = getContext();
        if (recipe.ingredients.isEmpty()) {
            content.addView(Ui.text(c, "Aucun ingrédient noté.", sp(20), Ui.GREY));
        }
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) {
                TextView h = Ui.text(c, s, sp(20), Ui.INK);
                h.setTypeface(Typeface.DEFAULT_BOLD);
                h.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 4));
                content.addView(h);
                continue;
            }
            final int index = i;
            final CheckBox box = new CheckBox(c);
            box.setText(s);
            box.setTextSize(sp(22));
            box.setMinHeight(Ui.dp(c, 52));
            box.setPadding(box.getPaddingLeft() + Ui.dp(c, 8), Ui.dp(c, 8), 0, Ui.dp(c, 8));
            box.setChecked(checked.contains(index));
            strike(box);
            if (hideCheckedOn && checked.contains(index)) box.setVisibility(GONE);
            box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean on) {
                    if (on) checked.add(index);
                    else checked.remove(index);
                    strike(box);
                    if (hideCheckedOn) box.setVisibility(on ? GONE : VISIBLE);
                    saveChecked();
                    updateCheckedLinks();
                    if (!showAll && page == 0) indicator.setText(ingredientsIndicator());
                }
            });
            content.addView(box, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
        checkAll = Ui.link(c, "Tout cocher");
        checkAll.setTextColor(Ui.GREY);
        checkAll.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                for (int i = 0; i < recipe.ingredients.size(); i++) {
                    if (!recipe.ingredients.get(i).endsWith(":")) checked.add(i);
                }
                saveChecked();
                render();
            }
        });
        content.addView(checkAll, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        clearChecked = Ui.link(c, "Tout décocher");
        clearChecked.setTextColor(Ui.GREY);
        clearChecked.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                checked.clear();
                saveChecked();
                render();
            }
        });
        content.addView(clearChecked, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        hideChecked = Ui.link(c, hideCheckedOn ? "Afficher les cochés" : "Masquer les cochés");
        hideChecked.setTextColor(Ui.GREY);
        hideChecked.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                hideCheckedOn = !hideCheckedOn;
                render();
            }
        });
        content.addView(hideChecked, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        invertChecked = Ui.link(c, "Inverser les coches");
        invertChecked.setTextColor(Ui.GREY);
        invertChecked.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                for (int i = 0; i < recipe.ingredients.size(); i++) {
                    if (recipe.ingredients.get(i).endsWith(":")) continue;
                    if (checked.contains(i)) checked.remove(i);
                    else checked.add(i);
                }
                saveChecked();
                render();
            }
        });
        content.addView(invertChecked, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        countCheckedLink = Ui.link(c, "Compter les ingrédients cochés");
        countCheckedLink.setTextColor(Ui.GREY);
        countCheckedLink.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                int total = 0;
                int done = 0;
                for (int i = 0; i < recipe.ingredients.size(); i++) {
                    if (recipe.ingredients.get(i).endsWith(":")) continue;
                    total++;
                    if (checked.contains(i)) done++;
                }
                if (total == 0) {
                    Ui.message(c, "Ingrédients cochés", "Cette recette n'a aucun ingrédient.");
                    return;
                }
                int left = total - done;
                String message = done + (done > 1 ? " ingrédients cochés" : " ingrédient coché")
                        + " sur " + total;
                if (left > 0) message += ", " + left + (left > 1 ? " restants." : " restant.");
                else message += ", tous les ingrédients sont cochés.";
                Ui.message(c, "Ingrédients cochés", message);
            }
        });
        content.addView(countCheckedLink, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        remainingLabel = Ui.text(c, "", 16, Ui.GREY);
        content.addView(remainingLabel, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        updateCheckedLinks();
    }

    private String ingredientsIndicator() {
        int total = 0;
        int done = 0;
        int sections = 0;
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String item = recipe.ingredients.get(i);
            if (item.endsWith(":")) {
                sections++;
                continue;
            }
            total++;
            if (checked.contains(i)) done++;
        }
        String value;
        if (total == 0) value = "Ingrédients";
        else value = "Ingrédients (" + done + "/" + total + ") · " + (done * 100 / total) + " %";
        if (sections > 0) value += " · " + sections + (sections > 1 ? " sections" : " section");
        return value;
    }

    private boolean hasCheckableIngredient() {
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (!recipe.ingredients.get(i).endsWith(":")) return true;
        }
        return false;
    }

    private boolean allIngredientsChecked() {
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            if (recipe.ingredients.get(i).endsWith(":")) continue;
            if (!checked.contains(i)) return false;
        }
        return true;
    }

    private void updateCheckedLinks() {
        if (clearChecked != null) {
            clearChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (checkAll != null) {
            checkAll.setVisibility(hasCheckableIngredient() && !allIngredientsChecked() ? VISIBLE : GONE);
        }
        if (remainingLabel != null) {
            int total = 0;
            int left = 0;
            for (int i = 0; i < recipe.ingredients.size(); i++) {
                if (recipe.ingredients.get(i).endsWith(":")) continue;
                total++;
                if (!checked.contains(i)) left++;
            }
            if (total == 0) {
                remainingLabel.setVisibility(GONE);
            } else {
                remainingLabel.setVisibility(VISIBLE);
                remainingLabel.setText(left == 0 ? "Tous les ingrédients sont cochés"
                        : left + (left > 1 ? " ingrédients restants" : " ingrédient restant"));
            }
        }
        if (copyRemaining != null) {
            copyRemaining.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (shareRemaining != null) {
            shareRemaining.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (copyChecked != null) {
            copyChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (shareChecked != null) {
            shareChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (speakRemaining != null) {
            speakRemaining.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (speakRemainingSlow != null) {
            speakRemainingSlow.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (speakChecked != null) {
            speakChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (speakCheckedSlow != null) {
            speakCheckedSlow.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
        }
        if (hideChecked != null) {
            hideChecked.setVisibility(checked.isEmpty() ? GONE : VISIBLE);
            hideChecked.setText(hideCheckedOn ? "Afficher les cochés" : "Masquer les cochés");
        }
        if (invertChecked != null) {
            invertChecked.setVisibility(hasCheckableIngredient() ? VISIBLE : GONE);
        }
        if (countCheckedLink != null) {
            countCheckedLink.setVisibility(hasCheckableIngredient() ? VISIBLE : GONE);
        }
    }

    private static void strike(CheckBox box) {
        boolean on = box.isChecked();
        box.setTextColor(on ? Ui.GREY : Ui.INK);
        box.setPaintFlags(on ? box.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : box.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelTimer();
        stopSpeaking();
        if (tts != null) {
            tts.shutdown();
            tts = null;
            ttsReady = false;
        }
        super.onDetachedFromWindow();
    }

    // Glissement du doigt : gauche = suivant, droite = precedent.

    private boolean horizontal(MotionEvent e, int min) {
        float dx = Math.abs(e.getX() - downX);
        return !showAll && dx > min && dx > Math.abs(e.getY() - downY) * 1.5f;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            return horizontal(e, ViewConfiguration.get(getContext()).getScaledTouchSlop() * 2);
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP && horizontal(e, Ui.dp(getContext(), 60))) {
            go(e.getX() < downX ? 1 : -1);
        }
        return true;
    }
}
