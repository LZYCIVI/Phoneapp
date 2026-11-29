package com.tianjing.lock;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class FocusActivity extends BaseActivity {

    private final int[] opts = {15, 25, 45, 60, 90};
    private final TextView[] chips = new TextView[opts.length];
    private final List<String> apps = new ArrayList<>();
    private TextView appsBtn;
    private EditText custom;
    private int minutes = 25;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        apps.addAll(Store.get(this).focusApps());

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFFF4F5F8);
        LinearLayout box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p, p, p);
        sv.addView(box);
        setContentView(sv);
        applyInsets(sv);

        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "临时专注", 22, 0xFF14161C, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(head);

        box.addView(Ui.text(this, "马上锁一段时间，规则表不动。", 13, 0xFF6B7286, false));

        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(this, 16);
        row.setLayoutParams(rlp);
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, opts[i] + "", 15, 0xFF6B7286, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) {
                lp.leftMargin = Ui.dp(this, 6);
            }
            t.setLayoutParams(lp);
            t.setOnClickListener(v -> {
                minutes = opts[idx];
                custom.setText("");
                paint();
            });
            chips[i] = t;
            row.addView(t);
        }
        box.addView(row);

        LinearLayout cr = Ui.row(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = Ui.dp(this, 12);
        cr.setLayoutParams(clp);
        cr.addView(Ui.text(this, "或者自己填分钟数", 13, 0xFF6B7286, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        custom = new EditText(this);
        custom.setSingleLine(true);
        custom.setHint("如 120");
        custom.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        custom.setWidth(Ui.dp(this, 90));
        cr.addView(custom);
        box.addView(cr);

        box.addView(Ui.text(this, "专注期间放行哪些 app", 13, 0xFF6B7286, false));
        appsBtn = Ui.btn(this, "");
        appsBtn.setOnClickListener(v -> {
            Pick.tmp = new ArrayList<>(apps);
            startActivityForResult(new Intent(this, AppPickerActivity.class), 8);
        });
        box.addView(appsBtn);

        TextView start = Ui.btn(this, "开始专注");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 22);
        start.setLayoutParams(slp);
        start.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        start.setOnClickListener(v -> start());
        box.addView(start);

        Store st = Store.get(this);
        org.json.JSONObject f = st.focus();
        if (f != null && f.optLong("end", 0) > System.currentTimeMillis()) {
            TextView stop = Ui.text(this, "结束当前专注", 14, 0xFFC93030, false);
            stop.setGravity(Gravity.CENTER);
            stop.setPadding(0, Ui.dp(this, 18), 0, 0);
            stop.setOnClickListener(v -> {
                Store.get(this).clearFocus();
                Toast.makeText(this, "已结束", Toast.LENGTH_SHORT).show();
                finish();
            });
            box.addView(stop);
        }

        paint();
        refresh();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 8 && res == RESULT_OK) {
            apps.clear();
            apps.addAll(Pick.tmp);
            refresh();
        }
    }

    private void paint() {
        for (int i = 0; i < opts.length; i++) {
            boolean on = opts[i] == minutes;
            chips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF6B7286);
            chips[i].setBackground(on ? Ui.round(0xFF4C6FFF, Ui.dp(this, 9))
                    : Ui.round(0xFFEBEDF3, Ui.dp(this, 9)));
        }
    }

    private void refresh() {
        appsBtn.setText("选择 app（已选 " + apps.size() + " 个）");
    }

    private void start() {
        String c = custom.getText().toString().trim();
        if (c.length() > 0) {
            try {
                minutes = Integer.parseInt(c);
            } catch (Throwable ignored) {
            }
        }
        if (minutes <= 0) {
            Toast.makeText(this, "分钟数不对", Toast.LENGTH_SHORT).show();
            return;
        }
        if (apps.isEmpty()) {
            Toast.makeText(this, "没选 app 的话，除了电话短信设置全都挡住", Toast.LENGTH_LONG).show();
        }
        long now = System.currentTimeMillis();
        Store st = Store.get(this);
        st.setFocus(now, now + minutes * 60000L, apps);
        st.setFocusApps(apps);
        Toast.makeText(this, "开始专注 " + minutes + " 分钟", Toast.LENGTH_SHORT).show();
        finish();
    }
}
