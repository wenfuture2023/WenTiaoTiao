package com.win11.skipads;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 本地设置、白名单与跳过统计。不联网、不上传。 */
final class Data {
    private static final String PREF = "win11_skipads";

    static final String[] DEFAULT_KEYWORDS = {
            "跳过", "跳过广告", "skip", "Skip", "SKIP", "skip ad", "Skip Ad", "关闭广告"
    };

    private Data() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    static final int THEME_DARK = 0, THEME_LIGHT = 1, THEME_SYSTEM = 2;

    static int themeMode(Context c) { return prefs(c).getInt("theme", THEME_DARK); }
    static void setThemeMode(Context c, int m) { prefs(c).edit().putInt("theme", m).apply(); }

    static int accent(Context c) { return prefs(c).getInt("accent", 0xFF0078D4); }
    static void setAccent(Context c, int a) { prefs(c).edit().putInt("accent", a).apply(); }

    /** 用户自定义关键词；未设置时返回内置默认列表。 */
    static List<String> keywords(Context c) {
        Set<String> s = prefs(c).getStringSet("keywords", null);
        if (s == null || s.isEmpty()) return new ArrayList<>(Arrays.asList(DEFAULT_KEYWORDS));
        List<String> list = new ArrayList<>(s);
        Collections.sort(list);
        return list;
    }

    static void setKeywords(Context c, List<String> list) {
        prefs(c).edit().putStringSet("keywords", new HashSet<>(list)).apply();
    }

    static Set<String> excluded(Context c) {
        return new HashSet<>(prefs(c).getStringSet("excluded", new HashSet<String>()));
    }

    static boolean isExcluded(Context c, String pkg) {
        return pkg != null && excluded(c).contains(pkg);
    }

    static void toggleExcluded(Context c, String pkg) {
        if (pkg == null || pkg.length() == 0) return;
        Set<String> s = excluded(c);
        if (!s.remove(pkg)) s.add(pkg);
        prefs(c).edit().putStringSet("excluded", s).apply();
    }

    static int throttleMs(Context c) { return prefs(c).getInt("throttle", 400); }
    static void setThrottleMs(Context c, int ms) { prefs(c).edit().putInt("throttle", ms).apply(); }

    /**
     * 激进模式（区域兜底）：默认关闭。
     * 换用新 key 是为了让旧版本误开启的状态自动失效，避免升级后继续霸屏。
     */
    private static final String KEY_AGGRESSIVE_V2 = "region_fallback_v2";
    static boolean aggressive(Context c) { return prefs(c).getBoolean(KEY_AGGRESSIVE_V2, false); }
    static void setAggressive(Context c, boolean on) { prefs(c).edit().putBoolean(KEY_AGGRESSIVE_V2, on).apply(); }

    /** 跳过成功时的屏幕提示。 */
    static boolean toastEnabled(Context c) { return prefs(c).getBoolean("toast_enabled", true); }
    static void setToastEnabled(Context c, boolean on) { prefs(c).edit().putBoolean("toast_enabled", on).apply(); }

    static String toastText(Context c) {
        String s = prefs(c).getString("toast_text", "大吉大利");
        return (s == null || s.length() == 0) ? "大吉大利" : s;
    }
    static void setToastText(Context c, String s) { prefs(c).edit().putString("toast_text", s).apply(); }

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
    }

    static int totalSkips(Context c) { return prefs(c).getInt("total", 0); }
    static int todaySkips(Context c) { return prefs(c).getInt("day_" + today(), 0); }

    private static final int MAX_HISTORY = 5000;

    static final class Record {
        String pkg;
        String label;   // 命中的关键词/按钮
        String app;     // 应用名称
        long time;
    }

    /** 取应用名；失败时退回包名。 */
    static String appLabel(Context c, String pkg) {
        if (pkg == null || pkg.length() == 0) return "";
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence n = pm.getApplicationLabel(ai);
            return n == null ? pkg : n.toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s.replace('|', '/').replace('\n', ' ');
    }

    static void recordSkip(Context c, String pkg, String label) {
        SharedPreferences.Editor e = prefs(c).edit();
        e.putInt("total", totalSkips(c) + 1);
        e.putInt("day_" + today(), todaySkips(c) + 1);

        List<Record> list = history(c);
        Record r = new Record();
        r.pkg = safe(pkg);
        r.label = safe(label == null || label.length() == 0 ? r.pkg : label);
        r.app = safe(appLabel(c, r.pkg));
        r.time = System.currentTimeMillis();
        list.add(0, r);
        while (list.size() > MAX_HISTORY) list.remove(list.size() - 1);

        StringBuilder sb = new StringBuilder();
        for (Record x : list) {
            sb.append(x.pkg).append('|').append(x.label).append('|')
                    .append(x.time).append('|').append(x.app).append('\n');
        }
        e.putString("history", sb.toString());
        e.apply();
    }

    static List<Record> history(Context c) {
        List<Record> list = new ArrayList<>();
        String raw = prefs(c).getString("history", "");
        String[] lines = raw.split("\n");
        for (String line : lines) {
            String[] parts = line.split("\\|", -1);
            if (parts.length < 3) continue;
            try {
                Record r = new Record();
                r.pkg = parts[0];
                r.label = parts[1];
                r.time = Long.parseLong(parts[2]);
                r.app = parts.length > 3 ? parts[3] : "";
                if (r.app.length() == 0) r.app = appLabel(c, r.pkg);
                list.add(r);
            } catch (Exception ignored) {
            }
        }
        return list;
    }

    static void clearStats(Context c) {
        SharedPreferences.Editor e = prefs(c).edit();
        e.remove("total").remove("history");
        for (String k : prefs(c).getAll().keySet()) {
            if (k.startsWith("day_")) e.remove(k);
        }
        e.apply();
    }
}
