package com.win11.skipads;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 本地设置、白名单、规则与跳过统计。不联网、不上传。 */
final class Data {
    private static final String PREF = "win11_skipads";

    static final String[] DEFAULT_KEYWORDS = {
            "跳过", "跳过广告", "skip", "Skip", "SKIP", "skip ad", "Skip Ad", "关闭广告"
    };

    static final int TYPE_TEXT = 0;
    static final int TYPE_ID = 1;
    static final int TYPE_POINT = 2;

    static final class Rule {
        int type = TYPE_TEXT;   // TYPE_TEXT / TYPE_ID / TYPE_POINT
        String value = "";      // 文本或 id 片段；POINT 时格式 "x,y"（百分比 0-100）
        int delayMs = 0;        // 命中后延迟点击
        boolean enabled = true;

        JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("type", type);
                o.put("value", value == null ? "" : value);
                o.put("delayMs", delayMs);
                o.put("enabled", enabled);
            } catch (Exception ignored) {}
            return o;
        }

        static Rule fromJson(JSONObject o) {
            Rule r = new Rule();
            if (o == null) return r;
            r.type = o.optInt("type", TYPE_TEXT);
            r.value = o.optString("value", "");
            r.delayMs = Math.max(0, Math.min(10000, o.optInt("delayMs", 0)));
            r.enabled = o.optBoolean("enabled", true);
            if (r.type < TYPE_TEXT || r.type > TYPE_POINT) r.type = TYPE_TEXT;
            return r;
        }

        String typeLabel() {
            switch (type) {
                case TYPE_ID: return "控件ID";
                case TYPE_POINT: return "坐标";
                default: return "文字";
            }
        }

        String display() {
            String v = value == null ? "" : value;
            String d = delayMs > 0 ? " · 延迟" + delayMs + "ms" : "";
            return "[" + typeLabel() + "] " + v + d + (enabled ? "" : "（停用）");
        }
    }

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
        if (s == null || s.isEmpty()) return new ArrayList<String>(Arrays.asList(DEFAULT_KEYWORDS));
        List<String> list = new ArrayList<String>(s);
        Collections.sort(list);
        return list;
    }

    static void setKeywords(Context c, List<String> list) {
        prefs(c).edit().putStringSet("keywords", new HashSet<String>(list)).apply();
    }

    static Set<String> excluded(Context c) {
        return new HashSet<String>(prefs(c).getStringSet("excluded", new HashSet<String>()));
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
     * 换用 v2 key 是为了让旧版本误开启的状态自动失效，避免升级后继续霸屏。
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

    /* ---------- 按应用规则 ---------- */

    private static final String KEY_APP_RULES = "app_rules_v1";

    private static JSONObject readRulesRoot(Context c) {
        String raw = prefs(c).getString(KEY_APP_RULES, "{}");
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void writeRulesRoot(Context c, JSONObject root) {
        prefs(c).edit().putString(KEY_APP_RULES, root == null ? "{}" : root.toString()).apply();
    }

    static List<Rule> rulesFor(String pkg, Context c) {
        List<Rule> out = new ArrayList<Rule>();
        if (pkg == null || pkg.length() == 0) return out;
        JSONObject root = readRulesRoot(c);
        JSONArray arr = root.optJSONArray(pkg);
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            Rule r = Rule.fromJson(o);
            if (r.value != null && r.value.trim().length() > 0) out.add(r);
        }
        return out;
    }

    static void setRulesFor(String pkg, List<Rule> rules, Context c) {
        if (pkg == null || pkg.length() == 0) return;
        JSONObject root = readRulesRoot(c);
        try {
            if (rules == null || rules.isEmpty()) {
                root.remove(pkg);
            } else {
                JSONArray arr = new JSONArray();
                for (Rule r : rules) {
                    if (r == null || r.value == null || r.value.trim().length() == 0) continue;
                    arr.put(r.toJson());
                }
                if (arr.length() == 0) root.remove(pkg);
                else root.put(pkg, arr);
            }
        } catch (Exception ignored) {}
        writeRulesRoot(c, root);
    }

    static void addRule(String pkg, Rule rule, Context c) {
        List<Rule> list = rulesFor(pkg, c);
        list.add(rule);
        setRulesFor(pkg, list, c);
    }

    static int ruleCount(String pkg, Context c) {
        return rulesFor(pkg, c).size();
    }

    static List<String> packagesWithRules(Context c) {
        JSONObject root = readRulesRoot(c);
        List<String> out = new ArrayList<String>();
        for (Iterator<String> it = root.keys(); it.hasNext();) {
            String k = it.next();
            JSONArray arr = root.optJSONArray(k);
            if (arr != null && arr.length() > 0) out.add(k);
        }
        Collections.sort(out);
        return out;
    }

    static String exportRulesJson(Context c) {
        JSONObject root = new JSONObject();
        try {
            root.put("version", 1);
            root.put("exportedAt", System.currentTimeMillis());
            root.put("rules", readRulesRoot(c));
            // also include global keywords for convenience
            JSONArray kws = new JSONArray();
            for (String k : keywords(c)) kws.put(k);
            root.put("keywords", kws);
        } catch (Exception ignored) {}
        return root.toString();
    }

    static int importRulesJson(Context c, String json, boolean replace) {
        if (json == null) return 0;
        try {
            JSONObject obj = new JSONObject(json);
            JSONObject incoming = obj.optJSONObject("rules");
            if (incoming == null) {
                // maybe the file is the raw rules map itself
                if (obj.has("version") || obj.has("keywords")) incoming = new JSONObject();
                else incoming = obj;
            }
            JSONObject root = replace ? new JSONObject() : readRulesRoot(c);
            int count = 0;
            for (Iterator<String> it = incoming.keys(); it.hasNext();) {
                String pkg = it.next();
                JSONArray arr = incoming.optJSONArray(pkg);
                if (arr == null || pkg == null || pkg.trim().length() == 0) continue;
                JSONArray clean = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    Rule r = Rule.fromJson(o);
                    if (r.value == null || r.value.trim().length() == 0) continue;
                    clean.put(r.toJson());
                    count++;
                }
                if (clean.length() > 0) root.put(pkg, clean);
            }
            writeRulesRoot(c, root);

            // optional: merge keywords if present
            JSONArray kws = obj.optJSONArray("keywords");
            if (kws != null && kws.length() > 0) {
                List<String> list = replace ? new ArrayList<String>() : keywords(c);
                for (int i = 0; i < kws.length(); i++) {
                    String k = kws.optString(i, "").trim();
                    if (k.length() > 0 && !list.contains(k)) list.add(k);
                }
                if (!list.isEmpty()) setKeywords(c, list);
            }
            return count;
        } catch (Exception e) {
            return -1;
        }
    }

    /* ---------- 统计 ---------- */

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
        List<Record> list = new ArrayList<Record>();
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
