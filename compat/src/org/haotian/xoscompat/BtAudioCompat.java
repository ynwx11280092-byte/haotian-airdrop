package org.haotian.xoscompat;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;

/** 检测蓝牙音频是否正在播放，用于降低 AirDrop 后台发现对蓝牙的干扰。 */
final class BtAudioCompat {
    private static int sLeType = Integer.MIN_VALUE;
    private static boolean sLeTypeRead;

    private BtAudioCompat() {}

    static boolean isAudioActive(Context c) {
        if (c == null) return false;
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return false;
            // A2DP / HFP 输出中；这里只读状态，不申请 BLUETOOTH_CONNECT。
            if (am.isBluetoothA2dpOn() || am.isBluetoothScoOn()) return true;
            AudioDeviceInfo[] devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
            if (devices == null) return false;
            int leType = leAudioType();
            for (AudioDeviceInfo d : devices) {
                if (d == null) continue;
                int type = d.getType();
                if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                        || type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                    return true;
                }
                if (leType != Integer.MIN_VALUE && type == leType) return true;
            }
        } catch (Throwable ignored) { }
        return false;
    }

    private static int leAudioType() {
        if (sLeTypeRead) return sLeType;
        sLeTypeRead = true;
        try {
            sLeType = AudioDeviceInfo.class.getField("TYPE_BLUETOOTH_LE").getInt(null);
        } catch (Throwable ignored) {
            sLeType = Integer.MIN_VALUE;
        }
        return sLeType;
    }
}
