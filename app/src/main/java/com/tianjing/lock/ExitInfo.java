package com.tianjing.lock;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 读系统记录的「上次进程是怎么没的」。
 * 能覆盖 Java 崩溃、原生崩溃、ANR、被系统杀内存——这些我们的异常捕获抓不到。
 */
public class ExitInfo {

    public static String last(Context c) {
        if (Build.VERSION.SDK_INT < 30) {
            return "";
        }
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) {
                return "";
            }
            List<ApplicationExitInfo> list =
                    am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 8);
            ApplicationExitInfo best = null;
            for (ApplicationExitInfo i : list) {
                if (best == null || i.getTimestamp() > best.getTimestamp()) {
                    best = i;
                }
            }
            if (best == null) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            sb.append(new SimpleDateFormat("MM-dd HH:mm:ss", Locale.CHINA)
                    .format(new Date(best.getTimestamp())))
                    .append("  ").append(reason(best.getReason()));
            String desc = best.getDescription();
            if (desc != null && desc.length() > 0) {
                sb.append('\n').append(desc);
            }
            sb.append("\n内存 PSS ").append(best.getPss() / 1024).append(" MB");
            String sub = subReason(best.getSubReason());
            if (sub.length() > 0) {
                sb.append(" · ").append(sub);
            }
            if (best.getReason() == ApplicationExitInfo.REASON_ANR
                    || best.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE) {
                String trace = read(best.getTraceInputStream());
                if (trace.length() > 0) {
                    sb.append("\n---\n").append(trace);
                }
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static String read(InputStream is) {
        if (is == null) {
            return "";
        }
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0 && bos.size() < 6000) {
                bos.write(buf, 0, n);
            }
            is.close();
            String s = bos.toString("UTF-8");
            if (s.length() > 2000) {
                s = s.substring(0, 2000) + "…";
            }
            return s;
        } catch (Throwable t) {
            return "";
        }
    }

    private static String subReason(int r) {
        switch (r) {
            case ApplicationExitInfo.SUBREASON_FORCE_STOP:
                return "被强行停止";
            case ApplicationExitInfo.SUBREASON_OOM_KILL:
                return "内存不足被杀";
            case ApplicationExitInfo.SUBREASON_KILL_BACKGROUND:
                return "后台被杀";
            case ApplicationExitInfo.SUBREASON_KILL_ALL_BG_EXCEPT:
                return "系统清理后台";
            case ApplicationExitInfo.SUBREASON_REMOVE_TASK:
                return "任务被划掉";
            case ApplicationExitInfo.SUBREASON_TOO_MANY_CACHED:
                return "缓存进程过多";
            case ApplicationExitInfo.SUBREASON_MEMORY_PRESSURE:
                return "内存压力";
            case ApplicationExitInfo.SUBREASON_EXCESSIVE_CPU:
                return "CPU 占用过高";
            case ApplicationExitInfo.SUBREASON_PACKAGE_UPDATE:
                return "应用更新";
            default:
                return "";
        }
    }

    private static String reason(int r) {
        switch (r) {
            case ApplicationExitInfo.REASON_CRASH:
                return "Java 崩溃";
            case ApplicationExitInfo.REASON_CRASH_NATIVE:
                return "原生崩溃";
            case ApplicationExitInfo.REASON_ANR:
                return "无响应（ANR）";
            case ApplicationExitInfo.REASON_LOW_MEMORY:
                return "内存不足被杀";
            case ApplicationExitInfo.REASON_USER_REQUESTED:
                return "被手动停止";
            case ApplicationExitInfo.REASON_SIGNALED:
                return "被信号杀死";
            case ApplicationExitInfo.REASON_EXIT_SELF:
                return "自己退出";
            case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE:
                return "启动初始化失败";
            case ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE:
                return "安装/更新导致";
            case ApplicationExitInfo.REASON_OTHER:
            default:
                return "其他原因(" + r + ")";
        }
    }
}
