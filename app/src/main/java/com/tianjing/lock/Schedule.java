package com.tianjing.lock;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** 判断「此刻是否锁定、锁到几点、能开哪些 app」。 */
public class Schedule {

    public long endAt;
    public String name = "";
    public boolean focus;
    public final List<String> apps = new ArrayList<>();

    public static Schedule current(Context c, long now) {
        Store st = Store.get(c);
        JSONObject f = st.focus();
        if (f != null) {
            long a = f.optLong("start", 0);
            long b = f.optLong("end", 0);
            if (now >= a && now < b) {
                Schedule s = new Schedule();
                s.focus = true;
                s.name = "临时专注";
                s.endAt = b;
                JSONArray arr = f.optJSONArray("apps");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        s.apps.add(arr.optString(i, ""));
                    }
                }
                return s;
            }
        }

        Schedule best = null;
        for (Rule r : st.rules()) {
            if (!r.enabled) {
                continue;
            }
            long e = windowEnd(r, now);
            if (e <= 0) {
                continue;
            }
            if (best == null) {
                best = new Schedule();
                best.name = r.name;
            } else if (!best.name.contains(r.name)) {
                best.name = best.name + " + " + r.name;
            }
            if (e > best.endAt) {
                best.endAt = e;
            }
            for (String p : r.apps) {
                if (!best.apps.contains(p)) {
                    best.apps.add(p);
                }
            }
        }
        return best;
    }

    /** 如果 now 落在该规则窗口内，返回窗口结束时间，否则返回 0。 */
    public static long windowEnd(Rule r, long now) {
        Calendar base = Calendar.getInstance();
        base.setTimeInMillis(now);
        for (int off = -1; off <= 0; off++) {
            Calendar d = (Calendar) base.clone();
            d.add(Calendar.DAY_OF_MONTH, off);
            d.set(Calendar.HOUR_OF_DAY, 0);
            d.set(Calendar.MINUTE, 0);
            d.set(Calendar.SECOND, 0);
            d.set(Calendar.MILLISECOND, 0);
            int idx = (d.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if (((r.days >> idx) & 1) == 0) {
                continue;
            }
            long dayStart = d.getTimeInMillis();
            long s = dayStart + r.start * 60000L;
            long e;
            if (r.end > r.start) {
                e = dayStart + r.end * 60000L;
            } else {
                e = dayStart + (r.end + 1440) * 60000L;
            }
            if (now >= s && now < e) {
                return e;
            }
        }
        return 0;
    }

    /** 夜间时段（可跨零点）。开始等于结束视为全天。 */
    public static boolean nightNow(Context c, long now) {
        Store st = Store.get(c);
        if (!st.nightOn()) {
            return false;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        int m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        int s = st.nightStart();
        int e = st.nightEnd();
        if (s == e) {
            return true;
        }
        if (s < e) {
            return m >= s && m < e;
        }
        return m >= s || m < e;
    }

    /** 下一次开始锁定的时间，找不到返回 0。 */
    public static long nextStart(Context c, long now) {
        Store st = Store.get(c);
        JSONObject f = st.focus();
        if (f != null) {
            long a = f.optLong("start", 0);
            long b = f.optLong("end", 0);
            if (now >= a && now < b) {
                return 0;
            }
        }
        long best = 0;
        Calendar base = Calendar.getInstance();
        base.setTimeInMillis(now);
        for (Rule r : st.rules()) {
            if (!r.enabled) {
                continue;
            }
            for (int off = 0; off <= 7; off++) {
                Calendar d = (Calendar) base.clone();
                d.add(Calendar.DAY_OF_MONTH, off);
                d.set(Calendar.HOUR_OF_DAY, 0);
                d.set(Calendar.MINUTE, 0);
                d.set(Calendar.SECOND, 0);
                d.set(Calendar.MILLISECOND, 0);
                int idx = (d.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                if (((r.days >> idx) & 1) == 0) {
                    continue;
                }
                long s = d.getTimeInMillis() + r.start * 60000L;
                if (s > now && (best == 0 || s < best)) {
                    best = s;
                }
                break;
            }
        }
        return best;
    }
}
