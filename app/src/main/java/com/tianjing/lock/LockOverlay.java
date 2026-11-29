package com.tianjing.lock;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 锁定期间盖在最上层的全屏页面。 */
public class LockOverlay extends LinearLayout {

    public interface Callback {
        void onRequest();

        void onCancel();

        void onConfirm();

        void onLaunch(String pkg);
    }

    private final LockService svc;
    private final Callback cb;
    private final TextView nameText;
    private final TextView remainText;
    private final TextView hintText;
    private final TextView infoText;
    private final TextView reqBtn;
    private final TextView confirmBtn;
    private final TextView cancelBtn;
    private final LinearLayout grid;
    private final ScrollView scroll;

    private Schedule sch;
    private String sig = "";

    public LockOverlay(LockService s, Callback cb) {
        super(s);
        this.svc = s;
        this.cb = cb;
        setOrientation(VERTICAL);
        setBackgroundColor(0xF212141A);
        int p = Ui.dp(s, 22);
        setPadding(p, Ui.dp(s, 56), p, Ui.dp(s, 26));

        TextView kicker = Ui.text(s, "锁定中", 13, 0xFF8C93A8, false);
        addView(kicker, wrap());

        nameText = Ui.text(s, "", 22, 0xFFFFFFFF, true);
        LinearLayout.LayoutParams nlp = wrap();
        nlp.topMargin = Ui.dp(s, 6);
        addView(nameText, nlp);

        remainText = Ui.text(s, "", 44, 0xFFFFFFFF, true);
        LinearLayout.LayoutParams rlp = wrap();
        rlp.topMargin = Ui.dp(s, 18);
        addView(remainText, rlp);

        hintText = Ui.text(s, "现在只能打开下面这些", 13, 0xFF8C93A8, false);
        LinearLayout.LayoutParams hlp = wrap();
        hlp.topMargin = Ui.dp(s, 8);
        addView(hintText, hlp);

        grid = Ui.col(s);
        scroll = new ScrollView(s);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(grid);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = Ui.dp(s, 18);
        addView(scroll, slp);

        infoText = Ui.text(s, "", 13, 0xFFFFD166, false);
        LinearLayout.LayoutParams ilp = wrap();
        ilp.topMargin = Ui.dp(s, 12);
        addView(infoText, ilp);

        int bp = Ui.dp(s, 14);
        confirmBtn = Ui.text(s, "确认解除", 16, 0xFFFFFFFF, true);
        confirmBtn.setGravity(Gravity.CENTER);
        confirmBtn.setPadding(bp, bp, bp, bp);
        confirmBtn.setBackground(Ui.round(0xFF2F6BFF, Ui.dp(s, 12)));
        confirmBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                cb.onConfirm();
            }
        });
        addView(confirmBtn, wrap());

        cancelBtn = Ui.text(s, "取消申请", 14, 0xFF9AA1B4, false);
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setPadding(bp, Ui.dp(s, 12), bp, Ui.dp(s, 12));
        cancelBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                cb.onCancel();
            }
        });
        addView(cancelBtn, wrap());

        reqBtn = Ui.text(s, "申请提前解除", 13, 0xFF6B7286, false);
        reqBtn.setGravity(Gravity.CENTER);
        reqBtn.setPadding(bp, Ui.dp(s, 12), bp, Ui.dp(s, 12));
        reqBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                cb.onRequest();
            }
        });
        addView(reqBtn, wrap());
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public void setSchedule(Schedule s) {
        sch = s;
        if (s == null) {
            return;
        }
        nameText.setText(s.name);
        StringBuilder sb = new StringBuilder();
        for (String a : s.apps) {
            sb.append(a).append('|');
        }
        String now = s.focus + "#" + s.endAt + "#" + sb;
        if (!now.equals(sig)) {
            sig = now;
            buildGrid(s.apps);
        }
    }

    private void buildGrid(List<String> apps) {
        grid.removeAllViews();
        if (apps.isEmpty()) {
            TextView t = Ui.text(getContext(), "没有放行任何 app", 14, 0xFF8C93A8, false);
            grid.addView(t);
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % 4 == 0) {
                row = Ui.row(getContext());
                LinearLayout.LayoutParams rlp = wrap();
                rlp.bottomMargin = Ui.dp(getContext(), 14);
                grid.addView(row, rlp);
            }
            row.addView(cell(apps.get(i)));
        }
        if (row != null) {
            while (row.getChildCount() < 4) {
                View filler = new View(getContext());
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, 1, 1f);
                row.addView(filler, flp);
            }
        }
    }

    private View cell(final String pkg) {
        Context c = getContext();
        LinearLayout box = Ui.col(c);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        box.setLayoutParams(blp);

        ImageView iv = new ImageView(c);
        Drawable d = AppList.icon(c, pkg);
        if (d != null) {
            iv.setImageDrawable(d);
        } else {
            iv.setBackground(Ui.round(0xFF2A2E3C, Ui.dp(c, 10)));
        }
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40));
        iv.setLayoutParams(ilp);
        box.addView(iv);

        TextView t = Ui.text(c, AppList.label(c, pkg), 10, 0xFFB9BFCE, false);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(c, 6);
        box.addView(t, tlp);

        box.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                cb.onLaunch(pkg);
            }
        });
        return box;
    }

    public void refresh(long now) {
        if (sch == null) {
            return;
        }
        long left = sch.endAt - now;
        if (left < 0) {
            left = 0;
        }
        remainText.setText(Ui.dur(left));
        hintText.setText("现在只能打开下面这些");

        long req = Store.get(getContext()).reqAt();
        if (req <= 0) {
            infoText.setVisibility(View.GONE);
            confirmBtn.setVisibility(View.GONE);
            cancelBtn.setVisibility(View.GONE);
            reqBtn.setVisibility(View.VISIBLE);
            return;
        }
        long need = svc.delayMs();
        long waited = now - req;
        if (waited >= need) {
            infoText.setVisibility(View.VISIBLE);
            infoText.setText("可以解除了。剩余 " + Ui.dur(left) + " 的锁定会被跳过，并记一次违约。");
            confirmBtn.setVisibility(View.VISIBLE);
            cancelBtn.setVisibility(View.VISIBLE);
            cancelBtn.setText("算了，继续锁着");
            reqBtn.setVisibility(View.GONE);
        } else {
            infoText.setVisibility(View.VISIBLE);
            infoText.setText("还要等 " + Ui.dur(need - waited) + " 才能解除。想反悔就现在取消。");
            confirmBtn.setVisibility(View.GONE);
            cancelBtn.setVisibility(View.VISIBLE);
            cancelBtn.setText("取消申请");
            reqBtn.setVisibility(View.GONE);
        }
    }
}
