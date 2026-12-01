package org.haotian.xoscompat;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** 通知点击/操作触发的无界面中转：直接打开接收页或发送页。 */
public class AirDropActionActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            sendBroadcast(new Intent(ChoiceDimActivity.ACTION_DISMISS)
                    .setPackage(getPackageName()));
        } catch (Throwable ignored) { }
        Intent in = getIntent();
        String action = in == null ? null : in.getAction();
        Intent src = PendingShare.get();
        if (src == null) src = new Intent();
        if (src.getClipData() == null && src.getData() == null && in != null) {
            src.setClipData(in.getClipData());
            src.setType(in.getType());
            src.setData(in.getData());
            String sa = in.getStringExtra("source_action");
            src.setAction(sa != null ? sa : Intent.ACTION_SEND);
        }
        if (AirDropNotifier.ACTION_SEND.equals(action)) {
            AirDropOpener.openSend(this, src);
        } else {
            AirDropOpener.openReceive(this);
        }
        finish();
    }
}
