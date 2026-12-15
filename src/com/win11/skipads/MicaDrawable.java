package com.win11.skipads;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** 模拟 Win11 Mica 背景：深色渐变 + 右上角主题色柔光 */
final class MicaDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearGradient linear;
    private RadialGradient glow;

    void refresh(int bg, int bg2, int accent) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) return;
        linear = new LinearGradient(0, 0, b.width(), b.height(), bg, bg2, Shader.TileMode.CLAMP);
        int a = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent));
        glow = new RadialGradient(b.width() * 0.92f, b.height() * 0.04f,
                Math.max(b.width(), b.height()) * 0.85f, a, Color.TRANSPARENT, Shader.TileMode.CLAMP);
        invalidateSelf();
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        refresh(Ui.BG, Ui.BG2, Ui.ACCENT);
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        paint.setShader(linear != null ? linear : new LinearGradient(0, 0, 1, 1, Ui.BG, Ui.BG2, Shader.TileMode.CLAMP));
        c.drawRect(b, paint);
        paint.setShader(glow);
        if (glow != null) c.drawRect(b, paint);
        paint.setShader(null);
    }

    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter cf) {}
    @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
}
