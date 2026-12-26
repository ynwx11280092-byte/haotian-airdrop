package org.haotian.xoscompat;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/** 打开「与 Apple 设备互传」页面：优先 MiShare 进程内广播，其次 root 启动 CTA 门控页。 */
final class AirDropOpener {
    static final String ACTION_OPEN = "org.haotian.xoscompat.action.OPEN_AIRDROP";

    private AirDropOpener() {}

    /** 接收：打开 MiShareAirDropSettingActivity（经由 CTA 门控）。 */
    static void openReceive(final Context c) {
        open(c);
    }

    /** 发送：把分享内容广播给 MiShare 进程，由 Hook 启动 AIRDROP_SHARE_GATE。 */
    static void openSend(final Context c, final Intent source) {
        try {
            Intent b = new Intent(ACTION_OPEN);
            b.setPackage("com.miui.mishare.connectivity");
            if (source != null) {
                if (source.getClipData() != null) b.setClipData(source.getClipData());
                if (source.getData() != null) b.setData(source.getData());
                if (source.getType() != null) b.setType(source.getType());
                b.putExtra("com.haotian.source_action", source.getAction());
                if (source.getExtras() != null) {
                    b.putExtra("com.miui.mishare.extra.AIRDROP_SHARE_EXTRAS",
                            new android.os.Bundle(source.getExtras()));
                }
                b.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            c.sendBroadcast(b);
        } catch (Throwable ignored) { }
        // 广播无人接收（MiShare 进程未运行）时，用 root 直接拉起分享门控流程
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1500);
                    openSendViaRoot(source);
                } catch (Throwable ignored) { }
            }
        }).start();
    }

    /** MiShare 空闲时会把 AirDrop 分享组件禁用；分享兜底入口先用 root 把它重新启用。 */
    static boolean enableShareEntryViaRoot() {
        String cmd = "pm enable --user 0 com.miui.mishare.connectivity/"
                + "com.xiaomi.sharop.AirDropShareTrampolineActivity >/dev/null 2>&1;"
                + " echo SHARE_ENTRY_OK";
        String out = runRootResult(cmd);
        boolean ok = out.contains("SHARE_ENTRY_OK");
        Log.i("HaotianBle", "enableShareEntryViaRoot ok=" + ok);
        return ok;
    }

    private static void openSendViaRoot(Intent source) {
        try {
            String uri = firstUri(source);
            if (uri == null) return;
            String type = source.getType() == null ? "*/*" : source.getType();
            String cmd = "if dumpsys activity activities 2>/dev/null | grep -qE '(topResumedActivity|ResumedActivity).*(AirDropShareDialogActivity|MiShareAirDropSettingActivity)';"
                    + " then exit 0; fi;"
                    + " am start -a android.intent.action.SEND -t " + type
                    + " -d '" + uri + "' -n com.miui.mishare.connectivity/com.xiaomi.sharop.AirDropShareTrampolineActivity"
                    + " --ez org.haotian.xoscompat.SKIP_CHOOSER true --grant-read-uri-permission"
                    + " >/dev/null 2>&1";
            runRoot(cmd);
        } catch (Throwable ignored) { }
    }

    private static String firstUri(Intent source) {
        try {
            if (source == null) return null;
            if (source.getClipData() != null && source.getClipData().getItemCount() > 0) {
                android.net.Uri u = source.getClipData().getItemAt(0).getUri();
                return u == null ? null : u.toString();
            }
            if (source.getData() != null) return source.getData().toString();
            if (source.hasExtra(Intent.EXTRA_STREAM)) {
                Object o = source.getExtras().get(Intent.EXTRA_STREAM);
                if (o instanceof android.net.Uri) return o.toString();
                if (o instanceof java.util.ArrayList && !((java.util.ArrayList) o).isEmpty()) {
                    Object first = ((java.util.ArrayList) o).get(0);
                    if (first instanceof android.net.Uri) return first.toString();
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static void runRoot(String cmd) {
        String[] paths = {"su", "/system/bin/su", "/system/xbin/su", "/debug_ramdisk/su", "/data/adb/ksu/bin/su"};
        for (String su : paths) {
            try {
                Process p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
                java.io.BufferedReader r = new java.io.BufferedReader(
                        new java.io.InputStreamReader(p.getInputStream()));
                while (r.readLine() != null) { }
                r.close();
                if (!p.waitFor(15, TimeUnit.SECONDS)) { p.destroy(); continue; }
                if (p.exitValue() == 0) return;
            } catch (Throwable ignored) { }
        }
    }

    /** 非阻塞：先广播，再延迟 root 兜底。 */
    static void open(final Context c) {
        try {
            Intent open = new Intent(ACTION_OPEN);
            open.setPackage("com.miui.mishare.connectivity");
            c.sendBroadcast(open);
        } catch (Throwable ignored) { }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1200);
                    openViaRoot();
                } catch (Throwable ignored) { }
            }
        }).start();
    }

    /** 长按磁贴：打开接收页，并主动拉起接收会话。 */
    static boolean openReceiveAndWait(Context c) {
        try {
            Intent open = new Intent(ACTION_OPEN);
            open.setPackage("com.miui.mishare.connectivity");
            c.sendBroadcast(open);
        } catch (Throwable ignored) { }
        try { Thread.sleep(400); } catch (InterruptedException ignored) { }

        String pkg = "com.miui.mishare.connectivity";
        String page = "com.miui.mishare.activity.MiShareAirDropSettingActivity";
        String gate = "com.miui.mishare.activity.AirDropCtaGateActivity";
        String pageTop = "dumpsys activity activities 2>/dev/null | grep -qE "
                + "'(topResumedActivity|ResumedActivity).*" + page + "'";
        String cmd =
                "if " + pageTop + "; then :; else"
                + " am start -a com.miui.mishare.action.AIRDROP_SETTING_GATE -n " + pkg + "/" + gate
                + " >/dev/null 2>&1; sleep 1.2;"
                + " if " + pageTop + "; then :; else"
                + "  am start -n " + pkg + "/" + page + " >/dev/null 2>&1; sleep 1.0;"
                + " fi;"
                + "fi;"
                + "am startservice -a com.miui.mishare.action.AIRDROP_FORCE_START_RECEIVE -n "
                + pkg + "/com.miui.mishare.connectivity.MiShareService >/dev/null 2>&1;"
                + "sleep 1.0;"
                + "if " + pageTop + "; then echo PAGE_OK; else echo PAGE_FAIL; fi";
        String out = runRootResult(cmd);
        boolean ok = out.contains("PAGE_OK");
        Log.i("HaotianBle", "openReceiveAndWait ok=" + ok + " out=" + out);
        return ok;
    }

    /** 执行 root 命令并读取标准输出；用标记判断，避免 am 返回非 0 被误判失败。 */
    private static String runRootResult(String cmd) {
        String[] paths = {"su", "/system/bin/su", "/system/xbin/su",
                "/debug_ramdisk/su", "/data/adb/ksu/bin/su"};
        for (String su : paths) {
            try {
                Process p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
                StringBuilder sb = new StringBuilder();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String line;
                while ((line = r.readLine()) != null) sb.append(line).append('\n');
                r.close();
                if (!p.waitFor(20, TimeUnit.SECONDS)) { p.destroy(); continue; }
                return sb.toString();
            } catch (Throwable ignored) { }
        }
        return "";
    }

    /** root 命令：优先 CTA 门控页（官方授权流程），失败再直开设置页。 */
    static void openViaRoot() {
        String cmd = "if dumpsys activity activities 2>/dev/null | grep -qE '(topResumedActivity|ResumedActivity).*(AirDropCtaGateActivity|MiShareAirDropSettingActivity)';"
                + " then exit 0;"
                + " am start -a com.miui.mishare.action.AIRDROP_SETTING_GATE"
                + " -n com.miui.mishare.connectivity/com.miui.mishare.activity.AirDropCtaGateActivity >/dev/null 2>&1 ||"
                + " am start -n com.miui.mishare.connectivity/com.miui.mishare.activity.MiShareAirDropSettingActivity"
                + " >/dev/null 2>&1";
        String[] paths = {"su", "/system/bin/su", "/system/xbin/su", "/debug_ramdisk/su", "/data/adb/ksu/bin/su"};
        for (String su : paths) {
            try {
                Process p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                while (r.readLine() != null) { }
                r.close();
                if (!p.waitFor(15, TimeUnit.SECONDS)) { p.destroy(); continue; }
                if (p.exitValue() == 0) {
                    Log.i("HaotianBle", "root open AirDrop done");
                    return;
                }
            } catch (Throwable ignored) { }
        }
        Log.w("HaotianBle", "root open AirDrop unavailable");
    }
}
