package com.tianjing.lock;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;

import rikka.shizuku.Shizuku;

/** 和 Shizuku 的连接：拿授权、起 shell 服务、执行命令。 */
public class ShizukuHelper {

    public interface Listener {
        void onShizukuState();
    }

    private static volatile IShell shell;
    private static Listener listener;
    private static Context app;
    private static boolean inited;
    private static boolean binding;

    private static Shizuku.UserServiceArgs args;

    private static synchronized Shizuku.UserServiceArgs args() {
        if (args == null) {
            try {
                args = new Shizuku.UserServiceArgs(
                        new ComponentName("com.tianjing.lock", ShellService.class.getName()))
                        .daemon(false)
                        .processNameSuffix("shell")
                        .debuggable(false)
                        .version(1)
                        .tag("tianjing-shell");
            } catch (Throwable t) {
                return null;
            }
        }
        return args;
    }

    private static final ServiceConnection CONN = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            shell = IShell.Stub.asInterface(service);
            binding = false;
            fire();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            shell = null;
            binding = false;
            fire();
        }
    };

    public static void init(Context c, Listener l) {
        app = c.getApplicationContext();
        listener = l;
        if (inited) {
            fire();
            return;
        }
        inited = true;
        try {
            Shizuku.addBinderReceivedListenerSticky(new Shizuku.OnBinderReceivedListener() {
                @Override
                public void onBinderReceived() {
                    fire();
                    bind();
                }
            });
            Shizuku.addBinderDeadListener(new Shizuku.OnBinderDeadListener() {
                @Override
                public void onBinderDead() {
                    shell = null;
                    fire();
                }
            });
            Shizuku.addRequestPermissionResultListener(new Shizuku.OnRequestPermissionResultListener() {
                @Override
                public void onRequestPermissionResult(int requestCode, int grantResult) {
                    fire();
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        bind();
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        bind();
    }

    public static boolean installed() {
        try {
            return app != null
                    && app.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean available() {
        try {
            return Shizuku.pingBinder() && !Shizuku.isPreV11();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean granted() {
        try {
            return available() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean ready() {
        return shell != null;
    }

    public static void bind() {
        if (!granted() || binding) {
            return;
        }
        Shizuku.UserServiceArgs a = args();
        if (a == null) {
            return;
        }
        binding = true;
        try {
            Shizuku.bindUserService(a, CONN);
        } catch (Throwable t) {
            binding = false;
        }
    }

    public static void request() {
        try {
            Shizuku.requestPermission(1001);
        } catch (Throwable ignored) {
        }
    }

    public static String exec(String cmd) {
        IShell s = shell;
        if (s == null) {
            return null;
        }
        try {
            return s.exec(cmd);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String statusText(Context c) {
        if (!installed()) {
            return "没装 Shizuku";
        }
        if (!available()) {
            return "Shizuku 没运行";
        }
        if (!granted()) {
            return "Shizuku 已运行，等授权";
        }
        if (!ready()) {
            return "已授权，正在连接";
        }
        return "已连接";
    }

    private static void fire() {
        Listener l = listener;
        if (l != null) {
            l.onShizukuState();
        }
    }
}
