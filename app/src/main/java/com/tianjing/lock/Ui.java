package com.tianjing.lock;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class Ui {

    public static final int BG = 0xFFF4F6FA;
    public static final int INK = 0xFF101319;
    public static final int INK2 = 0xFF6A7185;
    public static final int INK3 = 0xFFA3A9B8;
    public static final int BLUE = 0xFF4C6FFF;
    public static final int BLUE_DEEP = 0xFF3A5BE0;
    public static final int BLUE_SOFT = 0xFFEDF1FF;
    public static final int LINE = 0xFFEFF1F7;
    public static final int GREEN = 0xFF16A06A;
    public static final int RED = 0xFFE0483C;
    public static final int DARK = 0xFF12151E;
    public static final int DARK2 = 0xFF1C2230;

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

    public static GradientDrawable roundStroke(int fill, int radius, int lineWidth, int line) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        g.setStroke(lineWidth, line);
        return g;
    }

    public static GradientDrawable gradient(int top, int bottom, int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        g.setCornerRadius(radius);
        return g;
    }

    public static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setLineSpacing(dp(c, 2), 1f);
        return t;
    }

    public static TextView num(Context c, CharSequence s, float sp, int color) {
        TextView t = text(c, s, sp, color, true);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setLetterSpacing(-0.02f);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView chip(Context c, CharSequence s) {
        TextView t = text(c, s, 15, BLUE, true);
        t.setGravity(Gravity.CENTER);
        int p = dp(c, 10);
        t.setPadding(p, dp(c, 7), p, dp(c, 7));
        t.setBackground(round(BLUE_SOFT, dp(c, 10)));
        return t;
    }

    /** 实心主按钮 */
    public static TextView btn(Context c, CharSequence s) {
        TextView t = text(c, s, 14, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, 18);
        int py = dp(c, 10);
        t.setPadding(px, py, px, py);
        t.setBackground(round(BLUE, dp(c, 12)));
        touch(t, 0x40FFFFFF);
        return t;
    }

    /** 描边次按钮 */
    public static TextView ghost(Context c, CharSequence s) {
        TextView t = text(c, s, 14, BLUE, true);
        t.setGravity(Gravity.CENTER);
        int px = dp(c, 16);
        int py = dp(c, 9);
        t.setPadding(px, py, px, py);
        t.setBackground(roundStroke(0xFFF7F8FC, dp(c, 10), dp(c, 1), 0xFFE3E7F2));
        touch(t, 0x1F4C6FFF);
        return t;
    }

    /** 给已有背景加上点击水波纹 */
    public static void touch(View v, int rippleColor) {
        Drawable bg = v.getBackground();
        if (bg == null) {
            return;
        }
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, null));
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

    public static View line(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 0.8f)));
        lp.topMargin = dp(c, 12);
        lp.bottomMargin = dp(c, 12);
        v.setLayoutParams(lp);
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
        return String.format(Locale.CHINA, "%02d:%02d", sec / 60, sec % 60);
    }

    public static String clock(long ts) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ts);
        return String.format(Locale.CHINA, "%02d:%02d",
                c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
    }
}
