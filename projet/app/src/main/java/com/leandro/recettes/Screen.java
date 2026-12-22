package com.leandro.recettes;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Base des ecrans de formulaire : barre "Retour", contenu defilant, boutons en bas. */
public class Screen extends Activity {
    LinearLayout content;
    LinearLayout bottom;

    void build(String heading) {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.WHITE);

        LinearLayout top = Ui.row(this);
        top.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), 0);
        TextView back = Ui.link(this, "\u2039  Retour");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onBackPressed();
            }
        });
        top.addView(back);
        root.addView(top);

        ScrollView scroll = new ScrollView(this);
        content = Ui.column(this);
        content.setPadding(Ui.dp(this, 28), Ui.dp(this, 8), Ui.dp(this, 28), Ui.dp(this, 28));
        // le focus reste ici : le clavier ne s'ouvre pas tout seul
        content.setFocusable(true);
        content.setFocusableInTouchMode(true);
        content.addView(Ui.text(this, heading, 28, Ui.INK));
        scroll.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(scroll, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));

        bottom = Ui.row(this);
        bottom.setPadding(Ui.dp(this, 28), Ui.dp(this, 8), Ui.dp(this, 28), Ui.dp(this, 16));
        bottom.setVisibility(View.GONE);
        root.addView(bottom);
        setContentView(root);
    }
}
