package org.haotian.xoscompat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.SharedPreferences;

/** 重启后清掉上一次遗留的“磁贴开启”状态，避免开机自动点亮。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        SharedPreferences p = context.getSharedPreferences("haotian_tile", Context.MODE_PRIVATE);
        p.edit().putBoolean("active", false).apply();
        try {
            AirDropTileService.requestListeningState(context,
                    new ComponentName(context, AirDropTileService.class));
        } catch (Throwable ignored) { }
    }
}
