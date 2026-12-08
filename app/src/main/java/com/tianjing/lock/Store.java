package com.tianjing.lock;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class Store {

    private static Store inst;
    private final SharedPreferences sp;

    public static Store get(Context c) {
        if (inst == null) {
            inst = new Store(c.getApplicationContext());
        }
        return inst;
    }

    private Store(Context c) {
        sp = c.getSharedPreferences("tianjing", Context.MODE_PRIVATE);
    }

    // ---------------- 规则 ----------------

    public List<Rule> rules() {
        List<Rule> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("rules", "[]"));
            for (int i = 0; i < a.length(); i++) {
                out.add(Rule.from(a.getJSONObject(i)));
            }
        } catch (Exception ignored) {
        }
        Collections.sort(out, new Comparator<Rule>() {
            @Override
            public int compare(Rule x, Rule y) {
                return Long.compare(x.id, y.id);
            }
        });
        return out;
    }

    public void saveRules(List<Rule> rs) {
        JSONArray a = new JSONArray();
        for (Rule r : rs) {
            a.put(r.toJson());
        }
        sp.edit().putString("rules", a.toString()).apply();
    }

    public Rule rule(long id) {
        for (Rule r : rules()) {
            if (r.id == id) {
                return r;
            }
        }
        return null;
    }

    public void putRule(Rule r) {
        List<Rule> rs = rules();
        boolean hit = false;
        for (int i = 0; i < rs.size(); i++) {
            if (rs.get(i).id == r.id) {
                rs.set(i, r);
                hit = true;
            }
        }
        if (!hit) {
            rs.add(r);
        }
        saveRules(rs);
    }

    public void delRule(long id) {
        List<Rule> rs = rules();
        Iterator<Rule> it = rs.iterator();
        while (it.hasNext()) {
            if (it.next().id == id) {
                it.remove();
            }
        }
        saveRules(rs);
    }

    // ---------------- 临时专注 ----------------

    public JSONObject focus() {
        try {
            String s = sp.getString("focus", "");
            if (s.length() == 0) {
                return null;
            }
            return new JSONObject(s);
        } catch (Exception e) {
            return null;
        }
    }

    public void setFocus(long start, long end, List<String> apps) {
        JSONObject o = new JSONObject();
        try {
            o.put("start", start);
            o.put("end", end);
            o.put("apps", toArr(apps));
        } catch (Exception ignored) {
        }
        sp.edit().putString("focus", o.toString()).apply();
    }

    public void clearFocus() {
        sp.edit().remove("focus").apply();
    }

    public List<String> focusApps() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("focusApps", "[]"));
            for (int i = 0; i < a.length(); i++) {
                out.add(a.getString(i));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void setFocusApps(List<String> a) {
        sp.edit().putString("focusApps", toArr(a).toString()).apply();
    }

    private static JSONArray toArr(List<String> a) {
        JSONArray arr = new JSONArray();
        for (String s : a) {
            arr.put(s);
        }
        return arr;
    }

    // ---------------- 设置 ----------------

    public boolean master() {
        return sp.getBoolean("master", true);
    }

    public void setMaster(boolean b) {
        sp.edit().putBoolean("master", b).apply();
    }

    public int delayMin() {
        return sp.getInt("delay", 10);
    }

    public void setDelayMin(int v) {
        sp.edit().putInt("delay", Math.max(1, Math.min(60, v))).apply();
    }

    public boolean escalate() {
        return sp.getBoolean("esc", true);
    }

    public void setEscalate(boolean b) {
        sp.edit().putBoolean("esc", b).apply();
    }

    public int penaltyMax() {
        return sp.getInt("pmax", 30);
    }

    public void setPenaltyMax(int v) {
        sp.edit().putInt("pmax", Math.max(1, Math.min(120, v))).apply();
    }

    // ---------------- 解锁状态 ----------------

    public long unlockUntil() {
        return sp.getLong("uuntil", 0);
    }

    public void setUnlockUntil(long t) {
        sp.edit().putLong("uuntil", t).apply();
    }

    public long reqAt() {
        return sp.getLong("reqat", 0);
    }

    public void setReqAt(long t) {
        sp.edit().putLong("reqat", t).apply();
    }

    public long heartbeat() {
        return sp.getLong("hb", 0);
    }

    // ---------------- 硬拦截 ----------------

    public boolean hardMode() {
        return sp.getBoolean("hard", false);
    }

    public void setHardMode(boolean b) {
        sp.edit().putBoolean("hard", b).apply();
    }

    public List<String> disabledList() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("disabled", "[]"));
            for (int i = 0; i < a.length(); i++) {
                out.add(a.getString(i));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void setDisabledList(List<String> l) {
        sp.edit().putString("disabled", toArr(l).toString()).apply();
    }

    public void addDisabled(List<String> add) {
        List<String> cur = disabledList();
        for (String p : add) {
            if (!cur.contains(p)) {
                cur.add(p);
            }
        }
        setDisabledList(cur);
    }

    // ---------------- 采集 ----------------

    public boolean capture() {
        return sp.getBoolean("capmode", false);
    }

    public void setCapture(boolean b) {
        sp.edit().putBoolean("capmode", b).apply();
    }

    public JSONArray captureLog() {
        try {
            return new JSONArray(sp.getString("caplog", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public void addCapture(String type, String pkg, String cls) {
        if (!capture()) {
            return;
        }
        try {
            JSONArray a = captureLog();
            long now = System.currentTimeMillis();
            if (a.length() > 0) {
                JSONObject last = a.optJSONObject(a.length() - 1);
                if (last != null && pkg.equals(last.optString("p"))
                        && cls.equals(last.optString("c"))
                        && now - last.optLong("t") < 1500) {
                    return;
                }
            }
            JSONObject o = new JSONObject();
            o.put("t", now);
            o.put("ty", type);
            o.put("p", pkg);
            o.put("c", cls);
            a.put(o);
            while (a.length() > 400) {
                a.remove(0);
            }
            sp.edit().putString("caplog", a.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public void clearCapture() {
        sp.edit().remove("caplog").apply();
    }

    // ---------------- 短视频规则 ----------------

    public int videoDefault() {
        return sp.getInt("vdef", 180);
    }

    public void setVideoDefault(int v) {
        sp.edit().putInt("vdef", Math.max(0, Math.min(3600, v))).apply();
    }

    public int videoCool() {
        return sp.getInt("vcool", 0);
    }

    public void setVideoCool(int v) {
        sp.edit().putInt("vcool", Math.max(0, Math.min(600, v))).apply();
    }

    public boolean nightOn() {
        return sp.getBoolean("night", false);
    }

    public void setNightOn(boolean b) {
        sp.edit().putBoolean("night", b).apply();
    }

    public int nightStart() {
        return sp.getInt("nstart", 22 * 60 + 30);
    }

    public void setNightStart(int m) {
        sp.edit().putInt("nstart", Math.max(0, Math.min(1439, m))).apply();
    }

    public int nightEnd() {
        return sp.getInt("nend", 6 * 60);
    }

    public void setNightEnd(int m) {
        sp.edit().putInt("nend", Math.max(0, Math.min(1439, m))).apply();
    }

    public List<VideoRule> videoRules() {        List<VideoRule> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("vrules", "[]"));
            for (int i = 0; i < a.length(); i++) {
                out.add(VideoRule.from(a.getJSONObject(i)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void saveVideoRules(List<VideoRule> l) {
        JSONArray a = new JSONArray();
        for (VideoRule r : l) {
            a.put(r.toJson());
        }
        sp.edit().putString("vrules", a.toString()).apply();
    }

    public void putVideoRule(VideoRule r) {
        List<VideoRule> l = videoRules();
        boolean hit = false;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).id == r.id) {
                l.set(i, r);
                hit = true;
            }
        }
        if (!hit) {
            l.add(r);
        }
        saveVideoRules(l);
    }

    public void delVideoRule(long id) {
        List<VideoRule> l = videoRules();
        Iterator<VideoRule> it = l.iterator();
        while (it.hasNext()) {
            if (it.next().id == id) {
                it.remove();
            }
        }
        saveVideoRules(l);
    }

    public void setHeartbeat(long t) {
        sp.edit().putLong("hb", t).apply();
    }

    // ---------------- 记录 ----------------

    public JSONArray log() {
        try {
            return new JSONArray(sp.getString("log", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public void addLog(String type, long ms) {
        try {
            JSONArray a = log();
            long now = System.currentTimeMillis();
            if (!type.equals("EARLY")) {
                for (int i = a.length() - 1; i >= 0; i--) {
                    JSONObject o = a.optJSONObject(i);
                    if (o != null && type.equals(o.optString("type")) && now - o.optLong("t") < 60000) {
                        return;
                    }
                }
            }
            JSONObject o = new JSONObject();
            o.put("t", now);
            o.put("type", type);
            o.put("ms", ms);
            a.put(o);
            while (a.length() > 300) {
                a.remove(0);
            }
            sp.edit().putString("log", a.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public int count7d(String type) {
        int n = 0;
        long now = System.currentTimeMillis();
        JSONArray a = log();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) {
                continue;
            }
            if (!type.equals(o.optString("type"))) {
                continue;
            }
            if (now - o.optLong("t") <= 7L * 24 * 3600 * 1000) {
                n++;
            }
        }
        return n;
    }

    public int earlyCount7d() {
        return count7d("EARLY");
    }

    public void clearLog() {
        sp.edit().remove("log").apply();
    }
}
