package org.haotian.xoscompat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.SharedPreferences;

/** 只有真正进入小米互传接收/发送页面时，才把磁贴点亮；离开页面就熄灭。 */
public class PageStateReceiver extends BroadcastReceiver {
    public static final String ACTION_PAGE_ACTIVE = "org.haotian.xoscompat.PAGE_ACTIVE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        boolean active = intent.getBooleanExtra("active", false);
        SharedPreferences p = context.getSharedPreferences("haotian_tile", Context.MODE_PRIVATE);
        SharedPreferences.Editor e = p.edit().putBoolean("active", active);
        if (active) e.putLong("active_time", System.currentTimeMillis());
        e.apply();
        android.util.Log.i("HaotianBle", "page active=" + active);
        try {
            AirDropTileService.requestListeningState(context,
                    new ComponentName(context, AirDropTileService.class));
        } catch (Throwable ignored) { }
    }

}
