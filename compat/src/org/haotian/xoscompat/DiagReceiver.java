package org.haotian.xoscompat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Temporary diagnostic entry for flashing/verification only. */
public class DiagReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String cmd = intent == null ? null : intent.getStringExtra("cmd");
        if (cmd == null || cmd.isEmpty()) return;
        if ("run".equals(cmd)) {
            cmd = "sh /data/local/tmp/diag-cmd.sh > /data/local/tmp/haotian-diag.txt 2>&1";
        }
        try {
            Process p = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            while (r.readLine() != null) { }
            r.close();
            p.waitFor();
        } catch (Throwable ignored) { }
    }
}
