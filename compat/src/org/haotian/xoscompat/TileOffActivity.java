package org.haotian.xoscompat;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

/** 空闲超时后由 MiShare 前台进程拉起的透明小 Activity：只负责熄灭磁贴。 */
public class TileOffActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences p = getSharedPreferences("haotian_tile", Context.MODE_PRIVATE);
        p.edit().putBoolean("active", false).putString("idle_token", "").apply();
        try {
            AirDropTileService.requestListeningState(this,
                    new ComponentName(this, AirDropTileService.class));
        } catch (Throwable ignored) { }
        android.util.Log.i("HaotianBle", "TileOffActivity: tile off");
        finish();
    }
}
