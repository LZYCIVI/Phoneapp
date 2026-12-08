package com.tianjing.lock;

import android.app.Application;

import java.io.PrintWriter;
import java.io.StringWriter;

public class TianJingApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    PrintWriter pw = new PrintWriter(sw);
                    e.printStackTrace(pw);
                    pw.flush();
                    String s = sw.toString();
                    if (s.length() > 3000) {
                        s = s.substring(0, 3000);
                    }
                    // 用 commit 而不是 apply：进程马上就没，异步写会丢
                    getSharedPreferences("tianjing", MODE_PRIVATE).edit()
                            .putString("lastcrash", s)
                            .putLong("lastcrash_at", System.currentTimeMillis())
                            .commit();
                } catch (Throwable ignored) {
                }
                if (prev != null) {
                    prev.uncaughtException(t, e);
                } else {
                    android.os.Process.killProcess(android.os.Process.myPid());
                    System.exit(1);
                }
            }
        });
    }
}
