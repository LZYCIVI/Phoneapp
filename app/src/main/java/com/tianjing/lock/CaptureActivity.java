package com.tianjing.lock;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CaptureActivity extends BaseActivity {

    private final List<JSONObject> items = new ArrayList<>();
    private BaseAdapter adapter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        applyInsets(root);

        int p = Ui.dp(this, 16);
        LinearLayout top = Ui.row(this);
        top.setPadding(p, Ui.dp(this, 10), p, Ui.dp(this, 6));
        top.addView(Ui.num(this, "采集记录", 22, Ui.INK),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView copy = Ui.ghost(this, "复制");
        copy.setOnClickListener(v -> copyAll());
        top.addView(copy);
        TextView back = Ui.text(this, "返回", 13, Ui.INK2, false);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.leftMargin = Ui.dp(this, 12);
        back.setLayoutParams(blp);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        root.addView(top);

        root.addView(Ui.text(this, "点一条，就能用它的包名和类名建规则。", 12, Ui.INK2, false));

        adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return items.size();
            }

            @Override
            public Object getItem(int i) {
                return items.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View cv, ViewGroup parent) {
                return row(items.get(i));
            }
        };

        ListView list = new ListView(this);
        list.setDividerHeight(0);
        list.setAdapter(adapter);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, 0, 1f);
        llp.topMargin = Ui.dp(this, 8);
        list.setLayoutParams(llp);
        root.addView(list);

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        items.clear();
        JSONArray a = Store.get(this).captureLog();
        for (int i = a.length() - 1; i >= 0; i--) {
            JSONObject o = a.optJSONObject(i);
            if (o != null) {
                items.add(o);
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private View row(final JSONObject o) {
        int p = Ui.dp(this, 16);
        LinearLayout row = Ui.col(this);
        row.setPadding(p, Ui.dp(this, 8), p, Ui.dp(this, 8));

        String pkg = o.optString("p");
        String cls = o.optString("c");
        String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA)
                .format(new Date(o.optLong("t")));

        LinearLayout l1 = Ui.row(this);
        l1.addView(Ui.text(this, AppList.label(this, pkg), 14, Ui.INK, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        l1.addView(Ui.text(this, time, 11, Ui.INK3, false));
        row.addView(l1);
        row.addView(Ui.text(this, cls.length() == 0 ? pkg : cls, 11, Ui.INK2, false));

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(o.optString("p"), o.optString("c"));
            }
        });
        return row;
    }

    private void pick(final String pkg, final String cls) {
        if (pkg.length() == 0) {
            return;
        }
        String label = AppList.label(this, pkg);
        new AlertDialog.Builder(this)
                .setTitle("用这条建规则？")
                .setMessage(label + "\n" + (cls.length() == 0 ? "整个 app" : cls))
                .setNegativeButton("取消", null)
                .setPositiveButton("建规则", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        VideoRule r = new VideoRule();
                        r.id = System.currentTimeMillis();
                        r.pkg = pkg;
                        r.cls = cls;
                        r.threshold = Store.get(CaptureActivity.this).videoDefault();
                        Store.get(CaptureActivity.this).putVideoRule(r);
                        Toast.makeText(CaptureActivity.this, "已建规则，去列表里调参数", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .show();
    }

    private void copyAll() {
        StringBuilder sb = new StringBuilder();
        for (int i = items.size() - 1; i >= 0; i--) {
            JSONObject o = items.get(i);
            sb.append(new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date(o.optLong("t"))))
                    .append("  ").append(o.optString("p")).append("  ").append(o.optString("c"))
                    .append('\n');
        }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("天境采集", sb.toString()));
                Toast.makeText(this, "已复制 " + items.size() + " 条", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "复制失败", Toast.LENGTH_SHORT).show();
        }
    }
}
