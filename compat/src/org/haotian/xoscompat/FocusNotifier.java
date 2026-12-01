package org.haotian.xoscompat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Bundle;

import org.json.JSONObject;

/** MIUI 焦点通知：只显示数量/文件名/类型 + 投送/接收两个操作。 */
final class FocusNotifier {
    private static final String CHANNEL_ID = "haotian_choice_std";
    private static final String[] LEGACY_CHANNELS = {
            "haotian_proximity_focus", "haotian_choice_focus_v2"
    };
    static final int NOTIFY_ID = 1003;
    private static boolean sChannelsReady;
    // 每次分享使用新的 requestCode，避免 FLAG_UPDATE_CURRENT 复用旧 PendingIntent
    // 时把上一次的 ClipData 缓存下来，导致第二次发送仍是第一张图片。
    private static final java.util.concurrent.atomic.AtomicInteger PI_CODE =
            new java.util.concurrent.atomic.AtomicInteger(1000);

    private FocusNotifier() {}

    static boolean postChoice(Context c, Intent source) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null || !nm.areNotificationsEnabled()) return false;
            ensureChannel(nm);

            int code = PI_CODE.getAndAdd(2) & 0x3FFFFFFF;
            PendingIntent sendPi = choicePi(c, source, AirDropNotifier.ACTION_SEND, code);
            PendingIntent receivePi = choicePi(c, source, AirDropNotifier.ACTION_RECEIVE, code + 1);
            Notification.Action sendAction = new Notification.Action.Builder(
                    choiceIcon(c), "投送", sendPi).build();
            Notification.Action receiveAction = new Notification.Action.Builder(
                    choiceIcon(c), "接收", receivePi).build();

            String text = AirDropNotifier.contentText(c, source);
            final String sendKey = "haotian_send_" + code;
            final String receiveKey = "haotian_receive_" + code;
            org.json.JSONArray buttons = new org.json.JSONArray();
            buttons.put(choiceButton("投送", "#FF333333", "#FFFFFFFF",
                    "#FFF2F3F6", "#33FFFFFF", sendKey));
            buttons.put(choiceButton("接收", "#FFFFFFFF", "#FFFFFFFF",
                    "#FF3D7EFF", "#FF4788FF", receiveKey));

            Bundle extras = buildChoiceExtras(text, buttons, choiceIcon(c));
            Bundle focusActions = new Bundle();
            focusActions.putParcelable(sendKey, sendAction);
            focusActions.putParcelable(receiveKey, receiveAction);
            extras.putBundle("miui.focus.actions", focusActions);

            if (HyperIslandCompat.isInstalled(c)) {
                // HyperIsland 只拦截标准通知；去掉 miui.focus 参数，让它转换成超级岛。
                Notification stdN = new Notification.Builder(c, CHANNEL_ID)
                        .setSmallIcon(choiceIcon(c))
                        .setContentTitle(text)
                        .setContentText("点击选择投送或接收")
                        .setContentIntent(receivePi)
                        .setAutoCancel(true)
                        .setPriority(Notification.PRIORITY_HIGH)
                        .setDefaults(Notification.DEFAULT_ALL)
                        .setCategory(Notification.CATEGORY_RECOMMENDATION)
                        .addAction(sendAction)
                        .addAction(receiveAction)
                        .build();
                nm.notify(NOTIFY_ID, stdN);
                android.util.Log.i("HaotianBle", "choice standard notification for HyperIsland posted");
                return true;
            }
            Notification n = new Notification.Builder(c, CHANNEL_ID)
                    .setSmallIcon(choiceIcon(c))
                    .setContentTitle(text)
                    .setContentText("")
                    .setContentIntent(receivePi)
                    .setAutoCancel(true)
                    .setShowWhen(false)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL)
                    .setCategory(Notification.CATEGORY_RECOMMENDATION)
                    .addExtras(extras)
                    .addAction(sendAction)
                    .addAction(receiveAction)
                    .build();
            // 不先 cancel：MIUI 焦点通知在更新同一通知时配对岛状态更稳定。
            nm.notify(NOTIFY_ID, n);
            android.util.Log.i("HaotianBle", "choice focus notification posted");
            return true;
        } catch (Throwable t) {
            android.util.Log.w("HaotianBle", "choice focus notification failed: " + t);
            return false;
        }
    }

    private static void ensureChannel(NotificationManager nm) {
        if (sChannelsReady) return;
        // 清理历史版本留下的通知渠道，只保留一个选择通知渠道。
        for (String old : LEGACY_CHANNELS) {
            try { nm.deleteNotificationChannel(old); } catch (Throwable ignored) { }
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "隔空投送选择",
                NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("选择投送或接收");
        ch.setShowBadge(false);
        ch.enableVibration(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
        sChannelsReady = true;
    }

    private static Icon choiceIcon(Context c) {
        int id = c.getResources().getIdentifier("ic_airdrop_mishare", "drawable", c.getPackageName());
        return id != 0 ? Icon.createWithResource(c, id)
                : Icon.createWithResource(c, android.R.drawable.ic_menu_share);
    }

    private static PendingIntent choicePi(Context c, Intent source, String action, int requestCode) {
        Intent i = new Intent(c, AirDropActionActivity.class);
        i.setAction(action);
        if (source != null) {
            i.setClipData(source.getClipData());
            i.setType(source.getType());
            i.setData(source.getData());
            i.putExtra("source_action", source.getAction());
        }
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, requestCode, i, flags);
    }

    private static JSONObject choiceButton(String title, String titleColor, String titleColorDark,
            String bgColor, String bgColorDark, String actionKey) throws Exception {
        JSONObject o = new JSONObject();
        o.put("actionTitle", title);
        o.put("actionTitleColor", titleColor);
        o.put("actionTitleColorDark", titleColorDark);
        o.put("actionBgColor", bgColor);
        o.put("actionBgColorDark", bgColorDark);
        o.put("action", actionKey);
        return o;
    }

    private static Bundle buildChoiceExtras(String text, org.json.JSONArray buttons, Icon icon)
            throws Exception {
        JSONObject p = new JSONObject();
        p.put("protocol", 1);
        p.put("business", "mishare");
        p.put("notifyId", "haotian-choice-" + System.currentTimeMillis());
        p.put("timeout", 720);
        p.put("enableFloat", true);
        p.put("islandFirstFloat", true);
        p.put("ticker", text);
        p.put("aodTitle", text);

        JSONObject base = new JSONObject();
        base.put("type", 2);
        base.put("title", text);
        base.put("content", "");
        p.put("baseInfo", base);

        JSONObject pic = new JSONObject();
        pic.put("type", 1);
        pic.put("pic", "miui.focus.pic_island");
        pic.put("picDark", "miui.focus.pic_island");
        p.put("picInfo", pic);

        JSONObject iconText = new JSONObject();
        iconText.put("title", text);
        iconText.put("content", "");
        iconText.put("colorTitle", "#FFE4B863");
        iconText.put("colorTitleDark", "#FFF3DCA8");
        p.put("iconTextInfo", iconText);
        p.put("textButton", buttons);

        JSONObject island = new JSONObject();
        JSONObject small = new JSONObject();
        small.put("picInfo", pic);
        island.put("smallIslandArea", small);
        JSONObject big = new JSONObject();
        JSONObject left = new JSONObject();
        left.put("picInfo", pic);
        JSONObject imageTextLeft = new JSONObject();
        imageTextLeft.put("picInfo", left);
        big.put("imageTextInfoLeft", imageTextLeft);
        JSONObject t = new JSONObject();
        t.put("title", text);
        t.put("content", "");
        t.put("showHighlightColor", true);
        big.put("textInfo", t);
        island.put("bigIslandArea", big);
        island.put("islandPriority", 1);
        island.put("islandTimeout", 10);
        island.put("islandProperty", 1);
        island.put("islandOrder", true);
        island.put("expandedTime", 5);
        p.put("param_island", island);

        JSONObject outer = new JSONObject();
        outer.put("param_v2", p);
        Bundle extras = new Bundle();
        extras.putString("miui.focus.param", outer.toString());
        Bundle pics = new Bundle();
        pics.putParcelable("miui.focus.pic_island", icon);
        pics.putParcelable("miui.focus.pic_thumbnail", icon);
        extras.putBundle("miui.focus.pics", pics);
        return extras;
    }
}
