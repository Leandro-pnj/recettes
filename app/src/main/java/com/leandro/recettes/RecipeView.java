package com.leandro.recettes;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.HashSet;

/** La recette : la liste des ingredients puis les etapes, une par ecran. */
final class RecipeView extends LinearLayout {
    interface Listener {
        void onClose();

        void onVideo(String link);
    }

    static final float TITLE_SP = 28;

    final Recipe recipe;
    private final Listener listener;
    private final FrameLayout holder;
    private final TextView subtitle;
    private final TextView previous;
    private final TextView next;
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
        top.setPadding(Ui.dp(c, 16), Ui.dp(c, 10), Ui.dp(c, 16), Ui.dp(c, 10));
        LinearLayout names = Ui.column(c);
        TextView title = Ui.text(c, r.title, 20, Ui.INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        names.addView(title, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        subtitle = Ui.text(c, "", 14, Ui.GREY);
        names.addView(subtitle, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        top.addView(names, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        previous = navButton(c, "Précédent");
        previous.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                if (showAll || page <= 0) listener.onClose();
                else go(-1);
            }
        });
        top.addView(previous);
        next = navButton(c, "Suivant");
        next.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                if (showAll) {
                    listener.onClose();
                    return;
                }
                if (page >= recipe.steps.size()) listener.onClose();
                else go(1);
            }
        });
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        nextParams.leftMargin = Ui.dp(c, 8);
        top.addView(next, nextParams);
        addView(top, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));

        View line = new View(c);
        line.setBackgroundColor(0xFFE8E4DD);
        addView(line, new LinearLayout.LayoutParams(Ui.MATCH, Ui.dp(c, 1)));

        holder = new FrameLayout(c);
        addView(holder, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));

        loadChecked();
        page = 0;
        render();
    }

    private TextView navButton(Context c, String label) {
        TextView t = Ui.text(c, label, 16, Ui.INK);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFFF2F0ED);
        shape.setCornerRadius(Ui.dp(c, 22));
        t.setBackground(shape);
        return t;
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
        checkedPrefs().edit().putString(recipe.id, a.toString()).apply();
    }

    void restore(int page, boolean showAll, HashSet<Integer> checked) {
        this.page = Math.max(0, Math.min(recipe.steps.size(), page));
        this.showAll = showAll;
        if (checked != null) this.checked = checked;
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
        int total = recipe.steps.size();
        next.setEnabled(true);
        next.setAlpha(1f);
        if (showAll) {
            subtitle.setText("Toute la recette");
            previous.setVisibility(GONE);
            next.setText("Fermer");
            renderAll(c);
            return;
        }
        previous.setVisibility(VISIBLE);
        previous.setEnabled(true);
        previous.setAlpha(1f);
        if (page <= 0) {
            subtitle.setText("Ingrédients");
            next.setText(total > 0 ? "Suivant" : "Terminer");
            renderIngredients(c);
        } else {
            subtitle.setText("Étape " + page + " sur " + total);
            next.setText(page >= total ? "Terminer" : "Suivant");
            renderStep(c, recipe.steps.get(page - 1));
        }
    }

    private void renderIngredients(Context c) {
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        LinearLayout content = Ui.column(c);
        content.setPadding(Ui.dp(c, 22), Ui.dp(c, 12), Ui.dp(c, 22), Ui.dp(c, 28));
        addIngredients(content);
        addNote(content);
        scroll.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        holder.addView(scroll, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void renderStep(Context c, String step) {
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(HORIZONTAL);
        body.setGravity(Gravity.CENTER_VERTICAL);
        body.setPadding(Ui.dp(c, 28), Ui.dp(c, 20), Ui.dp(c, 28), Ui.dp(c, 20));
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        int side = Math.max(Ui.dp(c, 120), Math.min((int) (Math.min(width, height) * 0.32f), Ui.dp(c, 280)));
        StepIconView icon = new StepIconView(c);
        icon.setStep(step);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(side, side);
        iconParams.rightMargin = Ui.dp(c, 28);
        body.addView(icon, iconParams);
        TextView text = Ui.text(c, step, sp(step.length() > 180 ? 25 : 31), Ui.INK);
        text.setGravity(Gravity.LEFT);
        text.setLineSpacing(Ui.dp(c, 6), 1f);
        body.addView(text, new LinearLayout.LayoutParams(0, Ui.WRAP, 1));
        scroll.addView(body, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        holder.addView(scroll, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private void renderAll(Context c) {
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        LinearLayout content = Ui.column(c);
        content.setPadding(Ui.dp(c, 22), Ui.dp(c, 12), Ui.dp(c, 22), Ui.dp(c, 28));
        content.addView(heading(c, "Ingrédients"));
        addIngredients(content);
        addNote(content);
        content.addView(heading(c, "Étapes"));
        if (recipe.steps.isEmpty()) {
            content.addView(Ui.text(c, "Aucune étape notée.", sp(19), Ui.GREY));
        }
        for (int i = 0; i < recipe.steps.size(); i++) {
            final int stepPage = i + 1;
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(c, 10), 0, Ui.dp(c, 10));
            StepIconView icon = new StepIconView(c);
            icon.setStep(recipe.steps.get(i));
            row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(c, 54), Ui.dp(c, 54)));
            TextView t = Ui.text(c, (i + 1) + ".  " + recipe.steps.get(i), sp(20), Ui.INK);
            t.setLineSpacing(Ui.dp(c, 4), 1f);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, Ui.WRAP, 1);
            textParams.leftMargin = Ui.dp(c, 16);
            row.addView(t, textParams);
            row.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    showAll = false;
                    page = stepPage;
                    render();
                }
            });
            content.addView(row, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
        scroll.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        holder.addView(scroll, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
    }

    private TextView heading(Context c, String label) {
        TextView t = Ui.text(c, label, 17, Ui.GREY);
        t.setPadding(0, Ui.dp(c, 16), 0, Ui.dp(c, 6));
        return t;
    }

    private void addIngredients(LinearLayout content) {
        Context c = getContext();
        if (recipe.ingredients.isEmpty()) {
            content.addView(Ui.text(c, "Aucun ingrédient noté.", sp(19), Ui.GREY));
        }
        for (int i = 0; i < recipe.ingredients.size(); i++) {
            String s = recipe.ingredients.get(i);
            if (s.endsWith(":")) {
                TextView h = Ui.text(c, s, sp(20), Ui.INK);
                h.setTypeface(Typeface.DEFAULT_BOLD);
                h.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 4));
                content.addView(h, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
                continue;
            }
            final int index = i;
            final CheckBox box = new CheckBox(c);
            box.setText(s);
            box.setTextSize(sp(21));
            box.setMinHeight(Ui.dp(c, 54));
            box.setPadding(box.getPaddingLeft() + Ui.dp(c, 6), Ui.dp(c, 8), 0, Ui.dp(c, 8));
            box.setChecked(checked.contains(index));
            strike(box);
            box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean on) {
                    if (on) checked.add(index);
                    else checked.remove(index);
                    strike(box);
                    saveChecked();
                }
            });
            content.addView(box, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        }
    }

    private void addNote(LinearLayout content) {
        if (recipe.note == null || recipe.note.trim().length() == 0) return;
        Context c = getContext();
        TextView noteTitle = Ui.text(c, "Note", 17, Ui.GREY);
        noteTitle.setPadding(0, Ui.dp(c, 22), 0, Ui.dp(c, 4));
        content.addView(noteTitle, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        TextView note = Ui.text(c, recipe.note.trim(), sp(18), Ui.INK);
        note.setLineSpacing(Ui.dp(c, 4), 1f);
        content.addView(note, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    }

    private float sp(float base) {
        int level = getContext().getSharedPreferences("accueil", Context.MODE_PRIVATE).getInt("texte", 1);
        float scale = 1f;
        if (level == 0) scale = 0.85f;
        else if (level == 2) scale = 1.25f;
        else if (level == 3) scale = 1.5f;
        return base * scale;
    }

    private static void strike(CheckBox box) {
        boolean on = box.isChecked();
        box.setTextColor(on ? Ui.GREY : Ui.INK);
        box.setPaintFlags(on ? box.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                : box.getPaintFlags() & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
    }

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
