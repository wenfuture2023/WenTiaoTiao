package com.win11.skipads;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 纯 Canvas 绘制的 Fluent 线性图标，避免依赖任何第三方图标库 */
final class Icons {
    static final int APPS = 1, FAV = 2, RUN = 3, STORAGE = 4, PERM = 5, SETTINGS = 6,
            SEARCH = 7, INSTALL = 8, BACK = 9, SORT = 10, UNINSTALL = 11, OPEN = 12,
            DETAILS = 13, REFRESH = 14, EXPORT = 15, GRID = 16, LIST = 17, CLOSE = 18,
            CHECK = 19, THEME = 20, INFO = 21, CLEAR = 22, PLAY = 23, MORE = 24,
            AUTO_START = 25;

    private Icons() {}

    static final class IconView extends View {
        private int icon = APPS;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

        IconView(Context c, int icon, int color, int sizeDp) {
            super(c);
            setIcon(icon);
            setTint(color);
            int s = Ui.dp(c, sizeDp);
            setLayoutParams(new android.view.ViewGroup.LayoutParams(s, s));
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(1.7f);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
        }

        void setIcon(int i) { icon = i; invalidate(); }
        void setTint(int c) { stroke.setColor(c); fill.setColor(c); invalidate(); }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            c.save();
            c.scale(getWidth() / 24f, getHeight() / 24f);
            draw(c, icon);
            c.restore();
        }

        private void rect(Canvas c, float x, float y, float w, float h, float r, boolean filled) {
            RectF rf = new RectF(x, y, x + w, y + h);
            if (filled) c.drawRoundRect(rf, r, r, fill); else c.drawRoundRect(rf, r, r, stroke);
        }

