package org.haotian.xoscompat;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;

/** 长按磁贴时由系统打开：进入「被 Apple 设备搜索」的接收页面。 */
public class AirDropTilePreferenceActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        new Thread(new Runnable() {
            @Override public void run() {
                final boolean ok = AirDropOpener.openReceiveAndWait(
                        AirDropTilePreferenceActivity.this);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (!ok) {
                            Toast.makeText(getApplicationContext(),
                                    "打开接收页失败，请重试或检查 root 授权",
                                    Toast.LENGTH_LONG).show();
                        }
                        finish();
                    }
                });
            }
        }).start();
    }
}
