package com.tianjing.lock;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.provider.Telephony;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AppList {

    public static class Item {
        public String pkg;
        public String label;
        public Drawable icon;
    }

    public static List<Item> launchable(Context c) {
        List<Item> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        PackageManager pm = c.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris;
        try {
            ris = pm.queryIntentActivities(i, 0);
        } catch (Throwable t) {
            return out;
        }
        for (ResolveInfo ri : ris) {
            ApplicationInfo ai = ri.activityInfo == null ? null : ri.activityInfo.applicationInfo;
            if (ai == null) {
                continue;
            }
            String pkg = ai.packageName;
            if (pkg == null || pkg.equals(c.getPackageName()) || seen.contains(pkg)) {
                continue;
            }
            seen.add(pkg);
            Item it = new Item();
            it.pkg = pkg;
            try {
                it.label = String.valueOf(ai.loadLabel(pm));
            } catch (Throwable t) {
                it.label = pkg;
            }
            try {
                it.icon = ai.loadIcon(pm);
            } catch (Throwable ignored) {
            }
            out.add(it);
        }
        final Collator col = Collator.getInstance(Locale.CHINA);
        Collections.sort(out, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                return col.compare(a.label, b.label);
            }
        });
        return out;
    }

    /** 任何时段都放行的包名：系统界面、桌面、输入法、电话短信、设置、本 app 自己。 */
    public static Set<String> alwaysAllow(Context c) {
        Set<String> s = new HashSet<>();
        s.add(c.getPackageName());
        s.add("android");
        s.add("com.android.systemui");
        s.add("com.android.permissioncontroller");
        s.add("com.google.android.permissioncontroller");
        s.add("com.android.packageinstaller");
        s.add("com.google.android.packageinstaller");
        s.add("com.android.settings");
        s.add("com.coloros.settings");
        s.add("com.oplus.settings");
        s.add("com.android.dialer");
        s.add("com.google.android.dialer");
        s.add("com.oplus.dialer");
        s.add("com.android.incallui");
        s.add("com.android.phone");
        PackageManager pm = c.getPackageManager();
        addResolved(s, pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
        addResolved(s, pm, new Intent(Intent.ACTION_DIAL));
        addResolved(s, pm, new Intent(Settings.ACTION_SETTINGS));
        try {
            String d = Telephony.Sms.getDefaultSmsPackage(c);
            if (d != null) {
                s.add(d);
            }
        } catch (Throwable ignored) {
        }
        try {
            InputMethodManager imm = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                for (InputMethodInfo imi : imm.getEnabledInputMethodList()) {
                    s.add(imi.getPackageName());
                }
            }
        } catch (Throwable ignored) {
        }
        return s;
    }

    private static void addResolved(Set<String> s, PackageManager pm, Intent i) {
        try {
            ResolveInfo ri = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName != null) {
                s.add(ri.activityInfo.packageName);
            }
        } catch (Throwable ignored) {
        }
    }

    public static String label(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return String.valueOf(ai.loadLabel(pm));
        } catch (Throwable t) {
            return pkg;
        }
    }

    public static Drawable icon(Context c, String pkg) {
        try {
            return c.getPackageManager().getApplicationIcon(pkg);
        } catch (Throwable t) {
            return null;
        }
    }
}
