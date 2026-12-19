package com.win11.skipads;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 全局开屏广告跳过服务。
 *
 * 安全策略（防止霸屏 / 误触）：
 * 1) 完全跳过系统设置、权限弹窗、桌面、本应用、用户白名单 — 绝不在这些界面上点击。
 * 2) 只在目标应用切到前台后的短时间内生效（默认 10 秒），且受点击间隔限制。
 * 3) 优先扫描目标应用自己的窗口；找不到时再扫描当前窗口，但当前窗口属于危险界面则跳过。
 * 4) 支持文字关键词、明确的关闭按钮 id，以及非标准控件的坐标手势点击。
 * 5) 区域兜底（默认关闭）：仅在用户显式开启后，启动初期最多点 2 次右上角。
 * 6) 支持按应用自定义规则（文字/控件ID/坐标点）优先匹配。
 *
 * 全部逻辑在本地完成，不联网。
 */
public class SkipAdService extends AccessibilityService {
    private static final long WINDOW_MS = 10000L;   // 切到应用后的有效窗口
    private static final long BLIND_MS = 4000L;     // 区域兜底仅在前 4 秒
    private static final long BLIND_GAP = 900L;     // 区域兜底间隔
    private static final int MAX_BLIND = 2;         // 每次切换最多点 2 次

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastClick = 0;
    private long lastBlind = 0;
    private int blindCount = 0;
    private int blindIndex = 0;
    private String lastPkg = "";
    private long lastPkgAt = 0;
    private String launcherPkg = "";

    @Override protected void onServiceConnected() {
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
                | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
        info.notificationTimeout = 100;
        setServiceInfo(info);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        String pkg = event.getPackageName() != null ? event.getPackageName().toString() : "";

        // 防护 1：系统设置 / 权限弹窗 / 桌面 / 本应用 / 白名单 — 一律不处理
        if (isUnsafePackage(pkg) || Data.isExcluded(this, pkg)) return;

        long now = System.currentTimeMillis();
        if (!pkg.equals(lastPkg)) {
            lastPkg = pkg;
            lastPkgAt = now;
            blindCount = 0;
            blindIndex = 0;
            lastBlind = 0;
        } else if (now - lastPkgAt > WINDOW_MS) {
            return; // 同一应用停留过久，不再处理
        }
        if (now - lastClick < Data.throttleMs(this)) return;

        // ---- 策略 0：按应用自定义规则优先 ----
        List<Data.Rule> appRules = Data.rulesFor(pkg, this);
        if (!appRules.isEmpty()) {
            if (tryAppRules(pkg, appRules)) return;
        }

        // ---- 策略 1：文字 / 关闭按钮识别 ----
        List<Candidate> found = new ArrayList<Candidate>();
        List<String> keywords = Data.keywords(this);
        List<AccessibilityWindowInfo> windows = getWindows();
        if (windows != null && !windows.isEmpty()) {
            for (AccessibilityWindowInfo win : windows) {
                AccessibilityNodeInfo root = win.getRoot();
                if (root == null) continue;
                CharSequence rp = root.getPackageName();
                if (rp == null || !pkg.equals(rp.toString())) continue;
                collect(root, found, 0, keywords);
            }
        }
        if (found.isEmpty()) {
            // 有些应用的广告不在 WINDOW 列表里，需要兜底扫当前窗口。
            // 但当前窗口若是危险界面 / 白名单应用，则绝不点击。
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                CharSequence rp = root.getPackageName();
                String activePkg = rp == null ? "" : rp.toString();
                if (activePkg.length() == 0
                        || (!isUnsafePackage(activePkg) && !Data.isExcluded(this, activePkg))) {
                    collect(root, found, 0, keywords);
                }
            }
        }

        if (!found.isEmpty()) {
            Candidate best = found.get(0);
            for (Candidate c : found) {
                if (c.score > best.score) best = c;
            }
            if (best.score >= 60) {
                boolean ok = false;
                if (!best.gesture) {
                    ok = best.node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                }
                if (!ok) ok = tapAt(best.x, best.y);  // 非标准控件：坐标手势点击
                if (ok) {
                    lastClick = System.currentTimeMillis();
                    Data.recordSkip(this, pkg, best.label);
                    showToast(best.label);
                    return;
                }
            }
        }

