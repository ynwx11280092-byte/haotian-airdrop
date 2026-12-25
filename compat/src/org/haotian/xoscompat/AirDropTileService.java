package org.haotian.xoscompat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 控制中心磁贴：
 * 短按 = 开关后台互传（开：后台保持接收；关：停止互传后台）。
 * 长按 = 由系统打开接收页面（AirDropTilePreferenceActivity）。
 */
public class AirDropTileService extends TileService {
    private static final String MISHARE_PKG = "com.miui.mishare.connectivity";
    private static final String PREFS = "haotian_tile";
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_SEND_MODE = "send_mode";
    private static final String ACTION_OPEN_SILENT =
            "org.haotian.xoscompat.action.OPEN_AIRDROP_SILENT";
    private static final String ACTION_CLOSE_SILENT =
            "org.haotian.xoscompat.action.CLOSE_AIRDROP_SILENT";
    private static final String ACTION_ACK = "org.haotian.xoscompat.action.OPEN_AIRDROP_ACK";

    private final Handler main = new Handler(Looper.getMainLooper());
    private long lastClickElapsed;
    private final AtomicBoolean ack = new AtomicBoolean(false);
    private final Handler watchdogHandler = new Handler(Looper.getMainLooper());
    private int watchdogMisses;
    private final Runnable watchdog = new Runnable() {
        @Override public void run() {
            if (!isActive()) return;
            if (isSendMode()) {
                // 主动投送中：不因会话暂时空闲/页面退出而熄灭磁贴，直到用户手动关闭。
                watchdogMisses = 0;
            } else if (sessionAlive()) {
                watchdogMisses = 0;
            } else {
                watchdogMisses++;
                if (watchdogMisses >= 4) {
                    // 页面/会话都结束了，但广播没收到：强制熄灭，避免磁贴自己“开着”。
                    setActive(false);
                    refreshTile();
                    releaseWakeLock();
                    android.util.Log.i("HaotianBle", "tile watchdog off: no AirDrop session");
                    return;
                }
            }
            watchdogHandler.postDelayed(this, 5000L);
        }
    };
    private BroadcastReceiver ackReceiver;
    private boolean receiverRegistered = false;

    @Override
    public void onCreate() {
        super.onCreate();
        registerAckReceiver();
    }

    @Override
    public void onDestroy() {
        stopWatchdog();
        if (receiverRegistered && ackReceiver != null) {
            try { unregisterReceiver(ackReceiver); } catch (Throwable ignored) { }
            receiverRegistered = false;
        }
        super.onDestroy();
    }

