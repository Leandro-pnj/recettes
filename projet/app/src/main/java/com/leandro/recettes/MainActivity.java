package com.leandro.recettes;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity implements RecipeView.Listener {
    private static final float TILE_SP = 17;

    private final ArrayList<Recipe> recipes = new ArrayList<Recipe>();
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private FrameLayout root;
    private GridView grid;
    private TextView empty;
    private Adapter adapter;
    private RecipeView detail;
    private boolean animating;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);

        grid = new GridView(this);
        grid.setNumColumns(columns());
        grid.setHorizontalSpacing(Ui.dp(this, 24));
        grid.setVerticalSpacing(Ui.dp(this, 26));
        grid.setPadding(Ui.dp(this, 28), Ui.dp(this, 32), Ui.dp(this, 28), Ui.dp(this, 100));
        grid.setClipToPadding(false);
        grid.setSelector(new ColorDrawable(0));
        grid.setVerticalScrollBarEnabled(false);
        adapter = new Adapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (animating || detail != null) return;
                Recipe r = recipes.get(position);
                if (r.openDirect && r.link.length() > 0) TikTok.open(MainActivity.this, r.link);
                else openRecipe((Tile) view, r);
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (!animating && detail == null) menu(recipes.get(position));
                return true;
            }
        });
        root.addView(grid, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));

        empty = Ui.text(this, "Touchez + pour ajouter une recette", 18, Ui.GREY);
        root.addView(empty, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));

        TextView add = Ui.text(this, "+", 30, 0xFF555555);
        add.setGravity(Gravity.CENTER);
        add.setIncludeFontPadding(false);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0xF5FFFFFF);
        circle.setStroke(Ui.dp(this, 1), 0xFFCCCCCC);
        add.setBackground(circle);
        add.setContentDescription("Ajouter une recette");
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (detail == null) startActivity(new Intent(MainActivity.this, AddActivity.class));
            }
        });
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60),
                Gravity.BOTTOM | Gravity.RIGHT);
        p.setMargins(0, 0, Ui.dp(this, 24), Ui.dp(this, 24));
        root.addView(add, p);

        setContentView(root);
        Images.cleanup(this, Store.all(this));
    }

    @Override
    protected void onResume() {
        super.onResume();
        recipes.clear();
        recipes.addAll(Store.all(this));
        adapter.notifyDataSetChanged();
        empty.setVisibility(recipes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        loader.shutdown();
        super.onDestroy();
    }

    private boolean landscape() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private int columns() {
        return landscape() ? 3 : 2;
    }

    @Override
    public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        grid.setNumColumns(columns());
        adapter.notifyDataSetChanged();
        if (detail != null && !animating) {
            RecipeView old = detail;
            detail = new RecipeView(this, old.recipe, landscape(), this);
            detail.restore(old.page, old.showAll, old.checked);
            root.removeView(old);
            root.addView(detail, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        }
    }

    @Override
    public void onBackPressed() {
        if (animating) return;
        if (detail != null) onClose();
        else super.onBackPressed();
    }

    public void onVideo(String link) {
        TikTok.open(this, link);
    }

    private RectF rect(View v) {
        int[] a = new int[2];
        int[] b = new int[2];
        v.getLocationInWindow(a);
        root.getLocationInWindow(b);
        float x = a[0] - b[0];
        float y = a[1] - b[1];
        return new RectF(x, y, x + v.getWidth(), y + v.getHeight());
    }

    private float px(float sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }

    private void openRecipe(final Tile tile, final Recipe r) {
        animating = true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final RecipeView view = new RecipeView(this, r, landscape(), this);
        view.setVisibility(View.INVISIBLE);
        detail = view;
        root.addView(view, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        view.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                view.getViewTreeObserver().removeOnPreDrawListener(this);
                final ZoomView zoom = new ZoomView(MainActivity.this, view.photo.bitmap, r.title,
                        rect(tile.photo), rect(view.photo), rect(tile.title), rect(view.title),
                        view.photo.radius, px(TILE_SP), px(RecipeView.TITLE_SP));
                zoom.setProgress(0);
                root.addView(zoom, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
                tile.setAlpha(0f);
                animate(zoom, 0f, 1f, new Runnable() {
                    public void run() {
                        view.setVisibility(View.VISIBLE);
                        root.removeView(zoom);
                        tile.setAlpha(1f);
                        animating = false;
                    }
                });
                return false; // on dessine seulement quand l'animation est en place
            }
        });
    }

    public void onClose() {
        if (animating || detail == null) return;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final RecipeView view = detail;
        Tile tile = null;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            if (child instanceof Tile && view.recipe.id.equals(((Tile) child).id)) tile = (Tile) child;
        }
        animating = true;
        if (tile == null) {
            view.animate().alpha(0f).setDuration(180).withEndAction(new Runnable() {
                public void run() {
                    root.removeView(view);
                    detail = null;
                    animating = false;
                }
            }).start();
            return;
        }
        final Tile target = tile;
        final ZoomView zoom = new ZoomView(this, view.photo.bitmap, view.recipe.title,
                rect(target.photo), rect(view.photo), rect(target.title), rect(view.title),
                view.photo.radius, px(TILE_SP), px(RecipeView.TITLE_SP));
        zoom.setProgress(1);
        target.setAlpha(0f);
        root.addView(zoom, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        root.removeView(view);
        detail = null;
        animate(zoom, 1f, 0f, new Runnable() {
            public void run() {
                root.removeView(zoom);
                target.setAlpha(1f);
                animating = false;
            }
        });
    }

    private void animate(final ZoomView zoom, float from, float to, final Runnable end) {
        ValueAnimator a = ValueAnimator.ofFloat(from, to);
        a.setDuration(260);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) {
                zoom.setProgress((Float) v.getAnimatedValue());
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animator) {
                end.run();
            }
        });
        a.start();
    }

    private void menu(final Recipe r) {
        String[] choices = {"Réglages", "Modifier", "Supprimer"};
        new AlertDialog.Builder(this)
                .setTitle(r.title)
                .setItems(choices, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            startActivity(new Intent(MainActivity.this, RecipeSettingsActivity.class)
                                    .putExtra("id", r.id));
                        } else if (which == 1) {
                            startActivity(new Intent(MainActivity.this, EditActivity.class)
                                    .putExtra("id", r.id));
                        } else {
                            confirmDelete(r);
                        }
                    }
                })
                .show();
    }

    private void confirmDelete(final Recipe r) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la recette ?")
                .setMessage(r.title)
                .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        Store.delete(MainActivity.this, r.id);
                        onResume();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private static final class Tile extends LinearLayout {
        final PhotoView photo;
        final TextView title;
        String id = "";

        Tile(Context c) {
            super(c);
            setOrientation(VERTICAL);
            photo = new PhotoView(c, true);
            addView(photo, new LayoutParams(Ui.MATCH, Ui.WRAP));
            title = Ui.text(c, "", TILE_SP, Ui.INK);
            title.setGravity(Gravity.CENTER_HORIZONTAL);
            title.setLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setIncludeFontPadding(false);
            LayoutParams p = new LayoutParams(Ui.MATCH, Ui.WRAP);
            p.topMargin = Ui.dp(c, 10);
            addView(title, p);
        }
    }

    private final class Adapter extends BaseAdapter {
        public int getCount() {
            return recipes.size();
        }

        public Object getItem(int position) {
            return recipes.get(position);
        }

        public long getItemId(int position) {
            return position;
        }

        public View getView(int position, View old, ViewGroup parent) {
            final Tile tile = old instanceof Tile ? (Tile) old : new Tile(MainActivity.this);
            final Recipe r = recipes.get(position);
            tile.id = r.id;
            tile.setAlpha(1f);
            tile.title.setText(r.title);
            tile.photo.set(Images.cachedThumb(r));
            tile.photo.setTag(r);
            if (tile.photo.bitmap == null) {
                loader.execute(new Runnable() {
                    public void run() {
                        if (tile.photo.getTag() != r) return;
                        final android.graphics.Bitmap b = Images.thumb(getApplicationContext(), r);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (tile.photo.getTag() == r) tile.photo.set(b);
                            }
                        });
                    }
                });
            }
            return tile;
        }
    }
}