        // ---- 策略 2：右上角区域兜底（默认关闭，且最多 2 次）----
        if (Data.aggressive(this) && blindCount < MAX_BLIND
                && now - lastPkgAt < BLIND_MS && now - lastBlind >= BLIND_GAP
                && isForegroundApp(pkg)) {
            if (blindClick()) {
                blindCount++;
                lastBlind = now;
                lastClick = now;
                Data.recordSkip(this, pkg, "区域点击");
                showToast("区域点击");
            }
        }
    }

    @Override public void onInterrupt() {
    }

    /* ---------- 按应用规则 ---------- */

    private boolean tryAppRules(final String pkg, List<Data.Rule> rules) {
        for (final Data.Rule r : rules) {
            if (r == null || !r.enabled) continue;
            if (r.value == null || r.value.trim().length() == 0) continue;
            if (r.type == Data.TYPE_POINT) {
                float[] xy = parsePoint(r.value);
                if (xy == null) continue;
                final float xRatio = xy[0], yRatio = xy[1];
                final String label = "规则:坐标";
                if (r.delayMs > 0) {
                    scheduleTap(pkg, label, xRatio, yRatio, r.delayMs);
                } else {
                    if (tapRatio(xRatio, yRatio)) {
                        onSkipped(pkg, label);
                        return true;
                    }
                }
                // 坐标规则无论是否立即成功都只尝试一次（避免连点），延迟的交给计划任务
                if (r.delayMs > 0) return true;
                continue;
            }

            Candidate hit = findByRule(pkg, r);
            if (hit != null) {
                if (r.delayMs > 0) {
                    scheduleNodeTap(pkg, hit, r.delayMs);
                    return true;
                }
                boolean ok = false;
                if (!hit.gesture) ok = hit.node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                if (!ok) ok = tapAt(hit.x, hit.y);
                if (ok) {
                    onSkipped(pkg, hit.label);
                    return true;
                }
            }
        }
        return false;
    }

    private Candidate findByRule(String pkg, Data.Rule rule) {
        List<Candidate> found = new ArrayList<Candidate>();
        List<AccessibilityWindowInfo> windows = getWindows();
        if (windows != null && !windows.isEmpty()) {
            for (AccessibilityWindowInfo win : windows) {
                AccessibilityNodeInfo root = win.getRoot();
                if (root == null) continue;
                CharSequence rp = root.getPackageName();
                if (rp == null || !pkg.equals(rp.toString())) continue;
                collectRule(root, found, 0, rule);
            }
        }
        if (found.isEmpty()) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                CharSequence rp = root.getPackageName();
                String activePkg = rp == null ? "" : rp.toString();
                if (activePkg.length() == 0
                        || (!isUnsafePackage(activePkg) && !Data.isExcluded(this, activePkg))) {
                    collectRule(root, found, 0, rule);
                }
            }
        }
        if (found.isEmpty()) return null;
        // first/best
        Candidate best = found.get(0);
        for (Candidate c : found) if (c.score > best.score) best = c;
        return best;
    }

    private void collectRule(AccessibilityNodeInfo node, List<Candidate> out, int depth, Data.Rule rule) {
        if (node == null || depth > 20 || out.size() >= 20) return;

        String text = readText(node);
        String id = node.getViewIdResourceName() == null ? "" : node.getViewIdResourceName();
        String idLower = id.toLowerCase(Locale.US);
        String needle = rule.value == null ? "" : rule.value.trim();
        String needleLower = needle.toLowerCase(Locale.US);

        boolean hit = false;
        int score = 0;
        if (rule.type == Data.TYPE_TEXT) {
            String t = text.toLowerCase(Locale.US);
            if (needleLower.length() > 0 && t.equals(needleLower)) { hit = true; score = 120; }
            else if (needleLower.length() > 0 && t.contains(needleLower)) { hit = true; score = 100; }
        } else if (rule.type == Data.TYPE_ID) {
            if (needleLower.length() > 0 && idLower.equals(needleLower)) { hit = true; score = 130; }
            else if (needleLower.length() > 0 && idLower.contains(needleLower)) { hit = true; score = 110; }
        }

        if (hit && node.isEnabled() && node.isVisibleToUser()) {
            AccessibilityNodeInfo clickable = node;
            int hop = 0;
            while (clickable != null && !clickable.isClickable() && hop < 5) {
                clickable = clickable.getParent();
                hop++;
            }
            AccessibilityNodeInfo target = clickable;
            boolean useGesture = false;
            if (target == null || !target.isClickable() || !target.isEnabled()) {
                target = node;
                useGesture = true;
            }
            Rect r = new Rect();
            target.getBoundsInScreen(r);
            String label = "规则:" + (rule.type == Data.TYPE_ID ? "ID" : "文字");
            out.add(new Candidate(target, score, label, r.centerX(), r.centerY(), useGesture));
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            collectRule(node.getChild(i), out, depth + 1, rule);
        }
    }

    private void scheduleTap(final String pkg, final String label, final float xRatio, final float yRatio, int delayMs) {
        final long pkgAt = lastPkgAt;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                // only if still on same app window window
                if (!pkg.equals(lastPkg) || pkgAt != lastPkgAt) return;
                if (isUnsafePackage(pkg) || Data.isExcluded(SkipAdService.this, pkg)) return;
                if (tapRatio(xRatio, yRatio)) onSkipped(pkg, label);
            }
        }, delayMs);
    }

    private void scheduleNodeTap(final String pkg, final Candidate hit, int delayMs) {
        final long pkgAt = lastPkgAt;
        final float x = hit.x, y = hit.y;
        final String label = hit.label;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!pkg.equals(lastPkg) || pkgAt != lastPkgAt) return;
                if (isUnsafePackage(pkg) || Data.isExcluded(SkipAdService.this, pkg)) return;
                if (tapAt(x, y)) onSkipped(pkg, label);
            }
        }, delayMs);
    }

    private void onSkipped(String pkg, String label) {
        lastClick = System.currentTimeMillis();
        Data.recordSkip(this, pkg, label);
        showToast(label);
    }

    private boolean tapRatio(float xRatio, float yRatio) {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float x = dm.widthPixels * clamp01(xRatio / 100f);
        float y = dm.heightPixels * clamp01(yRatio / 100f);
        return tapAt(x, y);
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    private static float[] parsePoint(String v) {
        if (v == null) return null;
        String s = v.trim().replace("，", ",");
        String[] parts = s.split(",");
        if (parts.length != 2) return null;
        try {
            float x = Float.parseFloat(parts[0].trim());
            float y = Float.parseFloat(parts[1].trim());
            if (x < 0 || x > 100 || y < 0 || y > 100) return null;
            return new float[] {x, y};
        } catch (Exception e) {
            return null;
        }
    }

    /* ---------- 原有逻辑 ---------- */

    /** 跳过成功时短暂显示提示（默认文案可在「规则」页改）。 */
    private void showToast(String label) {
        if (!Data.toastEnabled(this)) return;
        String text = Data.toastText(this);
        if (text.contains("{app}")) {
            text = text.replace("{app}", label == null ? "" : label);
        }
        TipOverlay.show(this, text, 2500);
    }

    /**
     * 只精确排除「桌面 / 最近任务 / 系统设置 / 权限弹窗 / 安装包管理器 / 本应用」等危险界面。
     * 注意：不能用 com.android.* 前缀一刀切，否则会把
     * com.android.browser 这类系统自带但正常使用的应用也挡掉（开屏广告就跳不了）。
     */
    private boolean isUnsafePackage(String pkg) {
        if (TextUtils.isEmpty(pkg)) return true;
        if (pkg.equals(getPackageName())) return true;
        if (pkg.equals(launcherPackage())) return true;
        if (pkg.equals("com.android.systemui")
                || pkg.equals("com.android.launcher3")
                || pkg.equals("com.meizu.flyme.launcher")
                || pkg.equals("com.android.settings")
                || pkg.equals("com.meizu.settings")
                || pkg.equals("com.android.permissioncontroller")
                || pkg.equals("com.android.packageinstaller")
                // 魅族 / 系统任务代理：不是普通应用，避免在其中误点
                || pkg.equals("com.pryshedko.mtisland")
                || pkg.equals("com.flyme.ai.taskagent")) {
            return true;
        }
        return false;
    }

    private String launcherPackage() {
        if (launcherPkg.length() > 0) return launcherPkg;
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = getPackageManager().resolveActivity(home,
                    PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) {
                launcherPkg = ri.activityInfo.packageName;
            }
        } catch (Exception e) {
            launcherPkg = "";
        }
        return launcherPkg;
    }

    /**
     * 确认 pkg 存在可见的应用窗口。
     * 不要求 active/focused：开屏广告常以独立覆盖窗口出现，此时主窗口未必标记为焦点。
     * 过严会导致大量漏跳。危险界面已由 isUnsafePackage 排除，因此这里放宽是安全的。
     */
    private boolean isForegroundApp(String pkg) {
        List<AccessibilityWindowInfo> wins = getWindows();
        if (wins == null || wins.isEmpty()) return false;
        for (AccessibilityWindowInfo w : wins) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null) continue;
            CharSequence rp = root.getPackageName();
            if (rp != null && pkg.equals(rp.toString())) return true;
        }
        return false;
    }

    /** 在指定屏幕坐标模拟一次点击（用于非标准可点击控件）。 */
    private boolean tapAt(float x, float y) {
        try {
            Path path = new Path();
            path.moveTo(x, y);
            GestureDescription.Builder builder = new GestureDescription.Builder();
            builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 60));
            return dispatchGesture(builder.build(), null, null);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 在屏幕右上角常见“跳过”位置轻点一次（仅在显式开启区域兜底时调用）。 */
    private boolean blindClick() {
        try {
            DisplayMetrics dm = getResources().getDisplayMetrics();
            float w = dm.widthPixels, h = dm.heightPixels;
            float[][] pts = {
                    {0.88f, 0.075f}, {0.93f, 0.105f}, {0.80f, 0.075f},
                    {0.90f, 0.145f}, {0.84f, 0.115f}, {0.95f, 0.07f}
            };
            float[] p = pts[blindIndex % pts.length];
            blindIndex++;
            float x = w * p[0], y = h * p[1];

            Path path = new Path();
            path.moveTo(x, y);
            GestureDescription.Builder builder = new GestureDescription.Builder();
            builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 60));
            return dispatchGesture(builder.build(), null, null);
        } catch (Throwable t) {
            return false;
        }
    }

    private static final class Candidate {
        final AccessibilityNodeInfo node;
        final int score;
        final String label;
        final float x, y;
        final boolean gesture;

        Candidate(AccessibilityNodeInfo node, int score, String label,
                  float x, float y, boolean gesture) {
            this.node = node;
            this.score = score;
            this.label = label;
            this.x = x;
            this.y = y;
            this.gesture = gesture;
        }
    }

    private void collect(AccessibilityNodeInfo node, List<Candidate> out, int depth, List<String> keywords) {
        if (node == null || depth > 14 || out.size() >= 12) return;

        String text = readText(node);
        String id = node.getViewIdResourceName() == null
                ? "" : node.getViewIdResourceName().toLowerCase(Locale.US);
        int score = score(text, id, keywords);

        if (score > 0 && node.isEnabled() && node.isVisibleToUser()) {
            AccessibilityNodeInfo clickable = node;
            int hop = 0;
            while (clickable != null && !clickable.isClickable() && hop < 4) {
                clickable = clickable.getParent();
                hop++;
            }
            AccessibilityNodeInfo target = clickable;
            boolean useGesture = false;
            if (target == null || !target.isClickable() || !target.isEnabled()) {
                target = node;              // 自绘 / 非标准控件：直接用文字节点坐标点
                useGesture = true;
            }
            Rect r = new Rect();
            target.getBoundsInScreen(r);
            String label = text.length() > 0 ? text
                    : (id.contains("skip") ? "跳过按钮" : "关闭按钮");
            out.add(new Candidate(target, score, label, r.centerX(), r.centerY(), useGesture));
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            collect(node.getChild(i), out, depth + 1, keywords);
        }
    }

    private static String readText(AccessibilityNodeInfo n) {
        String t = n.getText() == null ? "" : n.getText().toString().trim();
        String d = n.getContentDescription() == null ? "" : n.getContentDescription().toString().trim();
        if (t.length() == 0) return d;
        if (d.length() > 0 && !d.equals(t)) return t + " " + d;
        return t;
    }

    private static int score(String text, String id, List<String> keywords) {
        if (text == null) text = "";
        String t = text.toLowerCase(Locale.US).trim();
        int s = 0;
        for (String kw : keywords) {
            if (kw == null || kw.length() == 0) continue;
            String k = kw.toLowerCase(Locale.US).trim();
            if (t.equals(k)) {
                s = Math.max(s, 100);
            } else if (t.length() <= 10 && t.contains(k)) {
                s = Math.max(s, 85);
            }
        }
        if (t.equals("关闭") || t.equals("×") || t.equals("x") || t.equals("✕")) s = Math.max(s, 75);
        if (t.matches("\\d+\\s*s")) s = Math.max(s, 70);

        if (id.contains("skip")) s += 15;
        // 自绘广告：无文字，但关闭按钮 resource-id 明确（如百度网盘 iv_close）
        // 这里必须精确，不能用宽泛的 "_close"，否则普通弹窗关闭按钮也可能被误点。
        if (id.endsWith("iv_close") || id.contains("close_ad") || id.contains("ad_close")
                || (id.contains("splash") && id.contains("close"))) {
            s = Math.max(s, 75);
        }
        if (t.length() > 14) s -= 60;
        return s;
    }
}
