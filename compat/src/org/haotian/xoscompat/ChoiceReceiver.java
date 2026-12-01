package org.haotian.xoscompat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** 接收 MiShare 分享入口发来的真实文件内容，弹选择通知。 */
public class ChoiceReceiver extends BroadcastReceiver {
    static final String ACTION_SHOW_CHOICE = "org.haotian.xoscompat.SHOW_CHOICE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        try {
            // 必须带真实分享内容；磁贴/空广播不能弹选择通知。
            if (!hasContent(intent)) {
                Log.i("HaotianBle", "choice broadcast ignored: no content");
                return;
            }
            Intent src = new Intent();
            String a = intent.getStringExtra("source_action");
            src.setAction(a != null ? a : Intent.ACTION_SEND);
            src.setClipData(intent.getClipData());
            src.setType(intent.getType());
            src.setData(intent.getData());
            PendingShare.set(src);
            boolean ok = FocusNotifier.postChoice(context, src);
            Log.i("HaotianBle", "choice broadcast received, posted=" + ok);
        } catch (Throwable t) {
            Log.w("HaotianBle", "choice broadcast failed: " + t);
        }
    }

    private boolean hasContent(Intent i) {
        if (i == null) return false;
        if (i.getClipData() != null && i.getClipData().getItemCount() > 0) return true;
        if (i.getData() != null) return true;
        if (i.hasExtra(Intent.EXTRA_STREAM)) return true;
        return false;
    }
}
