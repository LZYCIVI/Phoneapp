package com.tianjing.lock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Rule {

    public long id;
    public String name = "未命名";
    public boolean enabled = true;
    public int days = 0x7f;
    public int start = 22 * 60;
    public int end = 7 * 60;
    public List<String> apps = new ArrayList<>();

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("enabled", enabled);
            o.put("days", days);
            o.put("start", start);
            o.put("end", end);
            JSONArray a = new JSONArray();
            for (String p : apps) {
                a.put(p);
            }
            o.put("apps", a);
        } catch (Exception ignored) {
        }
        return o;
    }

    public static Rule from(JSONObject o) {
        Rule r = new Rule();
        r.id = o.optLong("id", 0);
        r.name = o.optString("name", "未命名");
        r.enabled = o.optBoolean("enabled", true);
        r.days = o.optInt("days", 0x7f);
        r.start = o.optInt("start", 22 * 60);
        r.end = o.optInt("end", 7 * 60);
        JSONArray a = o.optJSONArray("apps");
        if (a != null) {
            for (int i = 0; i < a.length(); i++) {
                String p = a.optString(i, "");
                if (p.length() > 0) {
                    r.apps.add(p);
                }
            }
        }
        return r;
    }

    public String daysText() {
        String[] n = {"一", "二", "三", "四", "五", "六", "日"};
        int cnt = 0;
        for (int i = 0; i < 7; i++) {
            if (((days >> i) & 1) == 1) {
                cnt++;
            }
        }
        if (cnt == 0) {
            return "未选";
        }
        if (cnt == 7) {
            return "每天";
        }
        if (cnt == 5 && (days & 0x1f) == 0x1f) {
            return "工作日";
        }
        if (cnt == 2 && (days & 0x60) == 0x60) {
            return "周末";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if (((days >> i) & 1) == 1) {
                if (sb.length() > 0) {
                    sb.append(" ");
                }
                sb.append(n[i]);
            }
        }
        return sb.toString();
    }

    public String timeText() {
        return String.format(java.util.Locale.CHINA, "%02d:%02d–%02d:%02d",
                start / 60, start % 60, end / 60, end % 60);
    }
}
