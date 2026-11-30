package com.tianjing.lock;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends BaseActivity {

    private LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        HealReceiver.schedule(this);
        ShizukuHelper.init(this, new ShizukuHelper.Listener() {
            @Override
            public void onShizukuState() {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        build();
                    }
                });
            }
        });
        HardBlock.repairIfNeeded(this);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.BG);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 18);
        box.setPadding(p, p, p, Ui.dp(this, 30));
        sv.addView(box);
        setContentView(sv);
        applyInsets(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        box.removeAllViews();
        long now = System.currentTimeMillis();
        Store st = Store.get(this);
        box.addView(header(st));
        if (st.master() && !serviceOn()) {
            box.addView(banner());
        }
        box.addView(statusCard(now, st));
        box.addView(rulesCard(st));
        box.addView(focusCard());
        box.addView(videoCard());
        box.addView(settingsCard(st));
        box.addView(tipsCard());
        box.addView(statCard(st));
        box.addView(diagCard(now, st));
    }

    // ---------------- 基础件 ----------------

    private LinearLayout card() {
        LinearLayout l = Ui.col(this);
        l.setBackground(Ui.roundStroke(0xFFFFFFFF, Ui.dp(this, 20), Math.max(1, Ui.dp(this, 0.8f)), Ui.LINE));
        int p = Ui.dp(this, 18);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        l.setLayoutParams(lp);
        return l;
    }

    private LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, w);
    }

    private TextView cardTitle(String s) {
        return Ui.text(this, s, 16, Ui.INK, true);
    }

    private void kv(LinearLayout c, String k, String v) {
        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 9);
        r.setLayoutParams(lp);
        r.addView(Ui.text(this, k, 13, Ui.INK2, false), weight(1));
        r.addView(Ui.text(this, v, 13, Ui.INK, true));
        c.addView(r);
    }

    private View dot(int color, float size) {
        View v = new View(this);
        v.setBackground(Ui.oval(color));
        v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, size), Ui.dp(this, size)));
        return v;
    }

    private View right(View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = Ui.dp(this, 12);
        v.setLayoutParams(lp);
        return v;
    }

    // ---------------- 头部 ----------------

    private View header(Store st) {
        LinearLayout wrap = Ui.col(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 16);
        wrap.setLayoutParams(lp);

        LinearLayout row = Ui.row(this);
        LinearLayout left = Ui.col(this);
        left.addView(Ui.num(this, "天境", 30, Ui.INK));
        left.addView(Ui.text(this, "规定时段里，只留下你想留的", 13, Ui.INK2, false));
        row.addView(left, weight(1));

        final Switch sw = new Switch(this);
        sw.setChecked(st.master());
        sw.setOnCheckedChangeListener((v, on) -> {
            st.setMaster(on);
            build();
            Toast.makeText(this, on ? "锁定已打开" : "锁定已关闭", Toast.LENGTH_SHORT).show();
        });
        row.addView(sw);
        wrap.addView(row);
        return wrap;
    }

    // ---------------- 状态 ----------------

    private View banner() {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.roundStroke(0xFFFFF2F0, Ui.dp(this, 18), Math.max(1, Ui.dp(this, 0.8f)), 0xFFF4C9C2));
        int p = Ui.dp(this, 16);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);

        c.addView(Ui.text(this, "无障碍没连上", 15, 0xFFC93030, true));
        TextView sub = Ui.text(this, "现在不会拦截，也不会记录。装新版本或重启后要重新打开一次。", 12, 0xFF9A5A52, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 4);
        c.addView(sub, slp);

        TextView go = Ui.ghost(this, "去打开");
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-2, -2);
        glp.topMargin = Ui.dp(this, 10);
        go.setLayoutParams(glp);
        go.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (Throwable t) {
                Toast.makeText(this, "打不开无障碍设置", Toast.LENGTH_SHORT).show();
            }
        });
        c.addView(go);
        return c;
    }

    private View statusCard(long now, Store st) {
        Schedule s = Schedule.current(this, now);
        boolean unlocked = st.unlockUntil() >= now;
        boolean locked = s != null && !unlocked && st.master();

        LinearLayout c = Ui.col(this);
        c.setBackground(locked
                ? Ui.gradient(0xFF2E3A63, 0xFF141A28, Ui.dp(this, 22))
                : Ui.gradient(0xFFFFFFFF, 0xFFF8FAFF, Ui.dp(this, 22)));
        if (!locked) {
            c.setBackground(Ui.roundStroke(0xFFFFFFFF, Ui.dp(this, 22), Math.max(1, Ui.dp(this, 0.8f)), Ui.LINE));
        }
        int p = Ui.dp(this, 18);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);

        int mainInk = locked ? 0xFFFFFFFF : Ui.INK;
        int subInk = locked ? 0xFFAFB9D6 : Ui.INK2;

        LinearLayout top = Ui.row(this);
        top.addView(dot(locked ? 0xFFFF6B5E : Ui.GREEN, 8));
        TextView tag = Ui.text(this, locked ? "锁定中" : "自由", 13, subInk, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.leftMargin = Ui.dp(this, 7);
        tag.setLayoutParams(tlp);
        top.addView(tag);
        c.addView(top);

        String big;
        String sub;
        if (locked) {
            big = s.name;
            sub = "还剩 " + Ui.dur(s.endAt - now);
        } else if (!st.master()) {
            big = "锁定已关闭";
            sub = "打开右上角开关后规则才生效";
        } else if (s != null) {
            big = "本次已解除";
            sub = "锁定时段到 " + Ui.clock(s.endAt) + " 结束";
        } else {
            long next = Schedule.nextStart(this, now);
            big = next > 0 ? "下一次 " + new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(new Date(next)) : "还没有规则";
            sub = next > 0 ? "到点自动进入锁定状态" : "在下面加一条规则";
        }

        TextView bigT = Ui.text(this, big, 21, mainInk, true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.topMargin = Ui.dp(this, 10);
        c.addView(bigT, blp);

        TextView subT = Ui.text(this, sub, locked ? 15 : 13, locked ? 0xFFE6EBF8 : Ui.INK2, locked);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 4);
        c.addView(subT, slp);

        boolean on = serviceOn();
        boolean enabled = settingOn();
        String accText;
        int accColor;
        if (on) {
            accText = "无障碍服务 · 运行中";
            accColor = locked ? 0xFFAFB9D6 : Ui.INK2;
        } else if (enabled) {
            accText = "设置里开着，但服务没连上 — 拦截和采集都不会工作";
            accColor = locked ? 0xFFFFB4A8 : Ui.RED;
        } else {
            accText = "无障碍服务 · 未开启，不会拦截";
            accColor = locked ? 0xFFFFB4A8 : Ui.RED;
        }
        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(this, 16);
        r.setLayoutParams(rlp);
        r.addView(Ui.text(this, accText, 12, accColor, false), weight(1));

        TextView go = Ui.ghost(this, on ? "查看" : "去开启");
        if (locked) {
            go.setTextColor(0xFFFFFFFF);
            go.setBackground(Ui.roundStroke(0x22FFFFFF, Ui.dp(this, 10), Math.max(1, Ui.dp(this, 0.8f)), 0x33FFFFFF));
            Ui.touch(go, 0x33FFFFFF);
        }
        go.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (Throwable t) {
                Toast.makeText(this, "打不开无障碍设置", Toast.LENGTH_SHORT).show();
            }
        });
        r.addView(go);
        c.addView(r);
        return c;
    }

    private boolean serviceOn() {
        return LockService.inst != null;
    }

    private boolean settingOn() {
        try {
            String e = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return e != null && e.contains(getPackageName() + "/");
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------- 规则 ----------------

    private View rulesCard(Store st) {
        LinearLayout c = card();
        LinearLayout head = Ui.row(this);
        head.addView(cardTitle("规则"), weight(1));
        TextView add = Ui.ghost(this, "新增");
        add.setOnClickListener(v -> startActivity(new Intent(this, RuleEditActivity.class)));
        head.addView(add);
        c.addView(head);

        if (st.rules().isEmpty()) {
            TextView empty = Ui.text(this, "还没有规则。新增一条，比如每天 22:00 到 07:00，只放行微信和阅读。",
                    13, Ui.INK2, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(this, 12);
            c.addView(empty, lp);
            return c;
        }

        for (final Rule r : st.rules()) {
            c.addView(Ui.line(this));
            c.addView(ruleRow(r));
        }
        return c;
    }

    private View ruleRow(final Rule r) {
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        row.setLayoutParams(lp);

        View bar = new View(this);
        bar.setBackground(Ui.round(r.enabled ? Ui.BLUE : 0xFFD7DBE6, Ui.dp(this, 2)));
        bar.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 3), Ui.dp(this, 34)));

        LinearLayout col = Ui.col(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.leftMargin = Ui.dp(this, 12);
        col.setLayoutParams(clp);
        col.addView(Ui.text(this, r.name, 15, r.enabled ? Ui.INK : Ui.INK3, true));
        col.addView(Ui.text(this, r.daysText() + "  " + r.timeText() + "  ·  放行 " + r.apps.size() + " 个",
                12, Ui.INK2, false));

        row.addView(bar);
        row.addView(col);
        row.addView(right(Ui.text(this, "›", 20, Ui.INK3, false)));
        row.setOnClickListener(v -> {
            Intent i = new Intent(this, RuleEditActivity.class);
            i.putExtra("id", r.id);
            startActivity(i);
        });
        return row;
    }

    // ---------------- 专注 ----------------

    private View focusCard() {
        LinearLayout c = card();
        LinearLayout row = Ui.row(this);
        LinearLayout col = Ui.col(this);
        col.addView(cardTitle("临时专注"));
        TextView sub = Ui.text(this, "立刻锁一段时间，不动规则表", 12, Ui.INK2, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 3);
        col.addView(sub, slp);
        row.addView(col, weight(1));
        TextView b = Ui.btn(this, "开始");
        b.setOnClickListener(v -> startActivity(new Intent(this, FocusActivity.class)));
        row.addView(right(b));
        c.addView(row);
        return c;
    }

    // ---------------- 短视频 ----------------

    private View videoCard() {
        LinearLayout c = card();
        LinearLayout row = Ui.row(this);
        LinearLayout col = Ui.col(this);
        col.addView(cardTitle("短视频限制"));
        col.addView(Ui.text(this, "识别到连续刷视频就退出，可先采集页面", 12, Ui.INK2, false));
        row.addView(col, weight(1));
        TextView b = Ui.btn(this, "设置");
        b.setOnClickListener(v -> startActivity(new Intent(this, VideoActivity.class)));
        row.addView(right(b));
        c.addView(row);
        return c;
    }

    // ---------------- 设置 ----------------

    private View settingsCard(final Store st) {
        LinearLayout c = card();
        c.addView(cardTitle("提前解除"));

        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 14);
        r.setLayoutParams(lp);
        r.addView(Ui.text(this, "冷却时长", 13, Ui.INK2, false), weight(1));
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(st.delayMin()));
        et.setWidth(Ui.dp(this, 52));
        et.setGravity(Gravity.CENTER);
        r.addView(et);
        TextView unit = Ui.text(this, "分钟", 13, Ui.INK2, false);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-2, -2);
        ulp.leftMargin = Ui.dp(this, 4);
        unit.setLayoutParams(ulp);
        r.addView(unit);
        TextView save = Ui.ghost(this, "保存");
        save.setOnClickListener(v -> {
            try {
                st.setDelayMin(Integer.parseInt(et.getText().toString().trim()));
                Toast.makeText(this, "已保存 " + st.delayMin() + " 分钟", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "填个数字", Toast.LENGTH_SHORT).show();
            }
        });
        r.addView(right(save));
        c.addView(r);

        c.addView(Ui.line(this));

        LinearLayout r2 = Ui.row(this);
        LinearLayout lc = Ui.col(this);
        lc.addView(Ui.text(this, "冷却加价", 14, Ui.INK, false));
        lc.addView(Ui.text(this, "每提前解除一次，下次冷却翻倍", 11, Ui.INK3, false));
        r2.addView(lc, weight(1));
        Switch sw = new Switch(this);
        sw.setChecked(st.escalate());
        sw.setOnCheckedChangeListener((v, on) -> st.setEscalate(on));
        r2.addView(sw);
        c.addView(r2);

        LinearLayout r3 = Ui.row(this);
        LinearLayout.LayoutParams l3 = new LinearLayout.LayoutParams(-1, -2);
        l3.topMargin = Ui.dp(this, 12);
        r3.setLayoutParams(l3);
        r3.addView(Ui.text(this, "加价上限", 13, Ui.INK2, false), weight(1));
        final EditText et2 = new EditText(this);
        et2.setInputType(InputType.TYPE_CLASS_NUMBER);
        et2.setText(String.valueOf(st.penaltyMax()));
        et2.setWidth(Ui.dp(this, 52));
        et2.setGravity(Gravity.CENTER);
        r3.addView(et2);
        TextView unit2 = Ui.text(this, "分钟", 13, Ui.INK2, false);
        LinearLayout.LayoutParams u2 = new LinearLayout.LayoutParams(-2, -2);
        u2.leftMargin = Ui.dp(this, 4);
        unit2.setLayoutParams(u2);
        r3.addView(unit2);
        TextView save2 = Ui.ghost(this, "保存");
        save2.setOnClickListener(v -> {
            try {
                st.setPenaltyMax(Integer.parseInt(et2.getText().toString().trim()));
                Toast.makeText(this, "已保存 " + st.penaltyMax() + " 分钟", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "填个数字", Toast.LENGTH_SHORT).show();
            }
        });
        r3.addView(right(save2));
        c.addView(r3);

        c.addView(Ui.line(this));

        LinearLayout r4 = Ui.row(this);
        LinearLayout hc = Ui.col(this);
        hc.addView(Ui.text(this, "硬拦截（Shizuku）", 14, Ui.INK, false));
        hc.addView(Ui.text(this, "锁定时直接禁用白名单外的 app", 11, Ui.INK3, false));
        r4.addView(hc, weight(1));
        Switch hsw = new Switch(this);
        hsw.setChecked(st.hardMode());
        hsw.setOnCheckedChangeListener((v, on) -> {
            st.setHardMode(on);
            build();
        });
        r4.addView(hsw);
        c.addView(r4);

        LinearLayout r5 = Ui.row(this);
        LinearLayout.LayoutParams l5 = new LinearLayout.LayoutParams(-1, -2);
        l5.topMargin = Ui.dp(this, 10);
        r5.setLayoutParams(l5);
        r5.addView(Ui.text(this, ShizukuHelper.statusText(this), 12, Ui.INK2, false), weight(1));

        if (ShizukuHelper.installed() && ShizukuHelper.available() && !ShizukuHelper.granted()) {
            TextView gr = Ui.ghost(this, "授权");
            gr.setOnClickListener(v -> ShizukuHelper.request());
            r5.addView(gr);
        } else if (!ShizukuHelper.installed()) {
            TextView gr = Ui.ghost(this, "去装");
            gr.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://shizuku.rikka.app/download/")));
                } catch (Throwable t) {
                    Toast.makeText(this, "打不开浏览器", Toast.LENGTH_SHORT).show();
                }
            });
            r5.addView(gr);
        } else if (ShizukuHelper.granted() && !ShizukuHelper.ready()) {
            TextView gr = Ui.ghost(this, "重连");
            gr.setOnClickListener(v -> ShizukuHelper.bind());
            r5.addView(gr);
        }
        c.addView(r5);

        TextView fix = Ui.text(this, "恢复全部被禁用的 app", 12, Ui.BLUE, true);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(this, 10);
        fix.setLayoutParams(flp);
        fix.setOnClickListener(v -> {
            if (!ShizukuHelper.ready()) {
                Toast.makeText(this, "Shizuku 没连上，恢复不了", Toast.LENGTH_SHORT).show();
                return;
            }
            HardBlock.restore(this);
            Toast.makeText(this, "正在恢复", Toast.LENGTH_SHORT).show();
        });
        c.addView(fix);
        return c;
    }

    // ---------------- 说明 ----------------

    private View tipsCard() {
        LinearLayout c = card();
        c.addView(cardTitle("别让它被清掉"));

        String[] lines = {
                "最近任务里长按天境卡片 → 锁定。锁定过的卡片，一键清理不会动它。",
                "设置 → 电池 → 更多 → 应用速冻 → 关掉天境。",
                "设置 → 应用 → 自启动管理 → 打开天境。",
        };
        for (String s : lines) {
            TextView t = Ui.text(this, s, 12, Ui.INK2, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(this, 8);
            t.setLayoutParams(lp);
            c.addView(t);
        }
        return c;
    }

    // ---------------- 统计 ----------------

    private View statCard(Store st) {
        LinearLayout c = card();
        c.addView(cardTitle("近 7 天"));
        LinearLayout g1 = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 12);
        g1.setLayoutParams(lp);
        g1.addView(metric("拦截", String.valueOf(st.count7d("BLOCK"))), weight(1));
        View m2 = metric("提前解除", String.valueOf(st.count7d("EARLY")));
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, -2, 1f);
        l2.leftMargin = Ui.dp(this, 10);
        g1.addView(m2, l2);
        c.addView(g1);

        LinearLayout g2 = Ui.row(this);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, -2);
        lp2.topMargin = Ui.dp(this, 10);
        g2.setLayoutParams(lp2);
        g2.addView(metric("服务中断", String.valueOf(st.count7d("GAP") + st.count7d("OFF"))), weight(1));
        View m4 = metric("改动时间", String.valueOf(st.count7d("TIME")));
        LinearLayout.LayoutParams l4 = new LinearLayout.LayoutParams(0, -2, 1f);
        l4.leftMargin = Ui.dp(this, 10);
        g2.addView(m4, l4);
        c.addView(g2);
        return c;
    }

    private View metric(String label, String value) {
        LinearLayout b = Ui.col(this);
        b.setBackground(Ui.round(0xFFF5F7FC, Ui.dp(this, 14)));
        int p = Ui.dp(this, 12);
        b.setPadding(p, p, p, p);
        b.addView(Ui.num(this, value, 22, Ui.INK));
        b.addView(Ui.text(this, label, 11, Ui.INK2, false));
        return b;
    }

    // ---------------- 诊断 ----------------

    private View diagCard(long now, Store st) {
        LinearLayout c = card();
        c.addView(cardTitle("诊断"));

        Schedule s = LockService.inst != null ? LockService.inst.peekSchedule() : Schedule.current(this, now);
        kv(c, "服务", LockService.inst != null ? "运行中" : "未运行");
        kv(c, "当前前台", LockService.inst != null && LockService.inst.peekFg() != null
                ? LockService.inst.peekFg() : "—");
        kv(c, "当前时段", s == null ? "无" : s.name);
        kv(c, "规则数", String.valueOf(st.rules().size()));
        kv(c, "自愈", HealReceiver.canWrite(this) ? "已授权，被关掉会自动恢复" : "未授权，只能发通知提醒");
        kv(c, "硬拦截", (st.hardMode() ? "开 · " : "关 · ") + ShizukuHelper.statusText(this));
        kv(c, "版本", "0.10");

        TextView logT = Ui.text(this, logs(st), 12, Ui.INK2, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.topMargin = Ui.dp(this, 14);
        c.addView(logT, llp);
        return c;
    }

    private String logs(Store st) {
        StringBuilder sb = new StringBuilder();
        JSONArray a = st.log();
        if (a.length() == 0) {
            return "还没有记录";
        }
        int start = Math.max(0, a.length() - 6);
        SimpleDateFormat f = new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA);
        for (int i = a.length() - 1; i >= start; i--) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String type = o.optString("type");
            String label = "拦截";
            if (type.equals("EARLY")) {
                label = "提前解除 " + Ui.dur(o.optLong("ms"));
            } else if (type.equals("GAP")) {
                label = "服务中断 " + Ui.dur(o.optLong("ms"));
            } else if (type.equals("OFF")) {
                label = "服务被关闭";
            } else if (type.equals("TIME")) {
                label = "系统时间被改";
            } else if (type.equals("HEAL")) {
                label = "自动恢复无障碍";
            } else if (type.equals("HARD")) {
                label = "禁用 " + o.optLong("ms") + " 个 app";
            } else if (type.equals("RESTORE")) {
                label = "恢复 " + o.optLong("ms") + " 个 app";
            } else if (type.equals("VIDEO")) {
                label = "短视频超时";
            }
            sb.append(f.format(new Date(o.optLong("t")))).append("   ").append(label).append('\n');
        }
        return sb.toString().trim();
    }
}
