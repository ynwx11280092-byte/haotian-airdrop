package org.haotian.xoscompat;

import android.content.Context;
import android.content.pm.PackageManager;

/** 检测 HyperIsland（超级岛增强模块）是否安装，用于切换通知投递方式。 */
final class HyperIslandCompat {
    private static final String[] PACKAGES = {
            "io.github.hyperisland",
            "com.hyperisland"
    };

    private HyperIslandCompat() {}

    static boolean isInstalled(Context c) {
        if (c == null) return false;
        PackageManager pm = c.getPackageManager();
        for (String pkg : PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                return true;
            } catch (Throwable ignored) { }
        }
        return false;
    }
}
