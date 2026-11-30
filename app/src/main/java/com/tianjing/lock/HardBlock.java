package com.tianjing.lock;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 硬拦截：借 Shizuku 的 shell 权限，锁定期间直接 pm disable-user 掉白名单之外的应用。
 * 应用被禁用后连图标都点不开，不靠盖层。
 */
public class HardBlock {

    private static final ExecutorService EX = Executors.newSingleThreadExecutor();

    public static void apply(final Context c, final List<String> allowed, final Set<String> always) {
        final Context app = c.getApplicationContext();
        final List<String> allowCopy = new ArrayList<>(allowed);
        final Set<String> alwaysCopy = always == null ? new HashSet<String>() : new HashSet<>(always);
        EX.execute(new Runnable() {
            @Override
            public void run() {
                doApply(app, allowCopy, alwaysCopy);
            }
        });
    }

    private static void doApply(Context c, List<String> allowed, Set<String> always) {
        if (!ShizukuHelper.ready()) {
            return;
        }
        Store st = Store.get(c);
        Set<String> already = parsePackages(ShizukuHelper.exec("pm list packages -d"));
        List<String> targets = new ArrayList<>();
        for (AppList.Item it : AppList.launchable(c)) {
            String p = it.pkg;
            if (always.contains(p) || allowed.contains(p)) {
                continue;
            }
            if (already.contains(p) || st.disabledList().contains(p)) {
                continue;
            }
            if (!isUserApp(c, p)) {
                continue;
            }
            targets.add(p);
        }
        if (targets.isEmpty()) {
            return;
        }
        // 先记账再动手：万一中途出错，下次打开天境还能把它们恢复回来
        st.addDisabled(targets);
        StringBuilder sb = new StringBuilder();
        for (String p : targets) {
            sb.append("pm disable-user --user 0 ").append(p).append("; ");
        }
        ShizukuHelper.exec(sb.toString());
        st.addLog("HARD", targets.size());
    }

    public static void restore(final Context c) {
        final Context app = c.getApplicationContext();
        EX.execute(new Runnable() {
            @Override
            public void run() {
                doRestore(app);
            }
        });
    }

    private static void doRestore(Context c) {
        Store st = Store.get(c);
        List<String> list = st.disabledList();
        if (list.isEmpty() || !ShizukuHelper.ready()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String p : list) {
            sb.append("pm enable ").append(p).append("; ");
        }
        ShizukuHelper.exec(sb.toString());
        st.setDisabledList(new ArrayList<String>());
        st.addLog("RESTORE", list.size());
    }

    /** app 或服务启动时调用：当前没有锁定时，把上次遗留的禁用恢复掉。 */
    public static void repairIfNeeded(Context c) {
        if (!ShizukuHelper.ready()) {
            return;
        }
        if (Store.get(c).disabledList().isEmpty()) {
            return;
        }
        if (Schedule.current(c, System.currentTimeMillis()) == null) {
            restore(c);
        }
    }

    private static boolean isUserApp(Context c, String pkg) {
        try {
            ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
            int flags = ai.flags;
            if ((flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                return false;
            }
            if ((flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) {
                return false;
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Set<String> parsePackages(String out) {
        Set<String> s = new HashSet<>();
        if (out == null) {
            return s;
        }
        for (String line : out.split("\n")) {
            String t = line.trim();
            if (t.startsWith("package:")) {
                s.add(t.substring(8).trim());
            }
        }
        return s;
    }
}
