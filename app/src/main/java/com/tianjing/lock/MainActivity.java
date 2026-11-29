package com.tianjing.lock;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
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
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFFF4F5F8);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p, p, p);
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
        box.addView(title(st));
        box.addView(statusCard(now, st));
        box.addView(rulesCard(st));
        box.addView(focusCard());
        box.addView(settingsCard(st));
        box.addView(statCard(st));
        box.addView(diagCard(now, st));
    }

    // ---------------- 通用小件 ----------------

    private LinearLayout card() {
        LinearLayout l = Ui.col(this);
        l.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(this, 18)));
        int p = Ui.dp(this, 16);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        l.setLayoutParams(lp);
        return l;
    }

    private LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, w);
    }

    private void line(LinearLayout c, String title, String value) {
        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 8);
        r.setLayoutParams(lp);
        r.addView(Ui.text(this, title, 13, 0xFF6B7286, false), weight(1));
        r.addView(Ui.text(this, value, 13, 0xFF14161C, true));
        c.addView(r);
    }

    // ---------------- 各卡片 ----------------

    private View title(Store st) {
        LinearLayout wrap = Ui.col(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 14);
        wrap.setLayoutParams(lp);

        LinearLayout row = Ui.row(this);
        LinearLayout left = Ui.col(this);
        left.addView(Ui.text(this, "天境", 28, 0xFF14161C, true));
        left.addView(Ui.text(this, "规定时段里，只留下你想留的", 13, 0xFF6B7286, false));
        row.addView(left, weight(1));

        final Switch sw = new Switch(this);
        sw.setChecked(st.master());
        sw.setOnCheckedChangeListener((v, on) -> {
            st.setMaster(on);
            Toast.makeText(this, on ? "锁定总开关已打开" : "锁定总开关已关闭", Toast.LENGTH_SHORT).show();
        });
        row.addView(sw);
        wrap.addView(row);
        return wrap;
    }

    private View statusCard(long now, Store st) {
        LinearLayout c = card();
        Schedule s = Schedule.current(this, now);
        boolean unlocked = st.unlockUntil() >= now;
        boolean locked = s != null && !unlocked && st.master();

        TextView big = Ui.text(this, locked ? "锁定中" : "现在自由", 20,
                locked ? 0xFFC93030 : 0xFF1AA06D, true);
        c.addView(big);

        String sub;
        if (locked) {
            sub = s.name + " · 还剩 " + Ui.dur(s.endAt - now);
        } else if (!st.master()) {
            sub = "总开关关着，所有规则不生效";
        } else if (s != null) {
            sub = "已提前解除 · 本次锁到 " + new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(s.endAt));
        } else {
            long next = Schedule.nextStart(this, now);
            sub = next > 0
                    ? "下一次：" + new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(new Date(next))
                    : "还没有规则，去下面加一条";
        }
        TextView subT = Ui.text(this, sub, 13, 0xFF6B7286, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 6);
        c.addView(subT, slp);

        boolean on = accOn();
        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(this, 14);
        r.setLayoutParams(rlp);
        r.addView(Ui.text(this, on ? "无障碍服务已开启" : "无障碍服务未开启（不会拦截）", 13,
                on ? 0xFF1AA06D : 0xFFC93030, false), weight(1));
        TextView go = Ui.btn(this, on ? "查看" : "去开启");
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

    private boolean accOn() {
        if (LockService.inst != null) {
            return true;
        }
        try {
            String e = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return e != null && e.contains(getPackageName() + "/");
        } catch (Throwable t) {
            return false;
        }
    }

    private View rulesCard(Store st) {
        LinearLayout c = card();
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "规则", 17, 0xFF14161C, true), weight(1));
        TextView add = Ui.btn(this, "新增");
        add.setOnClickListener(v -> startActivity(new Intent(this, RuleEditActivity.class)));
        head.addView(add);
        c.addView(head);

        if (st.rules().isEmpty()) {
            TextView empty = Ui.text(this, "还没有规则。点「新增」建一条，比如每天 22:00–07:00。", 13, 0xFF6B7286, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(this, 10);
            c.addView(empty, lp);
        }

        for (final Rule r : st.rules()) {
            View row = ruleRow(r);
            c.addView(row);
        }
        return c;
    }

    private View ruleRow(final Rule r) {
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        row.setLayoutParams(lp);
        LinearLayout col = Ui.col(this);
        col.addView(Ui.text(this, r.name + (r.enabled ? "" : "（已停用）"), 15, 0xFF14161C, true));
        col.addView(Ui.text(this, r.daysText() + "  " + r.timeText() + "  · 放行 " + r.apps.size() + " 个",
                12, 0xFF6B7286, false));
        row.addView(col, weight(1));
        row.addView(Ui.text(this, "›", 20, 0xFFB0B4C0, false));
        row.setOnClickListener(v -> {
            Intent i = new Intent(this, RuleEditActivity.class);
            i.putExtra("id", r.id);
            startActivity(i);
        });
        return row;
    }

    private View focusCard() {
        LinearLayout c = card();
        c.addView(Ui.text(this, "临时专注", 17, 0xFF14161C, true));
        TextView sub = Ui.text(this, "马上进入一段锁定，不动你的规则。", 13, 0xFF6B7286, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 6);
        c.addView(sub, slp);
        TextView b = Ui.btn(this, "开始专注");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.topMargin = Ui.dp(this, 12);
        b.setLayoutParams(blp);
        b.setOnClickListener(v -> startActivity(new Intent(this, FocusActivity.class)));
        c.addView(b);
        return c;
    }

    private View settingsCard(final Store st) {
        LinearLayout c = card();
        c.addView(Ui.text(this, "提前解除", 17, 0xFF14161C, true));

        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        r.setLayoutParams(lp);
        r.addView(Ui.text(this, "冷却时长（分钟）", 13, 0xFF6B7286, false), weight(1));
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(st.delayMin()));
        et.setWidth(Ui.dp(this, 64));
        r.addView(et);
        TextView save = Ui.btn(this, "保存");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.leftMargin = Ui.dp(this, 8);
        save.setLayoutParams(slp);
        save.setOnClickListener(v -> {
            try {
                int n = Integer.parseInt(et.getText().toString().trim());
                st.setDelayMin(n);
                Toast.makeText(this, "已保存：" + st.delayMin() + " 分钟", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "填个数字", Toast.LENGTH_SHORT).show();
            }
        });
        r.addView(save);
        c.addView(r);

        LinearLayout r2 = Ui.row(this);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(-1, -2);
        l2.topMargin = Ui.dp(this, 12);
        r2.setLayoutParams(l2);
        r2.addView(Ui.text(this, "冷却加价（每次提前解除，下次翻倍）", 13, 0xFF6B7286, false), weight(1));
        Switch sw = new Switch(this);
        sw.setChecked(st.escalate());
        sw.setOnCheckedChangeListener((v, on) -> st.setEscalate(on));
        r2.addView(sw);
        c.addView(r2);

        LinearLayout r3 = Ui.row(this);
        LinearLayout.LayoutParams l3 = new LinearLayout.LayoutParams(-1, -2);
        l3.topMargin = Ui.dp(this, 12);
        r3.setLayoutParams(l3);
        r3.addView(Ui.text(this, "加价上限（分钟）", 13, 0xFF6B7286, false), weight(1));
        final EditText et2 = new EditText(this);
        et2.setInputType(InputType.TYPE_CLASS_NUMBER);
        et2.setText(String.valueOf(st.penaltyMax()));
        et2.setWidth(Ui.dp(this, 64));
        r3.addView(et2);
        TextView save2 = Ui.btn(this, "保存");
        LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(-2, -2);
        s2.leftMargin = Ui.dp(this, 8);
        save2.setLayoutParams(s2);
        save2.setOnClickListener(v -> {
            try {
                st.setPenaltyMax(Integer.parseInt(et2.getText().toString().trim()));
                Toast.makeText(this, "已保存：" + st.penaltyMax() + " 分钟", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "填个数字", Toast.LENGTH_SHORT).show();
            }
        });
        r3.addView(save2);
        c.addView(r3);
        return c;
    }

    private View statCard(Store st) {
        LinearLayout c = card();
        c.addView(Ui.text(this, "近 7 天", 17, 0xFF14161C, true));
        line(c, "拦截次数", String.valueOf(st.count7d("BLOCK")));
        line(c, "提前解除", String.valueOf(st.count7d("EARLY")));
        line(c, "服务中断", String.valueOf(st.count7d("GAP") + st.count7d("OFF")));
        line(c, "改动系统时间", String.valueOf(st.count7d("TIME")));
        return c;
    }

    private View diagCard(long now, Store st) {
        LinearLayout c = card();
        c.addView(Ui.text(this, "诊断", 17, 0xFF14161C, true));

        Schedule s = LockService.inst != null ? LockService.inst.peekSchedule() : Schedule.current(this, now);
        line(c, "服务", LockService.inst != null ? "运行中" : "未运行");
        line(c, "当前前台", LockService.inst != null && LockService.inst.peekFg() != null
                ? LockService.inst.peekFg() : "—");
        line(c, "当前时段", s == null ? "无" : s.name);
        line(c, "版本", "0.1");

        TextView b = Ui.btn(this, "刷新");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.topMargin = Ui.dp(this, 10);
        b.setLayoutParams(blp);
        b.setOnClickListener(v -> build());
        c.addView(b);

        TextView logT = Ui.text(this, logs(st), 12, 0xFF6B7286, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.topMargin = Ui.dp(this, 10);
        c.addView(logT, llp);
        return c;
    }

    private String logs(Store st) {
        StringBuilder sb = new StringBuilder();
        JSONArray a = st.log();
        int start = Math.max(0, a.length() - 6);
        if (a.length() == 0) {
            return "还没有记录";
        }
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
            }
            sb.append(f.format(new Date(o.optLong("t")))).append("  ").append(label).append('\n');
        }
        return sb.toString().trim();
    }
}
