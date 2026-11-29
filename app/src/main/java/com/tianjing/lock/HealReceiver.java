package com.tianjing.lock;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

/**
 * 被清掉之后的自愈：定期（和开机时）检查无障碍还开着没，能写就自己写回去，写不了就发通知。
 */
public class HealReceiver extends BroadcastReceiver {

    public static final String CH = "tianjing_health";
    private static final int NOTE_ID = 9001;

    @Override
    public void onReceive(Context c, Intent i) {
        schedule(c);
        boolean on = accEnabled(c);
        if (on) {
            cancelNote(c);
            return;
        }
        boolean fixed = tryHeal(c);
        if (fixed) {
            Store.get(c).addLog("HEAL", 0);
        }
        notifyUser(c, fixed);
    }

    public static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            Intent i = new Intent(c, HealReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(c, 1, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis() + 60000L, 10 * 60 * 1000L, pi);
        } catch (Throwable ignored) {
        }
    }

    public static String comp(Context c) {
        return c.getPackageName() + "/" + LockService.class.getName();
    }

    public static boolean accEnabled(Context c) {
        try {
            String s = Settings.Secure.getString(c.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(comp(c));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean canWrite(Context c) {
        try {
            return c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                    == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 有 WRITE_SECURE_SETTINGS 时把无障碍开关写回去。 */
    public static boolean tryHeal(Context c) {
        if (!canWrite(c)) {
            return false;
        }
        try {
            String cur = Settings.Secure.getString(c.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (cur == null) {
                cur = "";
            }
            if (cur.contains(comp(c))) {
                return true;
            }
            String next = cur.length() == 0 ? comp(c) : cur + ":" + comp(c);
            Settings.Secure.putString(c.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, next);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void notifyUser(Context c, boolean fixed) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH, "运行状态",
                        NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(ch);
            }
            Intent open = new Intent(c, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 2, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(c, CH);
            } else {
                b = new Notification.Builder(c);
            }
            b.setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setContentTitle(fixed ? "拦截已自动恢复" : "拦截已失效")
                    .setContentText(fixed
                            ? "无障碍被关掉了，天境已经重新打开。"
                            : "无障碍被关掉了，点这里重新开启。")
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(NOTE_ID, b.build());
        } catch (Throwable ignored) {
        }
    }

    static void cancelNote(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(NOTE_ID);
            }
        } catch (Throwable ignored) {
        }
    }
}
