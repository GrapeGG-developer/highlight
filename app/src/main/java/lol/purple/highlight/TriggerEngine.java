package lol.purple.highlight;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;

/**
 * Движок триггеров: системные события + пользовательские правила → показ островка.
 * Островок всегда живёт, но виден только при событиях.
 */
public class TriggerEngine {
    private static boolean started = false;

    public static void start(Context c) {
        if (started) return;
        started = true;
        Context app = c.getApplicationContext();

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        f.addAction(Intent.ACTION_BATTERY_LOW);
        f.addAction(Intent.ACTION_BATTERY_OKAY);
        f.addAction(Intent.ACTION_HEADSET_PLUG);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_BOOT_COMPLETED);
        app.registerReceiver(receiver, f);

        // периодическая проверка обновлений (каждые 6 часов)
        Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override public void run() {
                Updater.check(app, true);
                h.postDelayed(this, 6 * 3600_000L);
            }
        }, 3600_000L);
    }

    static final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (a == null) return;
            switch (a) {
                case Intent.ACTION_POWER_CONNECTED:
                    SoundFx.hapticOk(c);
                    fire(c, "charging", "Зарядка подключена", "Батарея заряжается", "bolt", "#2BE07A");
                    break;
                case Intent.ACTION_POWER_DISCONNECTED:
                    fire(c, "charging", "Зарядка отключена", "Кабель вынут", "battery", "#FFD24B");
                    break;
                case Intent.ACTION_BATTERY_LOW:
                    SoundFx.hapticOk(c);
                    fire(c, "battery_low", "Низкий заряд", "Подключи зарядку", "battery", "#FF5C7A");
                    break;
                case Intent.ACTION_BATTERY_OKAY:
                    fire(c, "battery_low", "Заряд в норме", "Всё хорошо", "heart", "#2BE07A");
                    break;
                case Intent.ACTION_HEADSET_PLUG:
                    boolean on = i.getIntExtra("state", 0) == 1;
                    fire(c, "headset", on ? "Наушники подключены" : "Наушники отключены",
                            on ? "Музыка готова" : "До связи", "game", "#B26FFF");
                    break;
                case Intent.ACTION_SCREEN_ON:
                    fire(c, "screen_on", "Экран включён", "", "clock", "#4F9BFF");
                    break;
            }
        }
    };

    /** Системное событие + срабатывание пользовательских модов по триггеру. */
    public static void fire(Context c, String trigger, String title, String text, String icon, String color) {
        IslandService.show(c, title, text, CustomCard.iconRes(icon), color, 4500, null);
        for (CustomCard m : new CardStore(c).byTrigger(trigger))
            IslandService.show(c, m.name, m.text, CustomCard.iconRes(m.icon), m.color, 5000, m.id);
    }
}
