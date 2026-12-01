package org.haotian.xoscompat;

import android.content.Intent;

/**
 * 保存最近一次真实分享内容。
 * 通知 Action 的 PendingIntent 即使更新，MIUI 焦点通知仍可能缓存旧 ClipData；
 * 这里让处理动作时优先取内存中的最新分享，彻底避开缓存。
 */
final class PendingShare {
    private static volatile Intent sLatest;

    private PendingShare() {}

    static void set(Intent source) {
        if (source == null) {
            sLatest = null;
            return;
        }
        Intent copy = new Intent();
        copy.setAction(source.getAction());
        copy.setClipData(source.getClipData());
        copy.setType(source.getType());
        copy.setData(source.getData());
        sLatest = copy;
    }

    static Intent get() {
        Intent s = sLatest;
        if (s == null) return null;
        Intent copy = new Intent();
        copy.setAction(s.getAction());
        copy.setClipData(s.getClipData());
        copy.setType(s.getType());
        copy.setData(s.getData());
        return copy;
    }
}
