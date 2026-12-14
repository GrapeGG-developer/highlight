package lol.purple.highlight;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/**
 * Движок триггеров: системные события + пользовательские правила + события GSP-плагина.
 * Островок всегда живёт, но виден только при событиях (если не включён постоянный режим).
 */
public class TriggerEngine {
    private static boolean started = false;
    private static long lastEventAt = 0;

    public static void start(Context c) {
        if (started) return;
        started = true;
        Context app = c.getApplicationContext();
        try {
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_POWER_CONNECTED);
            f.addAction(Intent.ACTION_POWER_DISCONNECTED);
            f.addAction(Intent.ACTION_BATTERY_LOW);
            f.addAction(Intent.ACTION_BATTERY_OKAY);
            f.addAction(Intent.ACTION_HEADSET_PLUG);
            f.addAction(Intent.ACTION_SCREEN_ON);
            app.registerReceiver(receiver, f);

            // события GSP-плагина (от другого APK)
            IntentFilter g = new IntentFilter("lol.purple.highlight.GSP_EVENT");
            if (Build.VERSION.SDK_INT >= 33)
                app.registerReceiver(gspReceiver, g, Context.RECEIVER_EXPORTED);
            else
                app.registerReceiver(gspReceiver, g);
        } catch (Exception ignored) {}

        Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    Prefs p = new Prefs(app);
                    if (p.autoUpdate()) Updater.check(app, true);
                } catch (Exception ignored) {}
                h.postDelayed(this, 6 * 3600_000L);
            }
        }, 3600_000L);
    }

    /** Антиспам: не чаще 1 события в 2 секунды. */
    private static boolean throttle() {
        long now = System.currentTimeMillis();
        if (now - lastEventAt < 2000) return true;
        lastEventAt = now;
        return false;
    }

    static final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            try {
                String a = i.getAction();
                if (a == null || throttle()) return;
                switch (a) {
                    case Intent.ACTION_POWER_CONNECTED:
                        if (new Prefs(c).vibOn()) SoundFx.hapticOk(c);
                        fire(c, "charging", "Зарядка подключена", "Батарея заряжается", "bolt", "#2BE07A");
                        break;
                    case Intent.ACTION_POWER_DISCONNECTED:
                        fire(c, "charging", "Зарядка отключена", "Кабель вынут", "battery", "#FFD24B");
                        break;
                    case Intent.ACTION_BATTERY_LOW:
                        if (new Prefs(c).vibOn()) SoundFx.hapticOk(c);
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
            } catch (Exception ignored) {}
        }
    };

    /** События GSP-плагина: команда с сервера → карточка в островке или настройка. */
    static final BroadcastReceiver gspReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            try {
                String cmd = i.getStringExtra("cmd");
                if ("config".equals(cmd)) {
                    // удалённая настройка с сервера
                    String key = i.getStringExtra("key");
                    String val = i.getStringExtra("value");
                    Prefs p = new Prefs(c);
                    if ("always_on".equals(key)) p.setAlwaysOn("1".equals(val));
                    else if ("sound".equals(key)) p.setSoundOn("1".equals(val));
                    else if ("vibrate".equals(key)) p.setVibOn("1".equals(val));
                    else if ("notify".equals(key)) p.setNotifyOn("1".equals(val));
                    else if ("pos".equals(key)) {
                        try { p.setPos(Integer.parseInt(val)); } catch (Exception ignored) {}
                    }
                    try { c.stopService(new Intent(c, IslandService.class)); } catch (Exception ignored) {}
                    try { c.startForegroundService(new Intent(c, IslandService.class)); } catch (Exception ignored) {}
                    return;
                }
                if ("update".equals(cmd)) {
                    Updater.check(c, false);
                    return;
                }
                if (throttle()) return;
                String t = i.getStringExtra("title");
                String x = i.getStringExtra("text");
                String color = i.getStringExtra("color");
                String icon = i.getStringExtra("icon");
                boolean snd = !"0".equals(i.getStringExtra("sound"));
                boolean vib = !"0".equals(i.getStringExtra("vibrate"));
                long dur = 6000;
                try {
                    String ds = i.getStringExtra("duration");
                    if (ds != null) dur = Math.max(1500, Math.min(15000, Long.parseLong(ds)));
                } catch (Exception ignored) {}
                Prefs p = new Prefs(c);
                if (snd && p.soundOn()) SoundFx.ok();
                if (vib && p.vibOn()) SoundFx.hapticOk(c);
                IslandService.show(c,
                        t == null ? "GSP" : t,
                        x == null ? "" : x,
                        CustomCard.iconRes(icon == null ? "star" : icon),
                        color == null ? "#B26FFF" : color,
                        dur, "gsp");
            } catch (Exception ignored) {}
        }
    };

    /** Системное событие + срабатывание пользовательских модов по триггеру. */
    public static void fire(Context c, String trigger, String title, String text, String icon, String color) {
        try {
            IslandService.show(c, title, text, CustomCard.iconRes(icon), color, 4500, null);
            for (CustomCard m : new CardStore(c).byTrigger(trigger))
                IslandService.show(c, m.name, m.text, CustomCard.iconRes(m.icon), m.color, 5000, m.id);
        } catch (Exception ignored) {}
    }
}
