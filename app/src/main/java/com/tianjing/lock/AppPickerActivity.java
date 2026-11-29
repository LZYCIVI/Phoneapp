package com.tianjing.lock;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppPickerActivity extends BaseActivity {

    private final List<AppList.Item> all = new ArrayList<>();
    private final List<AppList.Item> shown = new ArrayList<>();
    private final Set<String> sel = new HashSet<>();
    private BaseAdapter adapter;
    private TextView counter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sel.addAll(Pick.tmp);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(0xFFF4F5F8);
        setContentView(root);
        applyInsets(root);

        LinearLayout top = Ui.row(this);
        int p = Ui.dp(this, 16);
        top.setPadding(p, Ui.dp(this, 10), p, Ui.dp(this, 6));
        TextView done = Ui.btn(this, "完成");
        done.setOnClickListener(v -> finishPick());
        top.addView(Ui.text(this, "选择 app", 20, 0xFF14161C, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(done);
        root.addView(top);

        EditText search = new EditText(this);
        search.setHint("搜索");
        search.setSingleLine(true);
        search.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(this, 12)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.leftMargin = p;
        slp.rightMargin = p;
        search.setLayoutParams(slp);
        search.setPadding(p, Ui.dp(this, 6), p, Ui.dp(this, 6));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        root.addView(search);

        counter = Ui.text(this, "加载中…", 12, 0xFF9AA1B4, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.leftMargin = p;
        clp.topMargin = Ui.dp(this, 6);
        counter.setLayoutParams(clp);
        root.addView(counter);

        adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View cv, ViewGroup parent) {
                return row(shown.get(i));
            }
        };

        ListView list = new ListView(this);
        list.setDividerHeight(0);
        list.setAdapter(adapter);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, 0, 1f);
        list.setLayoutParams(llp);
        root.addView(list);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppList.Item> items = AppList.launchable(AppPickerActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        all.clear();
                        all.addAll(items);
                        filter("");
                    }
                });
            }
        }).start();
    }

    private View row(final AppList.Item it) {
        int p = Ui.dp(this, 16);
        LinearLayout row = Ui.row(this);
        row.setPadding(p, Ui.dp(this, 8), p, Ui.dp(this, 8));

        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        if (it.icon != null) {
            iv.setImageDrawable(it.icon);
        } else {
            iv.setBackground(Ui.round(0xFFEBEDF3, Ui.dp(this, 8)));
        }
        row.addView(iv);

        LinearLayout col = Ui.col(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.leftMargin = Ui.dp(this, 12);
        col.setLayoutParams(clp);
        col.addView(Ui.text(this, it.label, 15, 0xFF14161C, false));
        col.addView(Ui.text(this, it.pkg, 11, 0xFF9AA1B4, false));
        row.addView(col);

        CheckBox cb = new CheckBox(this);
        cb.setChecked(sel.contains(it.pkg));
        cb.setClickable(false);
        cb.setFocusable(false);
        row.addView(cb);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sel.contains(it.pkg)) {
                    sel.remove(it.pkg);
                } else {
                    sel.add(it.pkg);
                }
                adapter.notifyDataSetChanged();
                updateCounter();
            }
        });
        return row;
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        shown.clear();
        for (AppList.Item it : all) {
            if (s.length() == 0
                    || it.label.toLowerCase().contains(s)
                    || it.pkg.toLowerCase().contains(s)) {
                shown.add(it);
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        updateCounter();
    }

    private void updateCounter() {
        if (counter == null) {
            return;
        }
        counter.setText("已选 " + sel.size() + " 个 · 共 " + all.size() + " 个");
    }

    private void finishPick() {
        Pick.tmp = new ArrayList<>(sel);
        setResult(RESULT_OK);
        finish();
    }

    @Override
    public void onBackPressed() {
        finishPick();
    }
}
