package lol.purple.highlight;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Автозапуск островка после перезагрузки (стабильность). */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(i.getAction())) {
                if (!GspLicense.active(c)) return;
                if (new Prefs(c).eventRestart() || new Prefs(c).alwaysOn())
                    c.startForegroundService(new Intent(c, IslandService.class));
            }
        } catch (Exception ignored) {}
    }
}
