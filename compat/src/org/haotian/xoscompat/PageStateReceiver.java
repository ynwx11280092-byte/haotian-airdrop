package org.haotian.xoscompat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** 磁贴状态 + 空闲兜底：页面/开关变化时更新；Alarm 在服务停止后把磁贴熄灭。 */
public class PageStateReceiver extends BroadcastReceiver {
    public static final String ACTION_PAGE_ACTIVE = "org.haotian.xoscompat.PAGE_ACTIVE";
    public static final String ACTION_CHECK_IDLE = "org.haotian.xoscompat.CHECK_IDLE";
    public static final String ACTION_SEND_MODE = "org.haotian.xoscompat.SEND_MODE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        SharedPreferences p = context.getSharedPreferences("haotian_tile", Context.MODE_PRIVATE);
        if (ACTION_SEND_MODE.equals(action)) {
            boolean send = intent.getBooleanExtra("send", false);
            SharedPreferences.Editor se = p.edit().putBoolean("send_mode", send);
            if (send) {
                se.putBoolean("active", true).putLong("active_time", System.currentTimeMillis());
            }
            se.apply();
            if (send) cancelIdleCheck(context);
            android.util.Log.i("HaotianBle", "send mode=" + send);
            requestListening(context);
            return;
        }
        if (ACTION_CHECK_IDLE.equals(action)) {
            if (p.getBoolean("send_mode", false)) return; // 投送中保持磁贴，直到手动关闭
            // 服务已经退出、或者没有 xos0 会话：熄灭磁贴。仍有会话则继续等下一轮。
            if ("1".equals(xosExclusive())) {
                scheduleIdleCheck(context, 36000L);
                return;
            }
            p.edit().putBoolean("active", false).putBoolean("send_mode", false)
                    .remove("active_time").apply();
            android.util.Log.i("HaotianBle", "idle check: tile off");
            requestListening(context);
            return;
        }
        boolean active = intent.getBooleanExtra("active", false);
        SharedPreferences.Editor e = p.edit().putBoolean("active", active);
        if (active) {
            e.putLong("active_time", System.currentTimeMillis());
        } else {
            e.putBoolean("send_mode", false);
        }
        e.apply();
        android.util.Log.i("HaotianBle", "page active=" + active);
        if (active && !p.getBoolean("send_mode", false)) scheduleIdleCheck(context, 36000L);
        else cancelIdleCheck(context);
        requestListening(context);
    }

    static void scheduleIdleCheck(Context context, long delayMs) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent i = new Intent(ACTION_CHECK_IDLE);
            i.setClassName(context.getPackageName(),
                    "org.haotian.xoscompat.PageStateReceiver");
            PendingIntent pi = PendingIntent.getBroadcast(context, 1001, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis() + delayMs, pi);
        } catch (Throwable ignored) { }
    }

    static void cancelIdleCheck(Context context) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent i = new Intent(ACTION_CHECK_IDLE);
            i.setClassName(context.getPackageName(),
                    "org.haotian.xoscompat.PageStateReceiver");
            PendingIntent pi = PendingIntent.getBroadcast(context, 1001, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.cancel(pi);
            pi.cancel();
        } catch (Throwable ignored) { }
    }

    private static void requestListening(Context context) {
        try {
            AirDropTileService.requestListeningState(context,
                    new ComponentName(context, AirDropTileService.class));
        } catch (Throwable ignored) { }
    }

    private static String xosExclusive() {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Object v = sp.getMethod("get", String.class).invoke(null, "sys.xos.exclusive");
            return v == null ? "" : String.valueOf(v);
        } catch (Throwable t) {
            return "";
        }
    }
}
