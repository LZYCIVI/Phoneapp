package com.tianjing.lock;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Ui {

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    public static GradientDrawable stroke(int fill, int line, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        g.setStroke(Math.max(1, radius / 18), line);
        return g;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    public static TextView chip(Context c, CharSequence s) {
        TextView t = text(c, s, 15, 0xFF2F6BFF, true);
        t.setGravity(Gravity.CENTER);
        int p = dp(c, 10);
        t.setPadding(p, dp(c, 7), p, dp(c, 7));
        t.setBackground(round(0xFFEDF1FF, dp(c, 10)));
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static View gap(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dp)));
        return v;
    }

    public static String dur(long ms) {
        if (ms < 0) {
            ms = 0;
        }
        long sec = ms / 1000;
        if (sec >= 3600) {
            return (sec / 3600) + " 小时 " + ((sec % 3600) / 60) + " 分";
        }
        return String.format(java.util.Locale.CHINA, "%02d:%02d", sec / 60, sec % 60);
    }

    public static TextView btn(Context c, CharSequence s) {
        TextView t = text(c, s, 14, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, 14);
        int py = dp(c, 8);
        t.setPadding(px, py, px, py);
        t.setBackground(round(0xFF2F6BFF, dp(c, 10)));
        return t;
    }

    public static String clock(long ts) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ts);
        return String.format(java.util.Locale.CHINA, "%02d:%02d",
                c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
    }
}
