package com.hypefprint.app;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Smooth animated on/off switch. */
final class SwitchView extends View {
    interface OnChange { void on(boolean v); }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final ArgbEvaluator ev = new ArgbEvaluator();
    private boolean on;
    private float prog;
    private ValueAnimator va;
    private OnChange cb;

    SwitchView(Context c) {
        super(c);
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                setChecked(!on, true);
                if (cb != null) cb.on(on);
            }
        });
    }

    void setOnChange(OnChange c) { cb = c; }
    boolean isChecked() { return on; }

    void setChecked(boolean b, boolean anim) {
        on = b;
        if (va != null) va.cancel();
        if (!anim) { prog = b ? 1f : 0f; invalidate(); return; }
        va = ValueAnimator.ofFloat(prog, b ? 1f : 0f);
        va.setDuration(320);
        va.setInterpolator(new OvershootInterpolator(1.1f));
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                prog = (float) a.getAnimatedValue();
                invalidate();
            }
        });
        va.start();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(Ui.dp(getContext(), 60), Ui.dp(getContext(), 34));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float f = Math.max(0f, Math.min(1f, prog));
        p.setStyle(Paint.Style.FILL);
        p.setColor((Integer) ev.evaluate(f, 0xFF3A3550, 0xFF8A3FFC));
        r.set(0, 0, w, h);
        c.drawRoundRect(r, h / 2f, h / 2f, p);
        float pad = h * 0.12f;
        float kr = (h / 2f - pad) * (1f + 0.08f * (float) Math.sin(f * Math.PI));
        float x = pad + (h / 2f - pad) + (w - 2 * pad - 2 * (h / 2f - pad)) * prog;
        p.setColor(0x33000000);
        c.drawCircle(x, h / 2f + h * 0.04f, kr, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x, h / 2f, kr, p);
    }
}