        private void draw(Canvas c, int id) {
            Path p;
            switch (id) {
                case APPS:
                    rect(c, 3, 3, 7.5f, 7.5f, 1.6f, false);
                    rect(c, 13.5f, 3, 7.5f, 7.5f, 1.6f, false);
                    rect(c, 3, 13.5f, 7.5f, 7.5f, 1.6f, false);
                    rect(c, 13.5f, 13.5f, 7.5f, 7.5f, 1.6f, false);
                    break;
                case FAV:
                    p = new Path();
                    p.moveTo(12, 2.8f); p.lineTo(14.9f, 9.1f); p.lineTo(21.6f, 9.7f);
                    p.lineTo(16.6f, 14.1f); p.lineTo(18.1f, 20.7f); p.lineTo(12, 17.2f);
                    p.lineTo(5.9f, 20.7f); p.lineTo(7.4f, 14.1f); p.lineTo(2.4f, 9.7f);
                    p.lineTo(9.1f, 9.1f); p.close();
                    c.drawPath(p, stroke);
                    break;
                case RUN:
                    c.drawCircle(12, 12, 9, stroke);
                    p = new Path();
                    p.moveTo(6.5f, 12); p.lineTo(10, 12); p.lineTo(12, 7.5f);
                    p.lineTo(14.2f, 16); p.lineTo(16.3f, 12); p.lineTo(18, 12);
                    c.drawPath(p, stroke);
                    break;
                case STORAGE:
                    c.drawCircle(12, 12, 8.5f, stroke);
                    p = new Path();
                    p.moveTo(12, 12); p.lineTo(12, 3.5f);
                    c.drawPath(p, stroke);
                    RectF arc = new RectF(3.5f, 3.5f, 20.5f, 20.5f);
                    c.drawArc(arc, -90, 128, true, fill);
                    c.drawCircle(12, 12, 8.5f, stroke);
                    break;
                case PERM:
                    p = new Path();
                    p.moveTo(12, 2.6f); p.lineTo(20, 5.6f); p.lineTo(19.3f, 13.5f);
                    p.quadTo(18, 18.6f, 12, 21.3f);
                    p.quadTo(6, 18.6f, 4.7f, 13.5f);
                    p.lineTo(4, 5.6f); p.close();
                    c.drawPath(p, stroke);
                    p = new Path();
                    p.moveTo(8.7f, 12.1f); p.lineTo(11.1f, 14.5f); p.lineTo(15.6f, 9.7f);
                    c.drawPath(p, stroke);
                    break;
                case SETTINGS:
                    c.drawCircle(12, 12, 3.1f, stroke);
                    p = new Path();
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        float x1 = 12 + (float) Math.cos(a) * 5.4f;
                        float y1 = 12 + (float) Math.sin(a) * 5.4f;
                        float x2 = 12 + (float) Math.cos(a) * 8.6f;
                        float y2 = 12 + (float) Math.sin(a) * 8.6f;
                        p.moveTo(x1, y1); p.lineTo(x2, y2);
                    }
                    c.drawPath(p, stroke);
                    break;
                case SEARCH:
                    c.drawCircle(10.6f, 10.6f, 6.6f, stroke);
                    c.drawLine(15.6f, 15.6f, 20.5f, 20.5f, stroke);
                    break;
                case INSTALL:
                    c.drawLine(12, 3.3f, 12, 14.8f, stroke);
                    c.drawLine(8.2f, 11, 12, 14.9f, stroke);
                    c.drawLine(15.8f, 11, 12, 14.9f, stroke);
                    c.drawLine(4.5f, 18.5f, 19.5f, 18.5f, stroke);
                    c.drawLine(4.5f, 18.5f, 4.5f, 21f, stroke);
                    c.drawLine(19.5f, 18.5f, 19.5f, 21f, stroke);
                    break;
                case EXPORT:
                    c.drawLine(12, 15.5f, 12, 3.8f, stroke);
                    c.drawLine(8.3f, 7.5f, 12, 3.7f, stroke);
                    c.drawLine(15.7f, 7.5f, 12, 3.7f, stroke);
                    c.drawLine(4.5f, 17.5f, 19.5f, 17.5f, stroke);
                    c.drawLine(4.5f, 17.5f, 4.5f, 21f, stroke);
                    c.drawLine(19.5f, 17.5f, 19.5f, 21f, stroke);
                    break;
                case BACK:
                    p = new Path();
                    p.moveTo(14.5f, 5); p.lineTo(8, 12); p.lineTo(14.5f, 19);
                    c.drawPath(p, stroke);
                    break;
                case SORT:
                    c.drawLine(4, 6.5f, 20, 6.5f, stroke);
                    c.drawLine(4, 12, 15.5f, 12, stroke);
                    c.drawLine(4, 17.5f, 11, 17.5f, stroke);
                    c.drawCircle(18.5f, 17.5f, 1.2f, fill);
                    break;
                case UNINSTALL:
                    rect(c, 5.5f, 7.5f, 13, 12.5f, 2, false);
                    c.drawLine(4, 7.5f, 20, 7.5f, stroke);
                    c.drawLine(9.5f, 7.5f, 9.5f, 5.2f, stroke);
                    c.drawLine(14.5f, 7.5f, 14.5f, 5.2f, stroke);
                    c.drawLine(10, 11, 10, 16.5f, stroke);
                    c.drawLine(14, 11, 14, 16.5f, stroke);
                    break;
                case OPEN:
                    rect(c, 4, 4, 10, 10, 2, false);
                    c.drawLine(13.5f, 4, 20, 4, stroke);
                    c.drawLine(20, 4, 20, 10.5f, stroke);
                    c.drawLine(20, 4, 11, 13, stroke);
                    c.drawLine(20, 14, 20, 20, stroke);
                    c.drawLine(20, 20, 4, 20, stroke);
                    c.drawLine(4, 20, 4, 14, stroke);
                    break;
                case DETAILS:
                case INFO:
                    c.drawCircle(12, 12, 9, stroke);
                    c.drawLine(12, 11, 12, 17, stroke);
                    c.drawCircle(12, 7.8f, 1, fill);
                    break;
                case REFRESH:
                    c.drawArc(new RectF(4, 4, 20, 20), 35, 290, false, stroke);
                    p = new Path();
                    p.moveTo(19.6f, 6.5f); p.lineTo(19.6f, 11.5f); p.lineTo(14.6f, 11.5f);
                    c.drawPath(p, stroke);
                    break;
                case GRID:
                    rect(c, 3.5f, 3.5f, 7, 7, 1.2f, false);
                    rect(c, 13.5f, 3.5f, 7, 7, 1.2f, false);
                    rect(c, 3.5f, 13.5f, 7, 7, 1.2f, false);
                    rect(c, 13.5f, 13.5f, 7, 7, 1.2f, false);
                    break;
                case LIST:
                    for (int i = 0; i < 4; i++) {
                        c.drawLine(4, 5 + i * 4.6f, 20, 5 + i * 4.6f, stroke);
                    }
                    break;
                case CLOSE:
                    c.drawLine(6, 6, 18, 18, stroke);
                    c.drawLine(18, 6, 6, 18, stroke);
                    break;
                case CHECK:
                    p = new Path();
                    p.moveTo(4.5f, 12.5f); p.lineTo(9.5f, 17.3f); p.lineTo(19.5f, 6.7f);
                    c.drawPath(p, stroke);
                    break;
                case THEME:
                    p = new Path();
                    p.moveTo(15.8f, 3.2f);
                    p.arcTo(new RectF(4.2f, 3.2f, 20.8f, 19.8f), 90, 180, false);
                    p.quadTo(8, 21, 7.6f, 16.4f);
                    p.quadTo(7.2f, 7.5f, 15.8f, 3.2f);
                    c.drawPath(p, stroke);
                    break;
                case CLEAR:
                    c.drawCircle(12, 12, 8.6f, stroke);
                    c.drawLine(9, 9, 15, 15, stroke);
                    c.drawLine(15, 9, 9, 15, stroke);
                    break;
                case PLAY:
                    p = new Path();
                    p.moveTo(8, 5.2f); p.lineTo(19, 12); p.lineTo(8, 18.8f); p.close();
                    c.drawPath(p, stroke);
                    break;
                case AUTO_START:
                    c.drawArc(new RectF(4.5f, 4.5f, 19.5f, 19.5f), 40, 300, false, stroke);
                    p = new Path();
                    p.moveTo(15.8f, 6.3f); p.lineTo(19.6f, 7.2f); p.lineTo(19f, 11f);
                    c.drawPath(p, stroke);
                    c.drawLine(12, 8.2f, 12, 12.6f, stroke);
                    c.drawLine(8.7f, 5.6f, 15.3f, 5.6f, stroke);
                    break;
                default:
                    c.drawCircle(12, 12, 7, stroke);
            }
        }
    }
}
