package com.tianjing.lock;

import org.json.JSONObject;

/** 一条「刷视频」判定规则：哪个 app、哪个页面、连续多久、之后做什么。 */
public class VideoRule {

    public long id;
    public String pkg = "";
    /** 窗口类名里包含这段就算，留空表示只看包名 */
    public String cls = "";
    public int threshold = 180;
    /** 1 只提示 / 2 回桌面 / 3 强制停止 */
    public int action = 2;
    public boolean needAudio = false;
    public boolean enabled = true;

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("pkg", pkg);
            o.put("cls", cls);
            o.put("th", threshold);
            o.put("act", action);
            o.put("aud", needAudio);
            o.put("en", enabled);
        } catch (Exception ignored) {
        }
        return o;
    }

    public static VideoRule from(JSONObject o) {
        VideoRule r = new VideoRule();
        r.id = o.optLong("id", 0);
        r.pkg = o.optString("pkg", "");
        r.cls = o.optString("cls", "");
        r.threshold = o.optInt("th", 180);
        r.action = o.optInt("act", 2);
        r.needAudio = o.optBoolean("aud", false);
        r.enabled = o.optBoolean("en", true);
        return r;
    }

    public String actionText() {
        if (action == 1) {
            return "只提示";
        }
        if (action == 3) {
            return "强制停止";
        }
        return "回桌面";
    }
}
