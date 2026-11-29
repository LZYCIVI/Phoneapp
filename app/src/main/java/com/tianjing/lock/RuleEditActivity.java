package com.tianjing.lock;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.util.ArrayList;

public class RuleEditActivity extends BaseActivity {

    private Rule r;
    private EditText nameEt;
    private final TextView[] chips = new TextView[7];
    private TextView startBtn;
    private TextView endBtn;
    private TextView appsBtn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        long id = getIntent().getLongExtra("id", -1);
        Rule found = id > 0 ? Store.get(this).rule(id) : null;
        if (found != null) {
            r = Rule.from(found.toJson());
        } else {
            r = new Rule();
            r.id = System.currentTimeMillis();
        }
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFFF4F5F8);
        LinearLayout box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p, p, p);
        sv.addView(box);
        setContentView(sv);
        applyInsets(sv);
        build(box);
    }

    private void build(LinearLayout box) {
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "规则", 22, 0xFF14161C, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView save = Ui.btn(this, "保存");
        save.setOnClickListener(v -> save());
        head.addView(save);
        box.addView(head);

        box.addView(label("名称"));
        nameEt = new EditText(this);
        nameEt.setText(r.name);
        nameEt.setSingleLine(true);
        box.addView(nameEt);

        box.addView(label("哪几天"));
        LinearLayout row = Ui.row(this);
        String[] n = {"一", "二", "三", "四", "五", "六", "日"};
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            TextView t = Ui.text(this, n[i], 15, 0xFF6B7286, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) {
                lp.leftMargin = Ui.dp(this, 6);
            }
            t.setLayoutParams(lp);
            t.setOnClickListener(v -> {
                r.days ^= (1 << idx);
                paintChips();
            });
            chips[i] = t;
            row.addView(t);
        }
        box.addView(row);

        box.addView(label("几点到几点"));
        LinearLayout timeRow = Ui.row(this);
        startBtn = Ui.btn(this, "");
        startBtn.setOnClickListener(v -> pickTime(true));
        LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(0, -2, 1f);
        startBtn.setLayoutParams(t1);
        startBtn.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        timeRow.addView(startBtn);

        LinearLayout.LayoutParams t2 = new LinearLayout.LayoutParams(0, -2, 1f);
        t2.leftMargin = Ui.dp(this, 10);
        endBtn = Ui.btn(this, "");
        endBtn.setLayoutParams(t2);
        endBtn.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        endBtn.setOnClickListener(v -> pickTime(false));
        timeRow.addView(endBtn);
        box.addView(timeRow);
        box.addView(Ui.text(this, "结束时间早于开始时间，会自动算作跨夜。", 12, 0xFF9AA1B4, false));

        box.addView(label("锁定时放行哪些 app"));
        appsBtn = Ui.btn(this, "");
        appsBtn.setOnClickListener(v -> {
            Pick.tmp = new ArrayList<>(r.apps);
            startActivityForResult(new Intent(this, AppPickerActivity.class), 7);
        });
        box.addView(appsBtn);

        LinearLayout en = Ui.row(this);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.topMargin = Ui.dp(this, 18);
        en.setLayoutParams(elp);
        en.addView(Ui.text(this, "启用这条规则", 15, 0xFF14161C, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(r.enabled);
        sw.setOnCheckedChangeListener((v, on) -> r.enabled = on);
        en.addView(sw);
        box.addView(en);

        TextView del = Ui.text(this, "删除这条规则", 14, 0xFFC93030, false);
        del.setGravity(Gravity.CENTER);
        del.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 12));
        del.setOnClickListener(v -> confirmDelete());
        box.addView(del);

        paintChips();
        refresh();
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 13, 0xFF6B7286, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 18);
        t.setLayoutParams(lp);
        return t;
    }

    private void paintChips() {
        for (int i = 0; i < 7; i++) {
            boolean on = ((r.days >> i) & 1) == 1;
            chips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF6B7286);
            chips[i].setBackground(on ? Ui.round(0xFF2F6BFF, Ui.dp(this, 9))
                    : Ui.round(0xFFEBEDF3, Ui.dp(this, 9)));
        }
    }

    private void refresh() {
        startBtn.setText("开始 " + String.format(java.util.Locale.CHINA, "%02d:%02d", r.start / 60, r.start % 60));
        endBtn.setText("结束 " + String.format(java.util.Locale.CHINA, "%02d:%02d", r.end / 60, r.end % 60));
        appsBtn.setText("选择 app（已选 " + r.apps.size() + " 个）");
    }

    private void pickTime(final boolean isStart) {
        int min = isStart ? r.start : r.end;
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(TimePicker view, int hour, int minute) {
                if (isStart) {
                    r.start = hour * 60 + minute;
                } else {
                    r.end = hour * 60 + minute;
                }
                refresh();
            }
        }, min / 60, min % 60, true).show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 7 && res == RESULT_OK) {
            r.apps = new ArrayList<>(Pick.tmp);
            refresh();
        }
    }

    private void save() {
        String n = nameEt.getText().toString().trim();
        if (n.length() == 0) {
            Toast.makeText(this, "给规则起个名字", Toast.LENGTH_SHORT).show();
            return;
        }
        if (r.days == 0) {
            Toast.makeText(this, "至少选一天", Toast.LENGTH_SHORT).show();
            return;
        }
        r.name = n;
        Store.get(this).putRule(r);
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setMessage("删除「" + r.name + "」？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Store.get(RuleEditActivity.this).delRule(r.id);
                        finish();
                    }
                })
                .show();
    }
}
