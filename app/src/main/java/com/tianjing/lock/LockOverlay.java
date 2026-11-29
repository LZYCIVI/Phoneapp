package com.tianjing.lock;

import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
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
    private final TextView infoText;
    private final TextView reqBtn;
    private final TextView confirmBtn;
    private final TextView cancelBtn;
    private final LinearLayout grid;

    private Schedule sch;
    private String sig = "";

    public LockOverlay(LockService s, Callback cb) {
        super(s);
        this.svc = s;
        this.cb = cb;
        setOrientation(VERTICAL);
        setBackground(Ui.gradient(0xFF12161F, 0xFF1D2432, 0));
        int p = Ui.dp(s, 24);
        setPadding(p, Ui.dp(s, 54), p, Ui.dp(s, 28));

        LinearLayout top = Ui.row(s);
        View d = new View(s);
        d.setBackground(Ui.oval(0xFFFF6B5E));
        d.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(s, 7), Ui.dp(s, 7)));
        top.addView(d);
        TextView tag = Ui.text(s, "锁定中", 12, 0xFF8C95AC, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.leftMargin = Ui.dp(s, 7);
        tag.setLayoutParams(tlp);
        top.addView(tag);
        top.addView(new View(s), new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(Ui.text(s, "天境", 12, 0xFF5C6478, true));
        addView(top);

        nameText = Ui.text(s, "", 19, 0xFFFFFFFF, true);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(s, 12);
        addView(nameText, nlp);

        TextView left = Ui.text(s, "还剩", 12, 0xFF7E879D, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.topMargin = Ui.dp(s, 28);
        addView(left, llp);

        remainText = Ui.text(s, "", 52, 0xFFFFFFFF, true);
        remainText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        remainText.setLetterSpacing(-0.03f);
        remainText.setIncludeFontPadding(false);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(s, 2);
        addView(remainText, rlp);

        View line = new View(s);
        line.setBackgroundColor(0xFF262D3D);
        LinearLayout.LayoutParams lnp = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(s, 0.8f)));
        lnp.topMargin = Ui.dp(s, 24);
        addView(line, lnp);

        TextView cap = Ui.text(s, "现在可以用", 12, 0xFF7E879D, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = Ui.dp(s, 18);
        addView(cap, clp);

        grid = Ui.col(s);
        ScrollView scroll = new ScrollView(s);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(grid);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1f);
        slp.topMargin = Ui.dp(s, 14);
        addView(scroll, slp);

        infoText = Ui.text(s, "", 12, 0xFFFFC65C, false);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
        ilp.topMargin = Ui.dp(s, 10);
        addView(infoText, ilp);

        confirmBtn = pill(s, "确认解除", true);
        confirmBtn.setOnClickListener(v -> cb.onConfirm());
        addView(confirmBtn, bottomLp(s, 4));

        cancelBtn = pill(s, "取消申请", false);
        cancelBtn.setTextColor(0xFF9AA3B8);
        cancelBtn.setOnClickListener(v -> cb.onCancel());
        addView(cancelBtn, bottomLp(s, 4));

        reqBtn = pill(s, "申请提前解除", false);
        reqBtn.setTextColor(0xFF7C8598);
        reqBtn.setTextSize(13);
        reqBtn.setOnClickListener(v -> cb.onRequest());
        addView(reqBtn, bottomLp(s, 6));
    }

    private LinearLayout.LayoutParams bottomLp(android.content.Context c, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(c, top);
        return lp;
    }

    private TextView pill(android.content.Context c, String text, boolean filled) {
        TextView t = Ui.text(c, text, 15, filled ? 0xFFFFFFFF : 0xFFB8C0D2, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 14));
        if (filled) {
            t.setBackground(Ui.round(Ui.BLUE, Ui.dp(c, 14)));
            Ui.touch(t, 0x40FFFFFF);
        } else {
            t.setBackground(Ui.round(0x00000000, Ui.dp(c, 14)));
        }
        return t;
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
            grid.addView(Ui.text(getContext(), "没有放行任何 app，除了电话短信和设置", 13, 0xFF7E879D, false));
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % 4 == 0) {
                row = Ui.row(getContext());
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = Ui.dp(getContext(), 16);
                grid.addView(row, rlp);
            }
            row.addView(cell(apps.get(i)));
        }
        if (row != null) {
            while (row.getChildCount() < 4) {
                row.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }
    }

    private View cell(final String pkg) {
        final android.content.Context c = getContext();
        LinearLayout box = Ui.col(c);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout holder = Ui.col(c);
        holder.setGravity(Gravity.CENTER);
        holder.setBackground(Ui.round(0xFF212837, Ui.dp(c, 16)));
        holder.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 52), Ui.dp(c, 52)));

        ImageView iv = new ImageView(c);
        Drawable dr = AppList.icon(c, pkg);
        if (dr != null) {
            iv.setImageDrawable(dr);
        } else {
            iv.setBackground(Ui.round(0xFF2C3446, Ui.dp(c, 10)));
        }
        holder.addView(iv, new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30)));
        box.addView(holder);

        TextView t = Ui.text(c, AppList.label(c, pkg), 10, 0xFFA9B2C8, false);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(c, 7);
        box.addView(t, tlp);

        box.setOnClickListener(v -> cb.onLaunch(pkg));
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
        infoText.setVisibility(View.VISIBLE);
        if (waited >= need) {
            infoText.setText("可以解除了，剩下 " + Ui.dur(left) + " 会跳过，记一次违约");
            confirmBtn.setVisibility(View.VISIBLE);
            cancelBtn.setVisibility(View.VISIBLE);
            cancelBtn.setText("算了，继续锁着");
            reqBtn.setVisibility(View.GONE);
        } else {
            infoText.setText("还要等 " + Ui.dur(need - waited) + " 才能解除");
            confirmBtn.setVisibility(View.GONE);
            cancelBtn.setVisibility(View.VISIBLE);
            cancelBtn.setText("取消申请");
            reqBtn.setVisibility(View.GONE);
        }
    }
}