    private void registerAckReceiver() {
        if (receiverRegistered) return;
        ackReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) { ack.set(true); }
        };
        try {
            registerReceiver(ackReceiver, new IntentFilter(ACTION_ACK), Context.RECEIVER_EXPORTED);
            receiverRegistered = true;
        } catch (Throwable ignored) { }
    }

    @Override
    public void onClick() {
        super.onClick();
        // 控制中心一次点击可能下发两次 click；不加去抖会出现“刚开就关”。
        long nowClick = android.os.SystemClock.elapsedRealtime();
        if (nowClick - lastClickElapsed < 800) {
            android.util.Log.i("HaotianBle", "tile click ignored (debounce)");
            return;
        }
        lastClickElapsed = nowClick;
        final boolean target = !isActive();
        setActive(target);
        refreshTile();
        main.post(new Runnable() {
            @Override public void run() {
                Toast.makeText(getApplicationContext(),
                        "与iPhone隔空投送" + (target ? "已开启" : "已关闭"),
                        Toast.LENGTH_SHORT).show();
            }
        });
        if (!target) {
            stopModuleSession();
            releaseWakeLock();
            stopWatchdog();
        } else {
            acquireWakeLock();
            startWatchdog();
        }
        ack.set(false);
        registerAckReceiver();
        final Intent silent = new Intent(target ? ACTION_OPEN_SILENT : ACTION_CLOSE_SILENT);
        silent.setPackage(MISHARE_PKG);
        try { sendBroadcast(silent); } catch (Throwable ignored) { }
        main.postDelayed(new Runnable() {
            @Override public void run() {
                if (ack.get()) return;
                try { sendBroadcast(silent); } catch (Throwable ignored) { }
            }
        }, 450);
        new Thread(new Runnable() {
            @Override public void run() {
                long deadline = System.currentTimeMillis() + 2200;
                while (System.currentTimeMillis() < deadline && !ack.get()) {
                    try { Thread.sleep(80); } catch (InterruptedException ignored) { }
                }
                if (ack.get()) {
                    main.post(new Runnable() { @Override public void run() { refreshTile(); } });
                    return;
                }
                boolean ok = toggleViaRoot(target);
                if (!ok) {
                    setActive(!target);
                    main.post(new Runnable() {
                        @Override public void run() {
                            refreshTile();
                            Toast.makeText(getApplicationContext(),
                                    "小米互传无响应，请在 KernelSU 中允许本应用 root",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                } else {
                    main.post(new Runnable() { @Override public void run() { refreshTile(); } });
                }
            }
        }).start();
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        // 页面进程被系统杀掉时收不到 onPause；打开控制中心时用会话状态兜底熄灭。
        if (isActive() && !isSendMode() && !sessionAlive()) {
            long since = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getLong("active_time", 0);
            if (since > 0 && System.currentTimeMillis() - since > 5000) {
                setActive(false);
                releaseWakeLock();
                android.util.Log.i("HaotianBle", "tile off on listen: stale page state");
            }
        }
        refreshTile();
        if (isActive()) {
            startWatchdog();
        } else {
            stopWatchdog();
        }
    }

    @Override
    public void onTileAdded() {
        super.onTileAdded();
        refreshTile();
    }

    private boolean isActive() {
        SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getBoolean(KEY_ACTIVE, false);
    }

    private boolean isSendMode() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SEND_MODE, false);
    }

    private void setActive(boolean active) {
        SharedPreferences.Editor e = getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ACTIVE, active);
        if (active) e.putLong("active_time", System.currentTimeMillis());
        else e.putBoolean(KEY_SEND_MODE, false);
        e.apply();
        if (active && !isSendMode()) PageStateReceiver.scheduleIdleCheck(this, 36000L);
        else PageStateReceiver.cancelIdleCheck(this);
    }

    /**
     * 关闭开关时先做快速清理：停 bridge、清会话标记、恢复 Wi-Fi；
     * 完整 action.sh 放到后台继续跑，避免安装模块时等 1 分钟。
     */
    private void startWatchdog() {
        watchdogMisses = 0;
        watchdogHandler.removeCallbacks(watchdog);
        watchdogHandler.postDelayed(watchdog, 5000L);
    }

    private void stopWatchdog() {
        watchdogHandler.removeCallbacks(watchdog);
    }

    /** 页面关闭后 xos 会话会结束；getprop 不需要 root。 */
    private boolean sessionAlive() {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"getprop", "sys.xos.exclusive"});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = r.readLine();
            r.close();
            if (line == null) return true;
            line = line.trim();
            if ("0".equals(line)) return false;
            return true;
        } catch (Throwable ignored) {
            return true;
        } finally {
            if (p != null) try { p.destroy(); } catch (Throwable ignored) { }
        }
    }

    private android.os.PowerManager.WakeLock wakeLock;

    /** 开启后保持 CPU 唤醒（10 分钟），搜索阶段优先速度；关闭/空闲超时会释放。 */
    private void acquireWakeLock() {
        try {
            android.os.PowerManager pm = (android.os.PowerManager)
                    getSystemService(android.content.Context.POWER_SERVICE);
            if (pm == null) return;
            releaseWakeLock();
            wakeLock = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK,
                    "haotian-airdrop:discovery");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire(600000L);
        } catch (Throwable ignored) { }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Throwable ignored) { }
        wakeLock = null;
    }

    private void stopModuleSession() {
        final String cmd = "N=/data/local/tmp/xos/native;"
                + " am startservice -a com.miui.mishare.action.AIRDROP_FORCE_STOP_RECEIVE -n "
                + MISHARE_PKG + "/com.miui.mishare.connectivity.MiShareService >/dev/null 2>&1;"
                + " am startservice -a com.xiaomi.sharop.STOP_SESSION -n "
                + MISHARE_PKG + "/com.xiaomi.sharop.service.AirDropService >/dev/null 2>&1;"
                + " sleep 0.2; am force-stop " + MISHARE_PKG + " >/dev/null 2>&1;"
                + " [ -f $N/supervisor.pid ] && kill -TERM $(cat $N/supervisor.pid) 2>/dev/null;"
                + " pkill -TERM -f bridge-supervisor.sh 2>/dev/null;"
                + " pkill -TERM -f 'app_process /system/bin XosBridge' 2>/dev/null;"
                + " i=0; while [ $i -lt 15 ] && [ -e /sys/class/net/xos0 ]; do i=$((i+1)); sleep 0.2; done;"
                + " setprop sys.xos.exclusive 0;"
                + " cmd wifi set-wifi-enabled enabled >/dev/null 2>&1;"
                + " cmd wifi set-scan-always-available enabled >/dev/null 2>&1;"
                + " rm -f $N/saved.env;"
                + " for d in /data/adb/modules/haotian_airdrop /data/adb/modules_update/haotian_airdrop;"
                + " do [ -f $d/action.sh ] && sh $d/action.sh >/dev/null 2>&1 & done";
        final String[] paths = {"su", "/system/bin/su", "/system/xbin/su",
                "/debug_ramdisk/su", "/data/adb/ksu/bin/su"};
        new Thread(new Runnable() {
            @Override public void run() {
                for (String su : paths) {
                    try {
                        new ProcessBuilder(su, "-c", cmd)
                                .redirectErrorStream(true).start();
                        return;
                    } catch (Throwable ignored) { }
                }
            }
        }, "XosFastStop").start();
    }

    private boolean toggleViaRoot(boolean start) {
        String action = start ? "com.miui.mishare.action.AIRDROP_FORCE_START_RECEIVE"
                : "com.miui.mishare.action.AIRDROP_FORCE_STOP_RECEIVE";
        String extra = start
                ? ""
                : "am startservice -a com.xiaomi.sharop.STOP_SESSION -n "
                        + MISHARE_PKG + "/com.xiaomi.sharop.service.AirDropService >/dev/null 2>&1;";
        // 冷启动时 MiShare 进程还没起来，普通 startService 会被 Android 后台限制拦掉；
        // root 用 start-foreground-service 才能把小米互传拉起来。Hook 收到该 action 后
        // 会置 sAirDropRequested、启动 30 秒空闲监控和发现 burst。
        String starter = start
                ? "am start-foreground-service -a " + action
                        + " -n " + MISHARE_PKG + "/com.miui.mishare.connectivity.MiShareService"
                        + " >/dev/null 2>&1;"
                : "am startservice -a " + action
                        + " -n " + MISHARE_PKG + "/com.miui.mishare.connectivity.MiShareService"
                        + " >/dev/null 2>&1;";
        String cmd = starter + extra + " 2>/dev/null; echo HAOTIAN_ROOT_OK";
        String[] paths = {"su", "/system/bin/su", "/system/xbin/su", "/debug_ramdisk/su", "/data/adb/ksu/bin/su"};
        for (String su : paths) {
            try {
                Process p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                boolean rooted = false;
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.contains("HAOTIAN_ROOT_OK")) rooted = true;
                }
                r.close();
                if (!p.waitFor(15, TimeUnit.SECONDS)) { p.destroy(); continue; }
                // 小米互传 service 本身可能返回非 0，但 root 已成功执行；以哨兵为准。
                if (rooted) return true;
            } catch (Throwable ignored) { }
        }
        return false;
    }

    private void refreshTile() {
        try {
            Tile t = getQsTile();
            if (t != null) {
                t.setState(isActive() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
                t.setLabel("与iPhone隔空投送");
                try {
                    // 仅使用 AirDrop 图案（透明背景白色线条），由系统 QS 着色。
                    int iconRes = getResources().getIdentifier(
                            "ic_airdrop_tile_pattern", "drawable", getPackageName());
                    t.setIcon(iconRes != 0
                            ? Icon.createWithResource(this, iconRes)
                            : Icon.createWithResource(this, android.R.drawable.ic_menu_share));
                } catch (Throwable ignored) { }
                t.updateTile();
            }
        } catch (Throwable ignored) { }
    }
}
