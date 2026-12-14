package lol.purple.gsp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/**
 * GSP — фоновый плагин (БЕЗ иконки рабочего стола).
 * Жизненный цикл:
 *  1) Сервер (Turso, таблица gsp_config) держит флаг enabled — удалённое вкл/выкл компанией.
 *  2) Пока enabled=1: heartbeat + опрос команд (gsp_commands) → события в островок Highlight.
 *  3) При enabled=0 — сервис останавливается сам (бережём батарею).
 * Контроль сторонних приложений НЕ ведётся (по решению юзера — «пока никакие»).
 */
public class GspService extends Service {
    private volatile boolean alive = false;

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        try {
            startForeground(3, notification());
        } catch (Exception ignored) {}
        alive = true;
        new Thread(loop, "gsp-loop").start();
        return START_STICKY;
    }

    private final Runnable loop = () -> {
        while (alive) {
            try {
                RemoteConfig cfg = RemoteConfig.fetch();
                if (!cfg.enabled) { alive = false; stopSelf(); break; }
                RemoteConfig.heartbeat(Build.MODEL);
                for (RemoteConfig.Cmd cmd : RemoteConfig.fetchCommands())
                    execute(cmd);
                Thread.sleep(Math.max(30, cfg.pollSec) * 1000L);
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                try { Thread.sleep(60_000); } catch (InterruptedException ignored) { break; }
            }
        }
    };

    /** Выполнение серверной команды. */
    private void execute(RemoteConfig.Cmd cmd) {
        try {
            if ("event".equals(cmd.type)) {
                // событие → карточка в островок Highlight (со звуком и вибрацией)
                Intent i = new Intent("lol.purple.highlight.GSP_EVENT");
                i.setPackage("lol.purple.highlight");
                i.putExtra("cmd", "event");
                i.putExtra("title", cmd.arg1);
                i.putExtra("text", cmd.arg2);
                i.putExtra("icon", cmd.arg3);
                i.putExtra("color", cmd.arg4);
                sendBroadcast(i);
            } else if ("config".equals(cmd.type)) {
                // удалённая настройка Highlight (always_on/pos/sound/vibrate/notify: arg1=key, arg2=значение)
                Intent i = new Intent("lol.purple.highlight.GSP_EVENT");
                i.setPackage("lol.purple.highlight");
                i.putExtra("cmd", "config");
                i.putExtra("key", cmd.arg1);
                i.putExtra("value", cmd.arg2);
                sendBroadcast(i);
            } else if ("ping".equals(cmd.type)) {
                RemoteConfig.heartbeat(Build.MODEL + " · ping");
            }
            RemoteConfig.markDone(cmd.id);
        } catch (Exception ignored) {}
    }

    private Notification notification() {
        String ch = "gsp";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null)
            nm.createNotificationChannel(new NotificationChannel(ch, "GSP", NotificationManager.IMPORTANCE_MIN));
        return new Notification.Builder(this, ch)
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle("GSP")
                .setContentText("Фоновый плагин Grape")
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        alive = false;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
