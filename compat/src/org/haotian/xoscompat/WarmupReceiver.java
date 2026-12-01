package org.haotian.xoscompat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 分享面板打开时被广播唤醒，只用于把本 App 进程预热到缓存态，
 * 不启动服务、不发通知、不做任何耗时操作。
 */
public class WarmupReceiver extends BroadcastReceiver {
    static final String ACTION_WARMUP = "org.haotian.xoscompat.WARMUP";

    @Override
    public void onReceive(Context context, Intent intent) {
        // 故意留空：进程已经启动并缓存，后续 ChoiceReceiver 发通知不再冷启动。
    }
}
