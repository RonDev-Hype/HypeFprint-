package com.hypefprint.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Animation Studio: build your own hold animation from a base effect, colour, speed and power. */
public class StudioActivity extends Activity {
    private SharedPreferences sp;
    private FpAnims.Spec cur;
    private FpView prev;
    private LinearLayout col, baseRow, swatchRow, listBox;
    private EditText name;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = Prefs.sp(this);
        cur = new FpAnims.Spec();
        cur.custom = true;
        cur.color = FpAnims.COLORS[0];

        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pd = Ui.dp(this, 16);
        col.setPadding(pd, Ui.dp(this, 14), pd, Ui.dp(this, 28));
        sv.addView(col, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        setContentView(root);

        TextView back = Ui.tv(this, "<  Back", 15, Ui.ACC2, true);
        back.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 12));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        col.addView(back);
        col.addView(Ui.tv(this, "Animation Studio", 26, Ui.TXT, true));
        TextView s = Ui.sub(this, "Hold the button to test. Save it and it appears in your hold animations.");
        col.addView(s);

        // Preview
        LinearLayout pc = Ui.card(this);
        FrameLayout holder = new FrameLayout(this);
        prev = new FpView(this);
        float den = getResources().getDisplayMetrics().density;
        int diam = Math.round(64 * den);
        int box = Math.round(diam * FpView.BOX);
        holder.addView(prev, new FrameLayout.LayoutParams(box, box, Gravity.CENTER));
        pc.addView(holder, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        prev.configure(FpView.BOTH, sp.getInt(Prefs.K_STYLE, 0), cur,
                sp.getInt(Prefs.K_ACCENT, Ui.ACC), diam, 1f, false, sp.getBoolean(Prefs.K_HAPTIC, true));
        col.addView(pc);

        // Name
        LinearLayout nc = Ui.card(this);
        nc.addView(Ui.h(this, "Name"));
        name = new EditText(this);
        name.setHint("My animation");
        name.setHintTextColor(Ui.SUB);
        name.setTextColor(Ui.TXT);
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT);
        name.setBackground(Ui.box(this, Ui.CARD2, 14));
        name.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        nc.addView(name);
        col.addView(nc);

        // Base effect
        LinearLayout bc = Ui.card(this);
        bc.addView(Ui.h(this, "Base effect"));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        baseRow = new LinearLayout(this);
        baseRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(baseRow);
        bc.addView(hs);
        col.addView(bc);
        fillBase();

        // Colour
        LinearLayout cc = Ui.card(this);
        cc.addView(Ui.h(this, "Colour"));
        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        swatchRow = new LinearLayout(this);
        swatchRow.setOrientation(LinearLayout.HORIZONTAL);
        swatchRow.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        hs2.addView(swatchRow);
        cc.addView(hs2);
        cc.addView(Ui.sub(this, "Fine tune the hue"));
        cc.addView(Ui.slider(this, 0, 360, 270, new Ui.IntCb() {
            @Override public void on(int v) {
                cur.color = Color.HSVToColor(new float[]{v, 0.75f, 1f});
                fillSwatches();
                prev.setSpec(cur);
                prev.pulse(700);
            }
        }));
        col.addView(cc);
        fillSwatches();

        // Speed + power
        LinearLayout sc = Ui.card(this);
        sc.addView(Ui.h(this, "Speed"));
        sc.addView(Ui.slider(this, 50, 250, 100, new Ui.IntCb() {
            @Override public void on(int v) { cur.speed = v / 100f; prev.setSpec(cur); prev.pulse(900); }
        }));
        sc.addView(Ui.h(this, "Power"));
        sc.addView(Ui.slider(this, 50, 200, 100, new Ui.IntCb() {
            @Override public void on(int v) { cur.intensity = v / 100f; prev.setSpec(cur); prev.pulse(900); }
        }));
        col.addView(sc);

        TextView save = Ui.pill(this, "Save animation", true);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP);
        sl.bottomMargin = Ui.dp(this, 14);
        save.setLayoutParams(sl);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        });
        col.addView(save);

        listBox = Ui.card(this);
        col.addView(listBox);
        fillList();

        for (int i = 0; i < col.getChildCount(); i++) {
            View v = col.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(Ui.dp(this, 22));
            v.animate().alpha(1f).translationY(0f).setStartDelay(i * 45L).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void fillBase() {
        baseRow.removeAllViews();
        for (int i = 0; i < FpAnims.NAMES.length; i++) {
            final int idx = i;
            TextView t = Ui.tv(this, FpAnims.NAMES[i], 14, Ui.TXT, true);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            GradientDrawable g = Ui.box(this, Ui.CARD2, 14);
            if (cur.base == i) g.setStroke(Ui.dp(this, 2), Ui.ACC2);
            t.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.rightMargin = Ui.dp(this, 8);
            lp.topMargin = Ui.dp(this, 10);
            t.setLayoutParams(lp);
            Ui.pressFx(t);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    cur.base = idx;
                    fillBase();
                    prev.setSpec(cur);
                    prev.pulse(1200);
                }
            });
            baseRow.addView(t);
        }
    }

    private void fillSwatches() {
        swatchRow.removeAllViews();
        for (final int c : FpAnims.COLORS) {
            View v = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(c);
            if (cur.color == c) g.setStroke(Ui.dp(this, 3), 0xFFFFFFFF);
            v.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36));
            lp.rightMargin = Ui.dp(this, 10);
            v.setLayoutParams(lp);
            Ui.pressFx(v);
            v.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    cur.color = c;
                    fillSwatches();
                    prev.setSpec(cur);
                    prev.pulse(900);
                }
            });
            swatchRow.addView(v);
        }
    }

    private void save() {
        List<FpAnims.Spec> list = FpAnims.custom(this);
        String n = name.getText().toString().trim();
        if (n.isEmpty()) n = "My animation " + (list.size() + 1);
        FpAnims.Spec s = cur.copy();
        s.name = n;
        s.custom = true;
        list.add(s);
        FpAnims.saveCustom(this, list);
        sp.edit().putInt(Prefs.K_ANIM, FpAnims.NAMES.length + list.size() - 1).apply();
        Toast.makeText(this, "Saved and selected", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void fillList() {
        listBox.removeAllViews();
        listBox.addView(Ui.h(this, "Your animations"));
        final List<FpAnims.Spec> list = FpAnims.custom(this);
        if (list.isEmpty()) {
            listBox.addView(Ui.sub(this, "Nothing saved yet."));
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            final int idx = i;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            r.addView(Ui.tv(this, list.get(i).name, 15, Ui.TXT, false), new LinearLayout.LayoutParams(0, Ui.WRAP, 1f));
            TextView del = Ui.pill(this, "Delete", false);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    list.remove(idx);
                    FpAnims.saveCustom(StudioActivity.this, list);
                    int deleted = FpAnims.NAMES.length + idx;
                    int sel = sp.getInt(Prefs.K_ANIM, 0);
                    if (sel == deleted) sel = 0; else if (sel > deleted) sel--;
                    sp.edit().putInt(Prefs.K_ANIM, sel).apply();
                    fillList();
                }
            });
            r.addView(del);
            listBox.addView(r);
        }
    }
}
