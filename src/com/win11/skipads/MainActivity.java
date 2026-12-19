package com.win11.skipads;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int P_HOME = 0, P_RULES = 1, P_HISTORY = 2,
            P_EXCLUDE = 3, P_APPS = 4, P_ABOUT = 5, PAGE_COUNT = 6;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private MicaDrawable mica;
    private FrameLayout contentArea;
    private LinearLayout navRail;
    private final LinearLayout[] navItems = new LinearLayout[PAGE_COUNT];
    private final Icons.IconView[] navIcons = new Icons.IconView[PAGE_COUNT];
    private final TextView[] navLabels = new TextView[PAGE_COUNT];
    private LinearLayout excludeList;
    private int currentPage = P_HOME;
    private boolean accentDark = true;

    @Override protected void onCreate(Bundle saved) {
        boolean systemNight = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_NO;
        int theme = Data.themeMode(this);
        boolean light = theme == Data.THEME_LIGHT || (theme == Data.THEME_SYSTEM && !systemNight);
        setTheme(light ? R.style.Win11Theme_Light : R.style.Win11Theme);
        super.onCreate(saved);
        accentDark = !light;
        Ui.ctx = this;
        applyColors();

        mica = new MicaDrawable();
        Window w = getWindow();
        w.setBackgroundDrawable(mica);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);

        buildUi();
        showPage(P_HOME);
    }

    @Override protected void onResume() {
        super.onResume();
        showPage(currentPage);
    }

    private void applyColors() {
        if (accentDark) {
            Ui.BG = 0xFF202124; Ui.BG2 = 0xFF282A31; Ui.CARD = 0xFF2B2B30;
            Ui.CARD2 = 0xFF313137; Ui.STROKE = 0xFF414149; Ui.TEXT = 0xFFFFFFFF;
            Ui.TEXT2 = 0xFFB8B8C0;
        } else {
            Ui.BG = 0xFFF3F3F3; Ui.BG2 = 0xFFEAEAF0; Ui.CARD = 0xFFFFFFFF;
            Ui.CARD2 = 0xFFF9F9FB; Ui.STROKE = 0xFFDFDFE6; Ui.TEXT = 0xFF1B1B1B;
            Ui.TEXT2 = 0xFF666672;
        }
        Ui.ACCENT = Data.accent(this);
        if (mica != null) mica.refresh(Ui.BG, Ui.BG2, Ui.ACCENT);
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        setContentView(root);

        LinearLayout outer = Ui.col(this);
        outer.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(outer);

        LinearLayout header = Ui.row(this, Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 12));
        header.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 78)));
        LinearLayout titleBox = Ui.col(this);
        titleBox.addView(Ui.text(this, "广告跳过", 18, Ui.TEXT, true));
        titleBox.addView(Ui.space(0, Ui.dp(this, 2)));
        titleBox.addView(Ui.text(this, "Windows 11 风格 · 全局自动跳过", 10.5f, Ui.TEXT2, false));
        header.addView(titleBox);
        View sp = Ui.space(0, 0);
        sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        header.addView(sp);
        TextView badge = Ui.button(this, "无需 Root", Ui.CARD2, Ui.ACCENT, 9);
        header.addView(badge);
        outer.addView(header);

        LinearLayout body = Ui.row(this, Gravity.TOP);
        body.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        navRail = Ui.col(this);
        navRail.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 18), Ui.STROKE, 1));
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                Ui.dp(this, 76), LinearLayout.LayoutParams.MATCH_PARENT);
        navLp.setMargins(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 10));
        navRail.setLayoutParams(navLp);
        navRail.setPadding(Ui.dp(this, 5), Ui.dp(this, 8), Ui.dp(this, 5), Ui.dp(this, 8));

        String[] names = {"首页", "规则", "记录", "白名单", "应用", "关于"};
        int[] icons = {Icons.PLAY, Icons.SETTINGS, Icons.LIST, Icons.CHECK, Icons.APPS, Icons.INFO};
        for (int i = 0; i < PAGE_COUNT; i++) {
            final int page = i;
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            item.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            navIcons[i] = new Icons.IconView(this, icons[i], Ui.TEXT2, 21);
            navLabels[i] = Ui.text(this, names[i], 10.5f, Ui.TEXT2, false);
            navLabels[i].setGravity(Gravity.CENTER);
            item.addView(navIcons[i]);
            item.addView(Ui.space(0, Ui.dp(this, 3)));
            item.addView(navLabels[i]);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showPage(page); }
            });
            navItems[i] = item;
            navRail.addView(item);
        }
        body.addView(navRail);

        contentArea = new FrameLayout(this);
        contentArea.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        body.addView(contentArea);
        outer.addView(body);
    }

    private void showPage(int page) {
        currentPage = page;
        for (int i = 0; i < PAGE_COUNT; i++) {
            boolean on = i == page;
            navItems[i].setBackground(Ui.round(on ? Ui.CARD2 : Color.TRANSPARENT,
                    Ui.dp(this, 12), 0, 0));
            navIcons[i].setTint(on ? Ui.ACCENT : Ui.TEXT2);
            navLabels[i].setTextColor(on ? Ui.ACCENT : Ui.TEXT2);
        }
        contentArea.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout box = pageBox();
        switch (page) {
            case P_HOME: buildHome(box); break;
            case P_RULES: buildRules(box, sv); break;
            case P_HISTORY: buildHistory(box); break;
            case P_EXCLUDE: buildExclude(box); break;
            case P_APPS: buildAppRules(box); break;
            default: buildAbout(box); break;
        }
        sv.addView(box);
        contentArea.addView(sv);
    }

    private LinearLayout pageBox() {
        LinearLayout box = Ui.col(this);
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 24));
        return box;
    }

    /* ---------- 首页 ---------- */

    private void buildHome(LinearLayout box) {
        box.addView(sectionTitle("服务状态"));

        boolean enabled = isServiceEnabled();
        LinearLayout card = Ui.card(this, Ui.CARD, 14);
        card.addView(Ui.text(this, "无障碍服务", 15, Ui.TEXT, true));
        card.addView(Ui.space(0, Ui.dp(this, 8)));
        TextView st = Ui.text(this,
                enabled ? "● 已开启 · 正在自动跳过开屏广告" : "● 未开启 · 需要手动授权一次",
                12, enabled ? 0xFF4CAF50 : Ui.TEXT2, false);
        card.addView(st);
        card.addView(Ui.space(0, Ui.dp(this, 10)));
        TextView btn = Ui.button(this, enabled ? "前往系统设置" : "开启服务",
                Ui.ACCENT, 0xFFFFFFFF, 9);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                toast("请在列表中开启「广告跳过」");
            }
        });
        card.addView(btn);
        box.addView(card);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("跳过统计"));
        LinearLayout stats = Ui.card(this, Ui.CARD, 14);
        LinearLayout row = Ui.row(this, Gravity.CENTER_VERTICAL);
        LinearLayout a = Ui.col(this);
        a.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        a.addView(Ui.text(this, String.valueOf(Data.totalSkips(this)), 26, Ui.ACCENT, true));
        a.addView(Ui.text(this, "累计跳过", 11, Ui.TEXT2, false));
        LinearLayout b = Ui.col(this);
        b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        b.addView(Ui.text(this, String.valueOf(Data.todaySkips(this)), 26, Ui.TEXT, true));
        b.addView(Ui.text(this, "今日跳过", 11, Ui.TEXT2, false));
        row.addView(a);
        row.addView(b);
        stats.addView(row);
        box.addView(stats);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("最近跳过"));
        List<Data.Record> history = Data.history(this);
        LinearLayout recent = Ui.card(this, Ui.CARD, 14);
        if (history.isEmpty()) {
            recent.addView(Ui.text(this, "暂无记录。开启服务后，跳过广告会自动记在这里。",
                    11.5f, Ui.TEXT2, false));
        } else {
            int n = Math.min(8, history.size());
            SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
            for (int i = 0; i < n; i++) {
                Data.Record r = history.get(i);
                LinearLayout line = Ui.row(this, Gravity.CENTER_VERTICAL);
                TextView name = Ui.text(this,
                        (r.app == null || r.app.length() == 0 ? r.pkg : r.app) + " · " + r.label,
                        12, Ui.TEXT, false);
                name.setLayoutParams(new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                line.addView(name);
                line.addView(Ui.text(this, fmt.format(new Date(r.time)), 10.5f, Ui.TEXT2, false));
                recent.addView(line);
                if (i < n - 1) recent.addView(Ui.space(0, Ui.dp(this, 7)));
            }
        }
        recent.addView(Ui.space(0, Ui.dp(this, 9)));
        TextView more = Ui.text(this, "查看全部记录（按天统计） →", 11, Ui.ACCENT, false);
        more.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPage(P_HISTORY); }
        });
        recent.addView(more);
        box.addView(recent);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        LinearLayout tip = Ui.card(this, Ui.CARD2, 14);
        tip.addView(Ui.text(this, "工作原理", 13, Ui.ACCENT, true));
        tip.addView(Ui.space(0, Ui.dp(this, 6)));
        TextView t = Ui.text(this,
                "检测到“跳过 / skip / 关闭广告”文字或明确的关闭按钮（包括无文字的自绘广告）时自动点击。支持按应用自定义规则（文字/控件ID/坐标）。仅在应用启动后短时间内生效；白名单应用不处理。全部在本地运行，不联网、不上传。",
                11, Ui.TEXT2, false);
        t.setSingleLine(false);
        t.setMaxLines(8);
        tip.addView(t);
        box.addView(tip);
    }

    /* ---------- 记录 ---------- */

    private void buildHistory(final LinearLayout box) {
        box.addView(sectionTitle("跳过记录"));
        final List<Data.Record> all = Data.history(this);

        LinearLayout summary = Ui.card(this, Ui.CARD, 14);
        summary.addView(Ui.text(this,
                "今日 " + Data.todaySkips(this) + " 次 · 累计 " + Data.totalSkips(this) + " 次",
                14, Ui.ACCENT, true));
        summary.addView(Ui.space(0, Ui.dp(this, 5)));
        summary.addView(Ui.text(this,
                "每条记录含时间、应用和命中的按钮；按天分组，往下翻可继续加载。",
                10.5f, Ui.TEXT2, false));
        box.addView(summary);
        box.addView(Ui.space(0, Ui.dp(this, 12)));

        if (all.isEmpty()) {
            LinearLayout empty = Ui.card(this, Ui.CARD2, 14);
            empty.addView(Ui.text(this,
                    "还没有记录。服务跳过后会自动记在这里，最多保存 5000 条。",
                    11.5f, Ui.TEXT2, false));
            box.addView(empty);
            return;
        }

        final SimpleDateFormat dayFmt = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        final SimpleDateFormat headFmt = new SimpleDateFormat("M月d日 EEEE", Locale.getDefault());
        final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        final Map<String, Integer> dayCounts = new HashMap<String, Integer>();
        for (Data.Record r : all) {
            String d = dayFmt.format(new Date(r.time));
            Integer n = dayCounts.get(d);
            dayCounts.put(d, n == null ? 1 : n + 1);
        }

        final LinearLayout list = Ui.col(this);
        box.addView(list);
        final int[] shown = {0};
        final String[] lastDay = {""};
        final TextView[] moreRef = new TextView[1];
        final int batch = 80;

        final View.OnClickListener[] loadMoreRef = new View.OnClickListener[1];
        loadMoreRef[0] = new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (moreRef[0] != null) list.removeView(moreRef[0]);
                int end = Math.min(shown[0] + batch, all.size());
                for (int i = shown[0]; i < end; i++) {
                    Data.Record r = all.get(i);
                    String day = dayFmt.format(new Date(r.time));
                    if (!day.equals(lastDay[0])) {
                        TextView head = Ui.text(MainActivity.this,
                                headFmt.format(new Date(r.time)) + " · "
                                        + dayCounts.get(day) + " 次",
                                12.5f, Ui.ACCENT, true);
                        list.addView(head);
                        list.addView(Ui.space(0, Ui.dp(MainActivity.this, 5)));
                        lastDay[0] = day;
                    }
                    LinearLayout line = Ui.row(MainActivity.this, Gravity.CENTER_VERTICAL);
                    TextView time = Ui.text(MainActivity.this,
                            timeFmt.format(new Date(r.time)), 10.5f, Ui.TEXT2, false);
                    time.setMinWidth(Ui.dp(MainActivity.this, 60));
                    line.addView(time);
                    String who = (r.app == null || r.app.length() == 0) ? r.pkg : r.app;
                    TextView what = Ui.text(MainActivity.this, who + " · " + r.label,
                            12, Ui.TEXT, false);
                    what.setLayoutParams(new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    line.addView(what);
                    list.addView(line);
                    list.addView(Ui.space(0, Ui.dp(MainActivity.this, 6)));
                }
                shown[0] = end;
                if (shown[0] < all.size()) {
                    TextView more = Ui.button(MainActivity.this,
                            "加载更多（还有 " + (all.size() - shown[0]) + " 条）",
                            Ui.CARD2, Ui.ACCENT, 9);
                    moreRef[0] = more;
                    more.setOnClickListener(loadMoreRef[0]);
                    list.addView(more);
                }
            }
        };
        loadMoreRef[0].onClick(null);
    }

    /* ---------- 规则 ---------- */

    private void buildRules(final LinearLayout box, final ScrollView sv) {
        box.addView(sectionTitle("跳过关键词"));

        final LinearLayout kwCard = Ui.card(this, Ui.CARD, 14);
        kwCard.addView(Ui.text(this, "命中以下文字的可点击控件会被自动跳过", 11.5f, Ui.TEXT2, false));
        kwCard.addView(Ui.space(0, Ui.dp(this, 10)));

        LinearLayout inputRow = Ui.row(this, Gravity.CENTER_VERTICAL);
        final EditText kwInput = new EditText(this);
        kwInput.setHint("输入关键词，如：跳过广告");
        kwInput.setTextColor(Ui.TEXT);
        kwInput.setHintTextColor(Ui.TEXT2);
        kwInput.setTextSize(13);
        kwInput.setSingleLine(true);
        kwInput.setBackground(Ui.round(Ui.CARD2, Ui.dp(this, 8), Ui.STROKE, 1));
        kwInput.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        kwInput.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        inputRow.addView(kwInput);
        inputRow.addView(Ui.space(Ui.dp(this, 8), 0));
        TextView add = Ui.button(this, "添加", Ui.ACCENT, 0xFFFFFFFF, 8);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String s = kwInput.getText().toString().trim();
                if (s.length() == 0) { toast("请输入关键词"); return; }
                List<String> list = Data.keywords(MainActivity.this);
                if (list.contains(s)) { toast("关键词已存在"); return; }
                list.add(s);
                Data.setKeywords(MainActivity.this, list);
                showPage(P_RULES);
            }
        });
        inputRow.addView(add);
        kwCard.addView(inputRow);
        kwCard.addView(Ui.space(0, Ui.dp(this, 12)));

        List<String> keywords = Data.keywords(this);
        for (final String kw : keywords) {
            LinearLine line = new LinearLine(this, kw);
            TextView del = Ui.button(this, "删除", Ui.CARD2, Ui.TEXT2, 7);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    List<String> list = Data.keywords(MainActivity.this);
                    list.remove(kw);
                    Data.setKeywords(MainActivity.this, list);
                    showPage(P_RULES);
                }
            });
            line.addView(del);
            kwCard.addView(line);
            kwCard.addView(Ui.space(0, Ui.dp(this, 6)));
        }
        TextView reset = Ui.text(this, "恢复默认关键词", 11.5f, Ui.ACCENT, false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Data.prefs(MainActivity.this).edit().remove("keywords").apply();
                showPage(P_RULES);
                toast("已恢复默认关键词");
            }
        });
        kwCard.addView(Ui.space(0, Ui.dp(this, 6)));
        kwCard.addView(reset);
        box.addView(kwCard);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("点击节流"));
        LinearLayout thCard = Ui.card(this, Ui.CARD, 14);
        thCard.addView(Ui.text(this, "两次自动点击之间的最小间隔（毫秒）", 11.5f, Ui.TEXT2, false));
        thCard.addView(Ui.space(0, Ui.dp(this, 10)));
        LinearLayout thRow = Ui.row(this, Gravity.CENTER_VERTICAL);
        final EditText thInput = new EditText(this);
        thInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        thInput.setText(String.valueOf(Data.throttleMs(this)));
        thInput.setTextColor(Ui.TEXT);
        thInput.setTextSize(13);
        thInput.setBackground(Ui.round(Ui.CARD2, Ui.dp(this, 8), Ui.STROKE, 1));
        thInput.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        thInput.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        thRow.addView(thInput);
        thRow.addView(Ui.space(Ui.dp(this, 8), 0));
        TextView save = Ui.button(this, "保存", Ui.ACCENT, 0xFFFFFFFF, 8);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    int ms = Integer.parseInt(thInput.getText().toString().trim());
                    if (ms < 100) ms = 100;
                    if (ms > 5000) ms = 5000;
                    Data.setThrottleMs(MainActivity.this, ms);
                    toast("已保存：" + ms + " ms");
                } catch (Exception e) {
                    toast("请输入有效数字");
                }
            }
        });
        thRow.addView(save);
        thCard.addView(thRow);
        box.addView(thCard);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("兼容模式"));
        LinearLayout agCard = Ui.card(this, Ui.CARD, 14);
        final boolean agOn = Data.aggressive(this);
        TextView agBtn = Ui.button(this,
                agOn ? "区域兜底：已开启" : "区域兜底：已关闭",
                agOn ? Ui.ACCENT : Ui.CARD2,
                agOn ? 0xFFFFFFFF : Ui.TEXT, 9);
        agBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = !Data.aggressive(MainActivity.this);
                Data.setAggressive(MainActivity.this, on);
                showPage(P_RULES);
                toast(on ? "已开启：自绘广告也能尝试跳过" : "已关闭：仅按文字识别");
            }
        });
        agCard.addView(agBtn);
        agCard.addView(Ui.space(0, Ui.dp(this, 8)));
        TextView agTip = Ui.text(this,
                "开启后，文字识别失败时会在启动初期点击屏幕右上角，覆盖自绘 / Flutter 广告。若误触正常按钮，请关闭此模式或把该应用加入白名单。",
                10.5f, Ui.TEXT2, false);
        agTip.setSingleLine(false);
        agTip.setMaxLines(5);
        agCard.addView(agTip);
        box.addView(agCard);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("跳过提示"));
        LinearLayout toastCard = Ui.card(this, Ui.CARD, 14);
        final boolean toastOn = Data.toastEnabled(this);
        TextView toastBtn = Ui.button(this,
                toastOn ? "提示：已开启" : "提示：已关闭",
                toastOn ? Ui.ACCENT : Ui.CARD2,
                toastOn ? 0xFFFFFFFF : Ui.TEXT, 9);
        toastBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = !Data.toastEnabled(MainActivity.this);
                Data.setToastEnabled(MainActivity.this, on);
                showPage(P_RULES);
            }
        });
        toastCard.addView(toastBtn);
        toastCard.addView(Ui.space(0, Ui.dp(this, 8)));

        boolean overlayOn = android.provider.Settings.canDrawOverlays(this);
        TextView permBtn = Ui.button(this,
                overlayOn ? "悬浮提示权限：已开启" : "悬浮提示权限：未开启（点此授权）",
                overlayOn ? Ui.CARD2 : Ui.ACCENT,
                overlayOn ? Ui.TEXT : 0xFFFFFFFF, 8);
        permBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!android.provider.Settings.canDrawOverlays(MainActivity.this)) {
                    try {
                        startActivity(new Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Exception e) { toast("无法打开授权页"); }
                } else {
                    toast("悬浮提示权限已开启");
                }
            }
        });
        toastCard.addView(permBtn);
        toastCard.addView(Ui.space(0, Ui.dp(this, 10)));
        toastCard.addView(Ui.text(this, "提示文案（用 {app} 代表应用名）", 11, Ui.TEXT2, false));
        toastCard.addView(Ui.space(0, Ui.dp(this, 6)));

        LinearLayout toastRow = Ui.row(this, Gravity.CENTER_VERTICAL);
        final EditText toastInput = new EditText(this);
        toastInput.setText(Data.toastText(this));
        toastInput.setTextColor(Ui.TEXT);
        toastInput.setTextSize(13);
        toastInput.setSingleLine(true);
        toastInput.setBackground(Ui.round(Ui.CARD2, Ui.dp(this, 8), Ui.STROKE, 1));
        toastInput.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        toastInput.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        toastRow.addView(toastInput);
        toastRow.addView(Ui.space(Ui.dp(this, 8), 0));
        TextView saveToast = Ui.button(this, "保存", Ui.ACCENT, 0xFFFFFFFF, 8);
        saveToast.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String s = toastInput.getText().toString().trim();
                if (s.length() == 0) s = "大吉大利";
                Data.setToastText(MainActivity.this, s);
                toastInput.setText(s);
                toast("提示已保存：" + s);
            }
        });
        toastRow.addView(saveToast);
        toastCard.addView(toastRow);
        toastCard.addView(Ui.space(0, Ui.dp(this, 8)));
        TextView testBtn = Ui.button(this, "测试提示", Ui.CARD2, Ui.ACCENT, 8);
        testBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                TipOverlay.show(MainActivity.this, Data.toastText(MainActivity.this), 3000);
                toast("已显示测试提示（3 秒）");
            }
        });
        toastCard.addView(testBtn);
        box.addView(toastCard);
    }

    /* ---------- 白名单 ---------- */

    private void buildExclude(final LinearLayout box) {
        box.addView(sectionTitle("白名单应用"));
        LinearLayout hint = Ui.card(this, Ui.CARD2, 14);
        TextView h = Ui.text(this, "勾选的应用不会被自动跳过广告。适合保留某些 App 的正常“关闭/跳过”交互。",
                11, Ui.TEXT2, false);
        h.setSingleLine(false);
        h.setMaxLines(4);
        hint.addView(h);
        box.addView(hint);
        box.addView(Ui.space(0, Ui.dp(this, 12)));

        EditText search = new EditText(this);
        search.setHint("搜索应用名称或包名");
        search.setTextColor(Ui.TEXT);
        search.setHintTextColor(Ui.TEXT2);
        search.setTextSize(13);
        search.setSingleLine(true);
        search.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 9), Ui.STROKE, 1));
        search.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        search.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                loadExcludedList(s.toString().trim());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        box.addView(search);
        box.addView(Ui.space(0, Ui.dp(this, 10)));

        excludeList = Ui.card(this, Ui.CARD, 14);
        box.addView(excludeList);
        loadExcludedList("");
    }

    /* ---------- 按应用规则（借鉴李跳跳“按应用设置”思路） ---------- */

    private void buildAppRules(final LinearLayout box) {
        box.addView(sectionTitle("按应用规则"));
        LinearLayout hint = Ui.card(this, Ui.CARD2, 14);
        TextView h = Ui.text(this,
                "给某个应用单独加规则：匹配文字 / 控件ID / 坐标点（百分比）。规则优先于全局关键词。适合自绘“跳过”按钮识别不到的情况。数据只保存在本机，可导出/导入 JSON。",
                11, Ui.TEXT2, false);
        h.setSingleLine(false);
        h.setMaxLines(6);
        hint.addView(h);
        box.addView(hint);
        box.addView(Ui.space(0, Ui.dp(this, 12)));

        LinearLayout actions = Ui.card(this, Ui.CARD, 14);
        TextView addBtn = Ui.button(this, "添加应用规则", Ui.ACCENT, 0xFFFFFFFF, 9);
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAppPickerForRule(); }
        });
        actions.addView(addBtn);
        actions.addView(Ui.space(0, Ui.dp(this, 8)));

        LinearLayout row = Ui.row(this, Gravity.CENTER_VERTICAL);
        TextView exportBtn = Ui.button(this, "导出规则", Ui.CARD2, Ui.TEXT, 8);
        exportBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        exportBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exportRules(); }
        });
        row.addView(exportBtn);
        row.addView(Ui.space(Ui.dp(this, 8), 0));
        TextView importBtn = Ui.button(this, "导入规则", Ui.CARD2, Ui.TEXT, 8);
        importBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        importBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showImportDialog(); }
        });
        row.addView(importBtn);
        actions.addView(row);
        box.addView(actions);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("已配置的应用"));
        final LinearLayout list = Ui.card(this, Ui.CARD, 14);
        box.addView(list);

        final List<String> pkgs = Data.packagesWithRules(this);
        if (pkgs.isEmpty()) {
            list.addView(Ui.text(this, "还没有按应用规则。点“添加应用规则”开始。", 11.5f, Ui.TEXT2, false));
            return;
        }
        for (int i = 0; i < pkgs.size(); i++) {
            final String pkg = pkgs.get(i);
            final int count = Data.ruleCount(pkg, this);
            LinearLayout line = Ui.row(this, Gravity.CENTER_VERTICAL);
            LinearLayout left = Ui.col(this);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            left.addView(Ui.text(this, Data.appLabel(this, pkg), 13, Ui.TEXT, false));
            left.addView(Ui.text(this, pkg + " · " + count + " 条规则", 10.5f, Ui.TEXT2, false));
            line.addView(left);
            TextView edit = Ui.button(this, "编辑", Ui.CARD2, Ui.ACCENT, 7);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showRuleEditor(pkg); }
            });
            line.addView(edit);
            list.addView(line);
            if (i < pkgs.size() - 1) list.addView(Ui.space(0, Ui.dp(this, 10)));
        }
    }

    private void showAppPickerForRule() {
        final EditText input = new EditText(this);
        input.setHint("输入应用包名（如 com.xxx.app）");
        input.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("添加应用规则")
                .setMessage("先输入目标应用包名。也可以在白名单页查看包名。")
                .setView(input)
                .setPositiveButton("下一步", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String pkg = input.getText().toString().trim();
                        if (pkg.length() == 0) { toast("包名不能为空"); return; }
                        showRuleEditor(pkg);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showRuleEditor(final String pkg) {
        final List<Data.Rule> rules = Data.rulesFor(pkg, this);
        LinearLayout root = Ui.col(this);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 6));
        root.addView(Ui.text(this, Data.appLabel(this, pkg), 14, Ui.TEXT, true));
        root.addView(Ui.text(this, pkg, 10.5f, Ui.TEXT2, false));
        root.addView(Ui.space(0, Ui.dp(this, 10)));

        final LinearLayout list = Ui.col(this);
        root.addView(list);

        final Runnable[] rerender = new Runnable[1];
        rerender[0] = new Runnable() {
            @Override public void run() {
                list.removeAllViews();
                if (rules.isEmpty()) {
                    list.addView(Ui.text(MainActivity.this, "暂无规则。可添加：文字 / 控件ID / 坐标(百分比)。", 11.5f, Ui.TEXT2, false));
                } else {
                    for (int i = 0; i < rules.size(); i++) {
                        final int idx = i;
                        final Data.Rule r = rules.get(i);
                        LinearLayout line = Ui.row(MainActivity.this, Gravity.CENTER_VERTICAL);
                        TextView t = Ui.text(MainActivity.this, r.display(), 11.5f, r.enabled ? Ui.TEXT : Ui.TEXT2, false);
                        t.setSingleLine(false);
                        t.setMaxLines(3);
                        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                        line.addView(t);
                        TextView toggle = Ui.button(MainActivity.this, r.enabled ? "停用" : "启用", Ui.CARD2, Ui.ACCENT, 7);
                        toggle.setOnClickListener(new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                r.enabled = !r.enabled;
                                Data.setRulesFor(pkg, rules, MainActivity.this);
                                rerender[0].run();
                            }
                        });
                        line.addView(toggle);
                        line.addView(Ui.space(Ui.dp(MainActivity.this, 6), 0));
                        TextView del = Ui.button(MainActivity.this, "删除", Ui.CARD2, Ui.TEXT2, 7);
                        del.setOnClickListener(new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                rules.remove(idx);
                                Data.setRulesFor(pkg, rules, MainActivity.this);
                                rerender[0].run();
                            }
                        });
                        line.addView(del);
                        list.addView(line);
                        list.addView(Ui.space(0, Ui.dp(MainActivity.this, 8)));
                    }
                }
            }
        };
        rerender[0].run();

        ScrollView sv = new ScrollView(this);
        sv.addView(root);

        new AlertDialog.Builder(this)
                .setTitle("应用规则")
                .setView(sv)
                .setPositiveButton("添加规则", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { showAddRuleDialog(pkg); }
                })
                .setNeutralButton("删除该应用规则", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Data.setRulesFor(pkg, new ArrayList<Data.Rule>(), MainActivity.this);
                        showPage(P_APPS);
                        toast("已删除该应用规则");
                    }
                })
                .setNegativeButton("关闭", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { showPage(P_APPS); }
                })
                .show();
    }

    private void showAddRuleDialog(final String pkg) {
        final String[] types = {"文字（如：跳过）", "控件ID（如：iv_close / 包名:id/xxx）", "坐标百分比（如：92,8 表示右上角）"};
        final int[] chosen = {0};
        final EditText value = new EditText(this);
        value.setHint("输入匹配值");
        final EditText delay = new EditText(this);
        delay.setHint("延迟毫秒（可选，0-10000）");
        delay.setInputType(InputType.TYPE_CLASS_NUMBER);

        LinearLayout box = Ui.col(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 6));
        TextView tip = Ui.text(this, "坐标用百分比：x,y（0-100）。例如 92,8 点右上角；88,50 点右中。", 11, Ui.TEXT2, false);
        tip.setSingleLine(false); tip.setMaxLines(4);
        box.addView(tip);
        box.addView(Ui.space(0, Ui.dp(this, 8)));
        box.addView(value);
        box.addView(Ui.space(0, Ui.dp(this, 6)));
        box.addView(delay);

        new AlertDialog.Builder(this)
                .setTitle("选择规则类型")
                .setSingleChoiceItems(types, 0, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) { chosen[0] = which; }
                })
                .setView(box)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String v = value.getText().toString().trim();
                        if (v.length() == 0) { toast("规则值不能为空"); return; }
                        Data.Rule r = new Data.Rule();
                        r.type = chosen[0] == 1 ? Data.TYPE_ID : (chosen[0] == 2 ? Data.TYPE_POINT : Data.TYPE_TEXT);
                        r.value = v;
                        try { r.delayMs = Integer.parseInt(delay.getText().toString().trim()); } catch (Exception ignored) { r.delayMs = 0; }
                        if (r.delayMs < 0) r.delayMs = 0; if (r.delayMs > 10000) r.delayMs = 10000;
                        if (r.type == Data.TYPE_POINT) {
                            // normalize
                            String norm = v.replace("，", ",");
                            String[] parts = norm.split(",");
                            if (parts.length != 2) { toast("坐标格式应为 x,y"); return; }
                            try {
                                float x = Float.parseFloat(parts[0].trim());
                                float y = Float.parseFloat(parts[1].trim());
                                if (x < 0 || x > 100 || y < 0 || y > 100) { toast("坐标范围 0-100"); return; }
                                r.value = ((int) (x * 10)) / 10f + "," + ((int) (y * 10)) / 10f;
                            } catch (Exception e) { toast("坐标格式错误"); return; }
                        }
                        Data.addRule(pkg, r, MainActivity.this);
                        toast("已添加规则");
                        showRuleEditor(pkg);
                    }
                })
                .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { showRuleEditor(pkg); }
                })
                .show();
    }

    private void exportRules() {
        final String json = Data.exportRulesJson(this);
        final EditText out = new EditText(this);
        out.setText(json);
        out.setTextSize(11);
        out.setMinLines(6);
        out.setMaxLines(12);
        new AlertDialog.Builder(this)
                .setTitle("导出规则 JSON")
                .setView(out)
                .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("skip_rules", json));
                            toast("已复制到剪贴板");
                        }
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void showImportDialog() {
        final EditText input = new EditText(this);
        input.setHint("粘贴规则 JSON");
        input.setMinLines(6);
        input.setMaxLines(12);
        new AlertDialog.Builder(this)
                .setTitle("导入规则 JSON")
                .setView(input)
                .setPositiveButton("合并导入", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        int n = Data.importRulesJson(MainActivity.this, input.getText().toString(), false);
                        if (n < 0) toast("JSON 格式错误");
                        else { toast("已导入 " + n + " 条规则"); showPage(P_APPS); }
                    }
                })
                .setNeutralButton("覆盖导入", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        int n = Data.importRulesJson(MainActivity.this, input.getText().toString(), true);
                        if (n < 0) toast("JSON 格式错误");
                        else { toast("已覆盖导入 " + n + " 条规则"); showPage(P_APPS); }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private static final class AppItem {
        String label;
        String pkg;
    }

    private void loadExcludedList(final String query) {
        if (excludeList == null) return;
        excludeList.removeAllViews();
        new Thread(new Runnable() {
            @Override public void run() {
                final List<AppItem> items = new ArrayList<AppItem>();
                PackageManager pm = getPackageManager();
                List<PackageInfo> installed = pm.getInstalledPackages(0);
                String q = query.toLowerCase(Locale.US);
                for (PackageInfo pi : installed) {
                    ApplicationInfo ai = pi.applicationInfo;
                    if (ai == null) continue;
                    String label;
                    try { label = ai.loadLabel(pm).toString(); }
                    catch (Exception e) { label = pi.packageName; }
                    if (q.length() > 0 && !label.toLowerCase(Locale.US).contains(q)
                            && !pi.packageName.toLowerCase(Locale.US).contains(q)) continue;
                    AppItem it = new AppItem();
                    it.label = label;
                    it.pkg = pi.packageName;
                    items.add(it);
                }
                Collections.sort(items, new Comparator<AppItem>() {
                    @Override public int compare(AppItem a, AppItem b) {
                        return a.label.compareToIgnoreCase(b.label);
                    }
                });
                ui.post(new Runnable() {
                    @Override public void run() { renderExcludedList(items); }
                });
            }
        }).start();
    }

    private void renderExcludedList(List<AppItem> items) {
        if (excludeList == null) return;
        excludeList.removeAllViews();
        if (items.isEmpty()) {
            excludeList.addView(Ui.text(this, "没有匹配的应用", 11.5f, Ui.TEXT2, false));
            return;
        }
        for (final AppItem it : items) {
            LinearLayout row = Ui.row(this, Gravity.CENTER_VERTICAL);
            final CheckBox cb = new CheckBox(this);
            cb.setChecked(Data.isExcluded(this, it.pkg));
            cb.setTextColor(Ui.TEXT);
            cb.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView name = Ui.text(this, it.label, 12, Ui.TEXT, false);
            name.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(cb);
            row.addView(name);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Data.toggleExcluded(MainActivity.this, it.pkg);
                    cb.setChecked(Data.isExcluded(MainActivity.this, it.pkg));
                }
            });
            excludeList.addView(row);
        }
    }

    /* ---------- 关于 ---------- */

    private void buildAbout(LinearLayout box) {
        box.addView(sectionTitle("关于"));
        LinearLayout card = Ui.card(this, Ui.CARD, 14);
        card.addView(Ui.text(this, "广告跳过 1.1", 15, Ui.TEXT, true));
        card.addView(Ui.space(0, Ui.dp(this, 8)));
        TextView d = Ui.text(this,
                "基于无障碍服务实现，无需 Root、无需改目标应用。支持 Android 7-16。\n\n不申请网络权限，所有设置与统计仅保存在本机。\n\nv1.1 新增：按应用自定义规则（文字/控件ID/坐标）、规则导入导出。",
                11.5f, Ui.TEXT2, false);
        d.setSingleLine(false);
        d.setMaxLines(12);
        card.addView(d);
        box.addView(card);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("外观"));
        LinearLayout uiCard = Ui.card(this, Ui.CARD, 14);
        TextView theme = Ui.button(this, "主题："
                + (Data.themeMode(this) == Data.THEME_DARK ? "深色" :
                   Data.themeMode(this) == Data.THEME_LIGHT ? "浅色" : "跟随系统"),
                Ui.CARD2, Ui.ACCENT, 9);
        theme.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int m = Data.themeMode(MainActivity.this);
                Data.setThemeMode(MainActivity.this, (m + 1) % 3);
                recreate();
            }
        });
        uiCard.addView(theme);
        box.addView(uiCard);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        box.addView(sectionTitle("数据"));
        LinearLayout dataCard = Ui.card(this, Ui.CARD, 14);
        TextView clear = Ui.button(this, "清除跳过统计", Ui.CARD2, Ui.TEXT, 9);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Data.clearStats(MainActivity.this);
                showPage(P_HOME);
                toast("统计已清除");
            }
        });
        dataCard.addView(clear);
        box.addView(dataCard);
        box.addView(Ui.space(0, Ui.dp(this, 14)));

        TextView note = Ui.text(this,
                "提示：部分 App 的跳过按钮为自绘控件，可能无法识别；可在「规则」里添加关键词，或在「应用」里为该应用添加坐标/ID规则；也可在「白名单」里排除误触的应用。",
                10.5f, Ui.TEXT2, false);
        note.setSingleLine(false);
        note.setMaxLines(6);
        box.addView(note);
    }

    /* ---------- 小工具 ---------- */

    private TextView sectionTitle(String s) {
        TextView t = Ui.text(this, s, 12, Ui.ACCENT, true);
        t.setPadding(0, 0, 0, Ui.dp(this, 7));
        return t;
    }

    private static final class LinearLine extends LinearLayout {
        LinearLine(Activity a, String text) {
            super(a);
            setOrientation(LinearLayout.HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            TextView t = Ui.text(a, text, 12, Ui.TEXT, false);
            t.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            addView(t);
        }
    }

    private boolean isServiceEnabled() {
        try {
            String s = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (s == null) return false;
            return s.contains(getPackageName() + "/" + SkipAdService.class.getName());
        } catch (Exception e) {
            return false;
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
