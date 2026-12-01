package org.haotian.xoscompat;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.OpenableColumns;

/** 分享内容摘要工具。 */
final class AirDropNotifier {
    static final String ACTION_SEND = "org.haotian.xoscompat.NOTIF_SEND";
    static final String ACTION_RECEIVE = "org.haotian.xoscompat.NOTIF_RECEIVE";

    private AirDropNotifier() {}

    /** 数量 · 文件名 · 文件类型 */
    static String contentText(Context c, Intent i) {
        int count = countFiles(i);
        String type = fileType(i);
        String name = fileName(c, i);
        String unit;
        if ("照片".equals(type)) unit = count + " 张照片";
        else if ("视频".equals(type)) unit = count + " 个视频";
        else if ("音频".equals(type)) unit = count + " 个音频";
        else unit = count + " 个文件";
        StringBuilder sb = new StringBuilder(unit);
        if (name != null && !name.isEmpty()) {
            sb.append(" · ").append(name);
            if (count > 1) sb.append(" 等");
        }
        sb.append(" · ").append(type);
        return sb.toString();
    }

    private static int countFiles(Intent i) {
        try {
            if (i == null) return 0;
            if (i.getClipData() != null) return i.getClipData().getItemCount();
            if (i.hasExtra(Intent.EXTRA_STREAM)) {
                Object o = i.getExtras().get(Intent.EXTRA_STREAM);
                if (o instanceof java.util.ArrayList) return ((java.util.ArrayList) o).size();
                return 1;
            }
            if (i.getData() != null) return 1;
        } catch (Throwable ignored) { }
        return 0;
    }

    private static String fileName(Context c, Intent i) {
        try {
            if (i == null) return null;
            if (i.getClipData() != null && i.getClipData().getItemCount() > 0) {
                CharSequence label = i.getClipData().getDescription().getLabel();
                if (label != null && label.length() > 0) return sanitizeName(label.toString());
                Uri u = i.getClipData().getItemAt(0).getUri();
                if (u != null) {
                    String q = queryName(c, u);
                    if (q != null) return q;
                    return lastSegment(u);
                }
            }
            if (i.getData() != null) return lastSegment(i.getData());
            if (i.hasExtra(Intent.EXTRA_STREAM)) {
                Object o = i.getExtras().get(Intent.EXTRA_STREAM);
                Uri u = null;
                if (o instanceof Uri) u = (Uri) o;
                else if (o instanceof java.util.ArrayList && !((java.util.ArrayList) o).isEmpty()) {
                    Object first = ((java.util.ArrayList) o).get(0);
                    if (first instanceof Uri) u = (Uri) first;
                }
                if (u != null) {
                    String q = queryName(c, u);
                    if (q != null) return q;
                    return lastSegment(u);
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static String queryName(Context c, Uri u) {
        if (c == null || u == null) return null;
        android.database.Cursor cur = null;
        try {
            cur = c.getContentResolver().query(u,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cur != null && cur.moveToFirst()) {
                int idx = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String n = cur.getString(idx);
                    if (n != null && !n.isEmpty()) return sanitizeName(n);
                }
            }
        } catch (Throwable ignored) { }
        finally { if (cur != null) try { cur.close(); } catch (Throwable ignored) { } }
        return null;
    }

    private static String lastSegment(Uri u) {
        try {
            String s = u.getLastPathSegment();
            return sanitizeName(Uri.decode(s == null ? "" : s));
        } catch (Throwable ignored) { }
        return null;
    }

    /** 只保留纯文件名，去掉任何目录/URI 路径。 */
    private static String sanitizeName(String name) {
        if (name == null) return null;
        String s = name.trim();
        if (s.isEmpty()) return null;
        int slash = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        if (slash >= 0) s = s.substring(slash + 1);
        int q = s.indexOf('?');
        if (q > 0) s = s.substring(0, q);
        s = Uri.decode(s).trim();
        if (s.isEmpty() || "content:".equalsIgnoreCase(s) || "file:".equalsIgnoreCase(s)) return null;
        // content URI 的数字 ID 不是文件名，宁可不显示
        if (s.matches("^[0-9]{4,}$")) return null;
        return s;
    }

    private static String fileType(Intent i) {
        try {
            String type = i == null ? null : i.getType();
            if ((type == null || type.isEmpty()) && i != null && i.getClipData() != null) {
                type = i.getClipData().getDescription().getMimeType(0);
            }
            if (type == null || type.isEmpty()) return "文件";
            if (type.startsWith("image/")) return "照片";
            if (type.startsWith("video/")) return "视频";
            if (type.startsWith("audio/")) return "音频";
            return "文件";
        } catch (Throwable ignored) {
            return "文件";
        }
    }
}
