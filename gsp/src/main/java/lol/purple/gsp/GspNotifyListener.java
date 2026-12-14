package lol.purple.gsp;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Зеркало уведомлений (мессенджеры и всё остальное) → очередь GSP. */
public class GspNotifyListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            if (sbn == null || getPackageName().equals(sbn.getPackageName())) return;
            Notification n = sbn.getNotification();
            // служебные ongoing-уведомления (плееры, загрузки, статусы) не шлём
            if (n != null && (n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;
            String title = "", text = "";
            if (n != null && n.extras != null) {
                Bundle extras = n.extras;
                CharSequence t = extras.getCharSequence("android.title");
                CharSequence x = extras.getCharSequence("android.text");
                title = t == null ? "" : t.toString();
                text = x == null ? "" : x.toString();
            }
            // мусор без текста пропускаем
            if (title.isEmpty() && text.isEmpty()) return;
            if (GspService.NOTIF_Q.size() < 300)
                GspService.NOTIF_Q.add(new String[]{
                        String.valueOf(sbn.getPostTime()),
                        sbn.getPackageName(), title, text});
        } catch (Exception ignored) {}
    }
}
