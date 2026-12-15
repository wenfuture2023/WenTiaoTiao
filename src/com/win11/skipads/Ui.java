package com.win11.skipads;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Fluent / Windows 11 风格的基础绘制工具 */
final class Ui {
    private Ui() {}

    static Context ctx;
    static int BG, BG2, CARD, CARD2, STROKE, TEXT, TEXT2, ACCENT;

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    static int sp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics()));
    }

    static GradientDrawable round(int color, float radius, int strokeColor, float stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(radius);
        if (strokeColor != 0 && stroke > 0) d.setStroke(Math.round(stroke), strokeColor);
        return d;
    }

    static View space(int w, int h) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(w, h));
        return v;
    }

    static LinearLayout row(Context c, int gravity) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(gravity);
        return l;
    }

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static TextView text(Context c, CharSequence s, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    static TextView button(Context c, String label, int bg, int fg, int radiusDp) {
        TextView t = text(c, label, 13, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(bg, Ui.dp(c, radiusDp), 0, 0));
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 9), Ui.dp(c, 14), Ui.dp(c, 9));
        return t;
    }

    static LinearLayout card(Context c, int color, int radiusDp) {
        LinearLayout l = col(c);
        l.setBackground(round(color, Ui.dp(c, radiusDp), STROKE, 1));
        l.setPadding(Ui.dp(c, 16), Ui.dp(c, 14), Ui.dp(c, 16), Ui.dp(c, 14));
        return l;
    }

    static String size(long bytes) {
        if (bytes <= 0) return "—";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    static int mix(int a, int b, float ratio) {
        return Color.argb(
                (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * ratio),
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * ratio),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * ratio),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * ratio));
    }
}
