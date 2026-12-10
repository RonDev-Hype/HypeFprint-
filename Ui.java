package com.hypefprint.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

final class Ui {
    static final int BG = 0xFF0B0A12, CARD = 0xFF16131F, CARD2 = 0xFF211C31;
    static final int TXT = 0xFFFFFFFF, SUB = 0xFFA6A0BF;
    static final int ACC = 0xFF8A3FFC, ACC2 = 0xFFC04BFF, OK = 0xFF3DDC97, BAD = 0xFFFF5C7A;
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    interface IntCb { void on(int v); }

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable box(Context c, int color, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, rDp));
        return g;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = box(c, CARD, 24);
        bg.setStroke(dp(c, 1), 0x44A64BFF);
        l.setBackground(bg);
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.bottomMargin = dp(c, 14);
        l.setLayoutParams(lp);
        return l;
    }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView h(Context c, String s) {
        TextView t = tv(c, s, 17, TXT, true);
        return t;
    }

    static TextView sub(Context c, String s) {
        TextView t = tv(c, s, 13, SUB, false);
        t.setPadding(0, dp(c, 3), 0, dp(c, 10));
        t.setLineSpacing(0f, 1.1f);
        return t;
    }

    static void pressFx(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View x, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    x.animate().scaleX(1f).scaleY(1f).setDuration(170).start();
                }
                return false;
            }
        });
    }

    static TextView pill(Context c, String s, boolean filled) {
        TextView t = tv(c, s, 14, filled ? TXT : ACC2, true);
        t.setGravity(Gravity.CENTER);
        int ph = dp(c, 14), pv = dp(c, 11);
        t.setPadding(ph, pv, ph, pv);
        if (filled) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{ACC, ACC2});
            g.setCornerRadius(dp(c, 14));
            t.setBackground(g);
        } else {
            t.setBackground(box(c, 0x22C04BFF, 14));
        }
        t.setClickable(true);
        pressFx(t);
        return t;
    }

    static SeekBar slider(Context c, final int min, int max, int val, final IntCb cb) {
        SeekBar s = new SeekBar(c);
        s.setMax(max - min);
        s.setProgress(val - min);
        s.setProgressTintList(ColorStateList.valueOf(ACC2));
        s.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        s.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        s.setPadding(dp(c, 8), dp(c, 10), dp(c, 8), dp(c, 10));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                if (user) cb.on(p + min);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        return s;
    }

    static LinearLayout.LayoutParams weight(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        lp.leftMargin = margin;
        lp.rightMargin = margin;
        return lp;
    }
}
