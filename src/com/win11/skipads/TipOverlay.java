package com.win11.skipads;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/** 跳过成功时短暂显示的屏幕提示（悬浮窗）。 */
public final class TipOverlay {
    private TipOverlay() {}

    /** 显示一段提示；需要悬浮窗权限，未授权则静默。 */
    public static void show(Context c, String text, long durationMs) {
        if (text == null || text.length() == 0) return;
        if (!Settings.canDrawOverlays(c)) return;
        try {
            final WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            final TextView tv = new TextView(c);
            tv.setText(text);
            tv.setTextColor(0xFF000000);
            tv.setTextSize(19);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFFACC15); // 高对比度亮黄
            bg.setStroke(dp(c, 2), 0xFF000000); // 黑色描边，深浅背景下都清晰
            bg.setCornerRadius(dp(c, 24));
            tv.setBackground(bg);
            tv.setPadding(dp(c, 22), dp(c, 11), dp(c, 22), dp(c, 11));

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                            : WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = dp(c, 190);
            wm.addView(tv, lp);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override public void run() {
                    try { wm.removeView(tv); } catch (Throwable ignored) {}
                }
            }, durationMs);
        } catch (Throwable ignored) {
        }
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
