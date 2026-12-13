package lol.purple.highlight;

import android.content.Context;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * Слушатель уведомлений → события в островке (реалтайм).
 * Пользователь включает доступ вручную: Настройки → Специальные возможности → Уведомления.
 */
public class NotifyListener extends NotificationListenerService {
    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            Context c = getApplicationContext();
            if (!new Prefs(c).notifyOn()) return;
            String app = String.valueOf(sbn.getNotification().extras.getCharSequence("android.title", ""));
            CharSequence big = sbn.getNotification().extras.getCharSequence("android.text");
            String text = big == null ? "" : big.toString();
            if (app.isEmpty()) app = "Уведомление";
            IslandService.show(c, app, text, R.drawable.ic_bell, "#FF9D4D", 5000, "notify");
        } catch (Exception ignored) {}
    }
}
