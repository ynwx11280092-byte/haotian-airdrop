package org.haotian.xoscompat;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;

/**
 * 压暗当前页面但不切换应用：透明、不可触摸的全屏窗口，
 * 选择通知浮在上方；选择/超时后自动结束。
 */
public class ChoiceDimActivity extends Activity {
    static final String ACTION_DISMISS = "org.haotian.xoscompat.DISMISS_CHOICE_DIM";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private BroadcastReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.dimAmount = 0.55f;
        lp.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        getWindow().setAttributes(lp);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        setContentView(new View(this));

        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                finish();
            }
        };
        try {
            registerReceiver(receiver, new IntentFilter(ACTION_DISMISS),
                    Context.RECEIVER_NOT_EXPORTED);
        } catch (Throwable ignored) { }

        // 10 秒无操作自动撤掉压暗层，同时取消选择通知
        handler.postDelayed(new Runnable() {
            @Override public void run() { finish(); }
        }, 10000L);
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if (keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(FocusNotifier.NOTIFY_ID);
        } catch (Throwable ignored) { }
        if (receiver != null) {
            try { unregisterReceiver(receiver); } catch (Throwable ignored) { }
            receiver = null;
        }
        super.onDestroy();
    }
}
