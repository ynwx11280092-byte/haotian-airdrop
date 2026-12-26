package org.haotian.xoscompat;

import android.app.Activity;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** 分享面板兜底入口：MiShare 自己把 AirDrop 分享组件禁用时，仍可通过这里直接投送。 */
public class ShareSendActivity extends Activity {
    private static final String MISHARE_PKG = "com.miui.mishare.connectivity";
    private static final String TRAMPOLINE = "com.xiaomi.sharop.AirDropShareTrampolineActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Intent src = getIntent();
        if (src == null) { finish(); return; }
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    AirDropOpener.enableShareEntryViaRoot();
                    Thread.sleep(400L);
                } catch (Throwable ignored) { }
                grantAll(src);
                try {
                    Intent fwd = new Intent(src);
                    fwd.setComponent(new ComponentName(MISHARE_PKG, TRAMPOLINE));
                    fwd.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            try {
                                startActivity(fwd);
                            } catch (Throwable t) {
                                AirDropOpener.openSend(ShareSendActivity.this, src);
                            }
                            finish();
                        }
                    });
                } catch (Throwable t) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            AirDropOpener.openSend(ShareSendActivity.this, src);
                            finish();
                        }
                    });
                }
            }
        }, "HaotianShareEntry").start();
    }

    private void grantAll(Intent src) {
        try {
            if (src.getClipData() != null) {
                ClipData cd = src.getClipData();
                for (int i = 0; i < cd.getItemCount(); i++) {
                    Uri u = cd.getItemAt(i).getUri();
                    if (u != null) {
                        try {
                            grantUriPermission(MISHARE_PKG, u,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Throwable ignored) { }
                    }
                }
            }
            if (src.getData() != null) {
                try {
                    grantUriPermission(MISHARE_PKG, src.getData(),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) { }
            }
        } catch (Throwable ignored) { }
    }
}
