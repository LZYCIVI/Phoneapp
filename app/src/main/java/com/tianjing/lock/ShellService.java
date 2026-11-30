package com.tianjing.lock;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * 跑在 Shizuku 提供的 shell 进程里（uid 2000），所以能执行 pm 之类的命令。
 * 由 Shizuku 负责启动，不在本 app 的进程里。
 */
public class ShellService extends IShell.Stub {

    @Override
    public String exec(String cmd) {
        StringBuilder sb = new StringBuilder();
        try {
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            int code = p.waitFor();
            sb.append("__EXIT__").append(code);
        } catch (Throwable t) {
            sb.append("__ERR__").append(t);
        }
        return sb.toString();
    }
}
