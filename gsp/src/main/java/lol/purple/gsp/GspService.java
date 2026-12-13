package lol.purple.gsp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/**
 * GSP — GrapeScript Plugin. Фоновый сервис БЕЗ иконки рабочего стола.
 * Жизненный цикл:
 *  1) Сервер (Turso, таблица gsp_config) держит флаг enabled (сейчас 0 — ВЫКЛ, бережём батарею).
 *  2) При включении компанией — heartbeat в gsp_heartbeat и выполнение задач (пока заглушки).
 *  3) При выключении — сервис останавливается сам.
 * Приложения под контролем — пока НЕТ. Будущий модуль контроля — только легальный
 * (Accessibility, явное разрешение пользователя, выбор приложений).
 */
public class GspService extends Service {
    private volatile boolean alive = false;

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        startForeground(2, notification());
        alive = true;
        new Thread(loop).start();
        return START_STICKY;
    }

    private final Runnable loop = () -> {
        while (alive) {
            try {
                RemoteConfig cfg = RemoteConfig.fetch();
                if (!cfg.enabled) { stopSelf(); break; }
                RemoteConfig.heartbeat(Build.MODEL);
                // TODO: выполнение задач GrapeScript (движок — заготовка)
                Thread.sleep(Math.max(60, cfg.heartbeatSec) * 1000L);
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                try { Thread.sleep(60_000); } catch (InterruptedException ignored) { break; }
            }
        }
    };

    private Notification notification() {
        String ch = "gsp";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel(ch, "GSP", NotificationManager.IMPORTANCE_MIN));
        return new Notification.Builder(this, ch)
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle("GSP")
                .setContentText("Фоновый модуль Grape")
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
