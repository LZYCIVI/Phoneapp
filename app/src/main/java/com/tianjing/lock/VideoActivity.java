package com.tianjing.lock;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.util.List;

public class VideoActivity extends BaseActivity {

    private LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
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
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    private LinearLayout card() {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.roundStroke(0xFFFFFFFF, Ui.dp(this, 20), Math.max(1, Ui.dp(this, 0.8f)), Ui.LINE));
        int p = Ui.dp(this, 18);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);
        return c;
    }

    private void build() {
        box.removeAllViews();
        final Store st = Store.get(this);

        LinearLayout head = Ui.row(this);
        head.addView(Ui.num(this, "短视频限制", 24, Ui.INK), weight());
        TextView back = Ui.ghost(this, "返回");
        back.setOnClickListener(v -> finish());
        head.addView(back);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.bottomMargin = Ui.dp(this, 6);
        head.setLayoutParams(hlp);
        box.addView(head);
        box.addView(Ui.text(this, "连着刷超过设定时长就退出。判定靠窗口类名，先采集再建规则。", 12, Ui.INK2, false));

        LinearLayout c0 = card();
        LinearLayout.LayoutParams c0lp = new LinearLayout.LayoutParams(-1, -2);
        c0lp.topMargin = Ui.dp(this, 14);
        c0.setLayoutParams(c0lp);
        c0.addView(Ui.text(this, "参数", 16, Ui.INK, true));
        LinearLayout dr = Ui.row(this);
        LinearLayout.LayoutParams drlp = new LinearLayout.LayoutParams(-1, -2);
        drlp.topMargin = Ui.dp(this, 8);
        dr.setLayoutParams(drlp);
        dr.addView(Ui.text(this, "默认秒数", 13, Ui.INK2, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        final EditText def = new EditText(this);
        def.setInputType(InputType.TYPE_CLASS_NUMBER);
        def.setText(String.valueOf(st.videoDefault()));
        def.setWidth(Ui.dp(this, 64));
        def.setGravity(android.view.Gravity.CENTER);
        dr.addView(def);
        TextView dsave = Ui.ghost(this, "保存");
        dsave.setOnClickListener(v -> {
            try {
                st.setVideoDefault(Integer.parseInt(def.getText().toString().trim()));
                Toast.makeText(this, "默认 " + st.videoDefault() + " 秒", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "填个数字", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams dsp = new LinearLayout.LayoutParams(-2, -2);
        dsp.leftMargin = Ui.dp(this, 8);
        dr.addView(dsave, dsp);
        c0.addView(dr);

        LinearLayout cr = Ui.row(this);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(-1, -2);
        crlp.topMargin = Ui.dp(this, 10);
        cr.setLayoutParams(crlp);
        cr.addView(Ui.text(this, "冷却秒数", 13, Ui.INK2, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        final EditText cool = new EditText(this);
        cool.setInputType(InputType.TYPE_CLASS_NUMBER);
        cool.setText(String.valueOf(st.videoCool()));
        cool.setWidth(Ui.dp(this, 64));
        cool.setGravity(android.view.Gravity.CENTER);
        cr.addView(cool);
        TextView csave = Ui.ghost(this, "保存");
        csave.setOnClickListener(v -> {
            try {
                st.setVideoCool(Integer.parseInt(cool.getText().toString().trim()));
                Toast.makeText(this, "冷却 " + st.videoCool() + " 秒", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "填个数字", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams csp = new LinearLayout.LayoutParams(-2, -2);
        csp.leftMargin = Ui.dp(this, 8);
        cr.addView(csave, csp);
        c0.addView(cr);
        c0.addView(Ui.text(this, "秒数 0 = 进去立刻退；冷却 0 = 每次进去都触发（最短 3 秒）。判定后一律强制停止进程。", 11, Ui.INK3, false));
        box.addView(c0);

        LinearLayout cn = card();
        LinearLayout nr = Ui.row(this);
        final LinearLayout nc = Ui.col(this);
        nc.addView(Ui.text(this, "夜间", 16, Ui.INK, true));
        nc.addView(Ui.text(this, "这段时间内判定到看视频，立刻强制停止", 11, Ui.INK3, false));
        nr.addView(nc, new LinearLayout.LayoutParams(0, -2, 1f));
        Switch nsw = new Switch(this);
        nsw.setChecked(st.nightOn());
        nsw.setOnCheckedChangeListener((v, on) -> st.setNightOn(on));
        nr.addView(nsw);
        cn.addView(nr);

        LinearLayout tr = Ui.row(this);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(-1, -2);
        trlp.topMargin = Ui.dp(this, 12);
        tr.setLayoutParams(trlp);
        TextView ns = Ui.ghost(this, "开始 " + hm(st.nightStart()));
        ns.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        ns.setOnClickListener(v -> pickNight(true));
        tr.addView(ns);
        LinearLayout.LayoutParams nelp = new LinearLayout.LayoutParams(0, -2, 1f);
        nelp.leftMargin = Ui.dp(this, 10);
        TextView ne = Ui.ghost(this, "结束 " + hm(st.nightEnd()));
        ne.setLayoutParams(nelp);
        ne.setOnClickListener(v -> pickNight(false));
        tr.addView(ne);
        cn.addView(tr);
        box.addView(cn);

        LinearLayout c1 = card();
        LinearLayout.LayoutParams c1lp = new LinearLayout.LayoutParams(-1, -2);
        c1lp.topMargin = Ui.dp(this, 14);
        c1.setLayoutParams(c1lp);
        c1.addView(Ui.text(this, "采集模式", 16, Ui.INK, true));

        LinearLayout r1 = Ui.row(this);
        LinearLayout.LayoutParams r1lp = new LinearLayout.LayoutParams(-1, -2);
        r1lp.topMargin = Ui.dp(this, 10);
        r1.setLayoutParams(r1lp);
        LinearLayout l1 = Ui.col(this);
        l1.addView(Ui.text(this, "记录每次切页面时的窗口类名", 13, Ui.INK2, false));
        l1.addView(Ui.text(this, "开着它去刷一遍，回来挑你说的那一屏", 11, Ui.INK3, false));
        r1.addView(l1, weight());
        Switch sw = new Switch(this);
        sw.setChecked(st.capture());
        sw.setOnCheckedChangeListener((v, on) -> st.setCapture(on));
        r1.addView(sw);
        c1.addView(r1);

        LinearLayout r2 = Ui.row(this);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(-1, -2);
        r2lp.topMargin = Ui.dp(this, 12);
        r2.setLayoutParams(r2lp);
        TextView view = Ui.ghost(this, "查看记录");
        view.setOnClickListener(v -> startActivity(new Intent(this, CaptureActivity.class)));
        r2.addView(view);
        TextView clr = Ui.text(this, "清空", 12, Ui.INK3, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = Ui.dp(this, 12);
        clr.setLayoutParams(clp);
        clr.setOnClickListener(v -> {
            st.clearCapture();
            Toast.makeText(this, "已清空", Toast.LENGTH_SHORT).show();
        });
        r2.addView(clr);
        c1.addView(r2);

        if (LockService.inst == null) {
            TextView warn = Ui.text(this, "服务没连上：采集不会记录，规则也不会触发。先回首页把无障碍打开。",
                    11, Ui.RED, false);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
            wlp.topMargin = Ui.dp(this, 10);
            c1.addView(warn, wlp);
        }
        box.addView(c1);

        LinearLayout c3 = card();
        c3.addView(Ui.text(this, "一键添加", 16, Ui.INK, true));
        TextView hint = Ui.text(this, "按实测类名预置：180 秒、回桌面。加完可以再改。", 11, Ui.INK3, false);
        LinearLayout.LayoutParams hlp3 = new LinearLayout.LayoutParams(-1, -2);
        hlp3.topMargin = Ui.dp(this, 3);
        c3.addView(hint, hlp3);

        LinearLayout pr1 = Ui.row(this);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(-1, -2);
        p1.topMargin = Ui.dp(this, 12);
        pr1.setLayoutParams(p1);
        pr1.addView(preset("微信视频号", "com.tencent.mm", "com.tencent.mm.plugin.finder"),
                new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams pm = new LinearLayout.LayoutParams(0, -2, 1f);
        pm.leftMargin = Ui.dp(this, 10);
        pr1.addView(preset("B 站竖屏", "tv.danmaku.bili", "com.bilibili.video.story"), pm);
        c3.addView(pr1);

        LinearLayout pr2 = Ui.row(this);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(-1, -2);
        p2.topMargin = Ui.dp(this, 10);
        pr2.setLayoutParams(p2);
        pr2.addView(preset("抖音", "com.ss.android.ugc.aweme", ""),
                new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams pm2 = new LinearLayout.LayoutParams(0, -2, 1f);
        pm2.leftMargin = Ui.dp(this, 10);
        pr2.addView(preset("快手", "com.smile.gifmaker", ""), pm2);
        c3.addView(pr2);

        LinearLayout pr3 = Ui.row(this);
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(-1, -2);
        p3.topMargin = Ui.dp(this, 10);
        pr3.setLayoutParams(p3);
        pr3.addView(preset("B 站横版视频", "tv.danmaku.bili", "com.bilibili.ship.theseus.detail"),
                new LinearLayout.LayoutParams(0, -2, 1f));
        c3.addView(pr3);
        box.addView(c3);

        LinearLayout c2 = card();
        c2.addView(Ui.text(this, "规则", 16, Ui.INK, true));
        List<VideoRule> rules = st.videoRules();
        if (rules.isEmpty()) {
            TextView empty = Ui.text(this, "还没有规则。开采集，刷一遍，再回来从记录里挑一条建规则。", 12, Ui.INK2, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(this, 10);
            c2.addView(empty, lp);
        }
        for (VideoRule r : rules) {
            c2.addView(Ui.line(this));
            c2.addView(ruleRow(r));
        }
        box.addView(c2);
    }

    private TextView preset(String text, final String pkg, final String cls) {
        TextView b = Ui.ghost(this, text);
        b.setOnClickListener(v -> addPreset(pkg, cls, text));
        return b;
    }

    private void addPreset(String pkg, String cls, String name) {
        Store st = Store.get(this);
        for (VideoRule r : st.videoRules()) {
            if (r.pkg.equals(pkg) && r.cls.equals(cls)) {
                Toast.makeText(this, "已经有这条了", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        VideoRule r = new VideoRule();
        r.id = System.currentTimeMillis();
        r.pkg = pkg;
        r.cls = cls;
        r.threshold = st.videoDefault();
        st.putVideoRule(r);
        Toast.makeText(this, "已添加：" + name, Toast.LENGTH_SHORT).show();
        build();
    }

    private String hm(int m) {
        return String.format(java.util.Locale.CHINA, "%02d:%02d", m / 60, m % 60);
    }

    private void pickNight(final boolean isStart) {
        final Store st = Store.get(this);
        int m = isStart ? st.nightStart() : st.nightEnd();
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hour, int minute) {
                if (isStart) {
                    st.setNightStart(hour * 60 + minute);
                } else {
                    st.setNightEnd(hour * 60 + minute);
                }
                build();
            }
        }, m / 60, m % 60, true).show();
    }

    private View ruleRow(final VideoRule r) {
        LinearLayout row = Ui.row(this);
        LinearLayout col = Ui.col(this);
        col.addView(Ui.text(this, AppList.label(this, r.pkg) + (r.enabled ? "" : "（已停用）"), 15, Ui.INK, true));
        String cls = r.cls.length() == 0 ? "整个 app" : r.cls;
        String when = r.threshold <= 0 ? "进去就退" : (r.threshold + " 秒");
        col.addView(Ui.text(this, cls + "  ·  " + when + "  ·  强制停止", 11, Ui.INK2, false));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = Ui.ghost(this, "改");
        b.setOnClickListener(v -> edit(r));
        row.addView(b);
        row.setOnClickListener(v -> edit(r));
        return row;
    }

    private void edit(final VideoRule r) {
        LinearLayout wrap = Ui.col(this);
        int p = Ui.dp(this, 16);
        wrap.setPadding(p, p, p, p);

        wrap.addView(Ui.text(this, "秒数（0 = 进去立刻退）", 12, Ui.INK2, false));
        final EditText th = new EditText(this);
        th.setInputType(InputType.TYPE_CLASS_NUMBER);
        th.setText(String.valueOf(r.threshold));
        wrap.addView(th);

        wrap.addView(Ui.text(this, "判定之后", 12, Ui.INK2, false));
        TextView fixed = Ui.text(this, "强制停止该 app 的进程（固定，不可更改）", 13, Ui.INK, true);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(this, 4);
        wrap.addView(fixed, flp);
        if (!ShizukuHelper.ready()) {
            TextView need = Ui.text(this, "Shizuku 没连上，现在只能退回桌面。连上后才是真的杀进程。",
                    11, Ui.RED, false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
            nlp.topMargin = Ui.dp(this, 4);
            wrap.addView(need, nlp);
        }

        wrap.addView(Ui.text(this, "页面类名（留空表示整个 app 都算）", 12, Ui.INK2, false));
        final EditText cls = new EditText(this);
        cls.setText(r.cls);
        wrap.addView(cls);

        new AlertDialog.Builder(this)
                .setTitle(AppList.label(this, r.pkg))
                .setView(wrap)
                .setNegativeButton("取消", null)
                .setNeutralButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Store.get(VideoActivity.this).delVideoRule(r.id);
                        build();
                    }
                })
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            r.threshold = Math.max(0, Integer.parseInt(th.getText().toString().trim()));
                        } catch (Throwable ignored) {
                        }
                        r.action = 3;
                        r.cls = cls.getText().toString().trim();
                        Store.get(VideoActivity.this).putVideoRule(r);
                        build();
                    }
                })
                .show();
    }
}
