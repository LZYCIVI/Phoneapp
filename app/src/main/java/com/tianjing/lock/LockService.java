package com.tianjing.lock;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.List;
import java.util.Set;

public class LockService extends AccessibilityService {

    public static LockService inst;
    private static Runnable connListener;

    public static void setConnListener(Runnable r) {
        connListener = r;
    }

    private static void notifyConn() {
        Runnable r = connListener;
        if (r != null) {
            r.run();
        }
    }

    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private LockOverlay overlay;
    private Schedule cur;
    private String fg;
    private Set<String> always;
    private long prevWall;
    private long prevEl;
    private long lastHb;
    private long lastStep;
    private long appliedFor;
    private boolean repaired;
    private String lastCls = "";
    private VideoRule vhit;
    private long vSince;
    private long vCool;
    private VideoRule lastHitRule;
    private long lastHitAt;
    private long lastFireId;
    private long lastFireAt;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try {
                step();
            } catch (Throwable ignored) {
            }
            try {
                checkVideo(fg, lastCls);
            } catch (Throwable ignored) {
            }
            h.postDelayed(this, 1000);
        }
    };

    private final LockOverlay.Callback cb = new LockOverlay.Callback() {
        @Override
        public void onRequest() {
            Store.get(LockService.this).setReqAt(System.currentTimeMillis());
        }

        @Override
        public void onCancel() {
            Store.get(LockService.this).setReqAt(0);
        }

        @Override
        public void onConfirm() {
            Store st = Store.get(LockService.this);
            long now = System.currentTimeMillis();
            long end = cur != null ? cur.endAt : now;
            st.setUnlockUntil(end);
            st.setReqAt(0);
            st.addLog("EARLY", Math.max(0, end - now));
            hide();
        }

        @Override
        public void onLaunch(String pkg) {
            try {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    fg = pkg;
                }
            } catch (Throwable ignored) {
            }
            try {
                step();
            } catch (Throwable ignored) {
            }
        }
    };

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        inst = this;
        try {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        } catch (Throwable ignored) {
        }
        try {
            always = AppList.alwaysAllow(this);
        } catch (Throwable ignored) {
        }
        try {
            ShizukuHelper.init(this, null);
        } catch (Throwable ignored) {
        }
        try {
            HealReceiver.schedule(this);
            HealReceiver.cancelNote(this);
        } catch (Throwable ignored) {
        }
        try {
            checkGap();
        } catch (Throwable ignored) {
        }
        h.removeCallbacks(tick);
        h.post(tick);
        notifyConn();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null) {
            return;
        }
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            CharSequence p = e.getPackageName();
            String name = p == null ? null : p.toString();
            CharSequence cn = e.getClassName();
            String cls = cn == null ? "" : cn.toString();
            if (!ignore(name)) {
                fg = name;
                lastCls = cls;
                Store.get(this).addCapture("S", name, cls);
            }
            long now = System.currentTimeMillis();
            if (now - lastStep >= 150) {
                lastStep = now;
                try {
                    step();
                } catch (Throwable ignored) {
                }
            }
            try {
                checkVideo(fg, lastCls);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * 这些窗口不算「用户切到了别的 app」。
     * 遮罩自己也会产生窗口事件，不过滤的话会变成：显示遮罩 → 读到自己的包名 → 认为已放行 → 收起 → 再显示，屏幕一直闪。
     */
    private boolean ignore(String p) {
        if (p == null || p.length() == 0) {
            return true;
        }
        if (p.equals("android") || p.equals("com.android.systemui")) {
            return true;
        }
        return overlay != null && p.equals(getPackageName());
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Store st = Store.get(this);
        long now = System.currentTimeMillis();
        Schedule s = Schedule.current(this, now);
        if (s != null && st.unlockUntil() < now) {
            st.addLog("OFF", 0);
        }
        st.setHeartbeat(0);
        h.removeCallbacks(tick);
        hide();
        inst = null;
        notifyConn();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        h.removeCallbacks(tick);
        hide();
        inst = null;
        super.onDestroy();
    }

    /** 服务被强停后重新启动时，补记一次中断。 */
    private void checkGap() {
        Store st = Store.get(this);
        long prev = st.heartbeat();
        long now = System.currentTimeMillis();
        if (prev > 0 && now - prev > 120000) {
            if (Schedule.current(this, prev) != null || Schedule.current(this, now) != null) {
                st.addLog("GAP", now - prev);
            }
        }
        st.setHeartbeat(now);
        lastHb = now;
    }

    private void step() {
        long now = System.currentTimeMillis();
        long el = SystemClock.elapsedRealtime();
        Store st = Store.get(this);
        if (prevWall > 0 && Math.abs((now - prevWall) - (el - prevEl)) > 60000) {
            st.addLog("TIME", 0);
        }
        prevWall = now;
        prevEl = el;
        if (!repaired && ShizukuHelper.ready()) {
            repaired = true;
            HardBlock.repairIfNeeded(this);
        }
        if (now - lastHb > 30000) {
            st.setHeartbeat(now);
            lastHb = now;
        }
        if (!st.master()) {
            cur = null;
            hardOff(st);
            hide();
            return;
        }
        Schedule s = Schedule.current(this, now);
        if (s == null || st.unlockUntil() >= now) {
            cur = null;
            if (st.reqAt() > 0) {
                st.setReqAt(0);
            }
            hardOff(st);
            hide();
            return;
        }
        cur = s;
        hardOn(s);
        String p = foreground();
        if (p == null) {
            return;
        }
        if (allowed(p, s)) {
            hide();
            return;
        }
        show(s);
        if (overlay != null) {
            overlay.refresh(now);
        }
    }

    private String foreground() {        try {
            AccessibilityNodeInfo r = getRootInActiveWindow();
            if (r != null) {
                CharSequence cs = r.getPackageName();
                String s = cs == null ? null : cs.toString();
                if (!ignore(s)) {
                    fg = s;
                }
            }
        } catch (Throwable ignored) {
        }
        return fg;
    }

    private boolean allowed(String p, Schedule s) {
        if (p == null || p.length() == 0) {
            return true;
        }
        if (always == null) {
            always = AppList.alwaysAllow(this);
        }
        if (always.contains(p)) {
            return true;
        }
        for (String a : s.apps) {
            if (a.equals(p)) {
                return true;
            }
        }
        return false;
    }

    private boolean audioActive() {
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            return am != null && am.isMusicActive();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 控件、弹窗这类临时窗口：不代表「换了个页面」，可以沿用上一次判定。 */
    private static boolean isTransient(String cls) {
        if (cls == null || cls.length() == 0) {
            return true;
        }
        return cls.startsWith("android.widget.")
                || cls.startsWith("android.view.")
                || cls.startsWith("androidx.")
                || cls.startsWith("android.inputmethodservice.")
                || cls.equals("android");
    }

    /** 判断当前是不是在「刷视频」，连续超过阈值就执行动作。 */
    private void checkVideo(String pkg, String cls) {
        if (pkg == null || pkg.length() == 0) {
            return;
        }
        Store st = Store.get(this);
        VideoRule hit = null;
        VideoRule pkgRule = null;
        List<VideoRule> rules = st.videoRules();
        for (VideoRule r : rules) {
            if (!r.enabled || !r.pkg.equals(pkg)) {
                continue;
            }
            if (pkgRule == null) {
                pkgRule = r;
            }
            if (r.cls.length() > 0 && (cls == null || !cls.contains(r.cls))) {
                continue;
            }
            if (r.needAudio && !audioActive()) {
                continue;
            }
            hit = r;
            break;
        }
        long now = System.currentTimeMillis();

        if (hit != null) {
            lastHitRule = hit;
            lastHitAt = now;
        } else if (pkgRule != null && lastHitRule != null
                && lastHitRule.pkg.equals(pkg) && now - lastHitAt < 8000
                && isTransient(cls)) {
            // 只有控件/弹窗这类临时窗口才沿用上一次判定；真页面（Activity）不匹配就立刻清零
            hit = lastHitRule;
        }

        if (hit == null) {
            vhit = null;
            vSince = 0;
            return;
        }
        if (vhit == null || vhit.id != hit.id) {
            vhit = hit;
            vSince = now;
        }

        // 夜间，或者刚刚被踢过（2 分钟内再次进来）：立即执行，不看阈值
        boolean instant = Schedule.nightNow(this, now)
                || (lastFireId == hit.id && now - lastFireAt < 120000L);
        if (!instant && hit.threshold > 0 && now - vSince < hit.threshold * 1000L) {
            return;
        }
        long cool = Math.max(3000L, st.videoCool() * 1000L);
        if (now - vCool < cool) {
            return;
        }
        vCool = now;
        vSince = now;
        lastFireAt = now;
        lastFireId = hit.id;
        fire(hit);
    }

    private void fire(final VideoRule r) {
        Store.get(this).addLog("VIDEO", r.threshold);
        boolean killed = false;
        if (ShizukuHelper.ready()) {
            killed = true;
            final String pkg = r.pkg;
            // 强制停止放到后台线程：主线程不等它，立刻退回桌面，体感才是「秒退」
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        ShizukuHelper.exec("am force-stop " + pkg);
                    } catch (Throwable ignored) {
                    }
                }
            }).start();
        }
        performGlobalAction(GLOBAL_ACTION_HOME);
        try {
            Toast.makeText(this, killed
                    ? "已强制停止：" + AppList.label(this, r.pkg)
                    : "Shizuku 没连上，只退回桌面", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private void hardOn(Schedule s) {        Store st = Store.get(this);
        if (!st.hardMode() || !ShizukuHelper.ready()) {
            hardOff(st);
            return;
        }
        if (appliedFor != s.endAt) {
            appliedFor = s.endAt;
            HardBlock.apply(this, s.apps, always);
        }
    }

    private void hardOff(Store st) {
        if (appliedFor != 0) {
            appliedFor = 0;
            HardBlock.restore(this);
        }
    }

    private void show(Schedule s) {
        if (overlay != null) {
            overlay.setSchedule(s);
            return;
        }
        if (wm == null) {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        }
        Store.get(this).addLog("BLOCK", 0);
        LockOverlay o = new LockOverlay(this, cb);
        o.setSchedule(s);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        try {
            wm.addView(o, lp);
            overlay = o;
        } catch (Throwable t) {
            overlay = null;
        }
    }

    private void hide() {
        if (overlay == null) {
            return;
        }
        try {
            if (wm != null) {
                wm.removeView(overlay);
            }
        } catch (Throwable ignored) {
        }
        overlay = null;
    }

    /** 本次提前解除需要等待多久（含加价）。 */
    public long delayMs() {
        Store st = Store.get(this);
        int base = Math.max(1, st.delayMin());
        if (st.escalate()) {
            int n = Math.min(st.earlyCount7d(), 4);
            base = base * (1 << n);
            int cap = Math.max(st.delayMin(), st.penaltyMax());
            if (base > cap) {
                base = cap;
            }
        }
        return base * 60000L;
    }

    public String peekFg() {
        return fg;
    }

    public Schedule peekSchedule() {
        return cur;
    }
}
