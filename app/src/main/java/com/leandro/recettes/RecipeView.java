package com.leandro.recettes;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashSet;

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
    int page;
    boolean showAll;
    HashSet<Integer> checked = new HashSet<Integer>();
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

        indicator = Ui.text(c, "", 17, Ui.GREY);
        indicator.setGravity(Gravity.CENTER_HORIZONTAL);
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
        navigation.addView(next, Ui.weight(c, 14));

        int side = Ui.dp(c, 20);
        LinearLayout steps = Ui.column(c);
        steps.addView(indicator, Ui.lp(c, Ui.MATCH, Ui.WRAP, 10));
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
        render();
    }

    private void shareRecipe() {
        StringBuilder text = new StringBuilder();
        text.append(recipe.title).append("\n\n");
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

    void restore(int page, boolean showAll, HashSet<Integer> checked) {
        this.page = page;
        this.showAll = showAll;
        this.checked = checked;
        render();
    }

    private void go(int delta) {
        int wanted = Math.max(0, Math.min(recipe.steps.size(), page + delta));
        if (wanted == page) return;
        page = wanted;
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
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        LinearLayout content = Ui.column(c);
        content.setPadding(Ui.dp(c, 6), Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 10));

        if (showAll) {
            mode.setText("Étape par étape");
            indicator.setText("Toute la recette");
            navigation.setVisibility(GONE);
            content.addView(heading("Ingrédients"));
            addIngredients(content);
            content.addView(heading("Étapes"));
            for (int i = 0; i < recipe.steps.size(); i++) {
                TextView t = Ui.text(c, (i + 1) + ".  " + recipe.steps.get(i), 21, Ui.INK);
                t.setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 8));
                content.addView(t);
            }
        } else {
            mode.setText("Tout voir");
            navigation.setVisibility(VISIBLE);
            int total = recipe.steps.size();
            if (page == 0) {
                indicator.setText("Ingrédients");
                addIngredients(content);
            } else {
                indicator.setText("Étape " + page + "/" + total);
                String step = recipe.steps.get(page - 1);
                TextView t = Ui.text(c, step, step.length() > 180 ? 26 : 32, Ui.INK);
                t.setGravity(Gravity.CENTER);
                t.setLineSpacing(Ui.dp(c, 6), 1f);
                content.setGravity(Gravity.CENTER);
                content.addView(t, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
            }
            previous.setEnabled(page > 0);
            previous.setAlpha(page > 0 ? 1f : 0.35f);
            next.setText(page >= total ? "Terminer" : "Suivant");
        }
        scroll.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        holder.addView(scroll);
    }

    private TextView heading(String s) {
        TextView t = Ui.text(getContext(), s, 19, Ui.GREY);
        t.setPadding(0, Ui.dp(getContext(), 14), 0, Ui.dp(getContext(), 6));
        return t;
    }

    private void addIngredients(LinearLayout content) {
        Context c = getContext();
        if (recipe.ingredients.isEmpty()) {
            content.addView(Ui.text(c, "Aucun ingrédient noté.", 20, Ui.GREY));
        }
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) {
                TextView h = Ui.text(c, s, 20, Ui.INK);
                h.setTypeface(Typeface.DEFAULT_BOLD);
                h.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 4));
                content.addView(h);
                continue;
            }
            final int index = i;
            final CheckBox box = new CheckBox(c);
            box.setText(s);
            box.setTextSize(22);
            box.setMinHeight(Ui.dp(c, 52));
            box.setPadding(box.getPaddingLeft() + Ui.dp(c, 8), Ui.dp(c, 8), 0, Ui.dp(c, 8));
            box.setChecked(checked.contains(index));
            strike(box);
            box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean on) {
                    if (on) checked.add(index);
                    else checked.remove(index);
                    strike(box);
                }
            });
            content.addView(box, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
    }

    private static void strike(CheckBox box) {
        boolean on = box.isChecked();
        box.setTextColor(on ? Ui.GREY : Ui.INK);
        box.setPaintFlags(on ? box.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : box.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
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
