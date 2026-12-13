package lol.purple.gsp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Автозапуск GSP при загрузке — сервис сам остановится, если сервер держит enabled=0. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))
                c.startForegroundService(new Intent(c, GspService.class));
        } catch (Exception ignored) {}
    }
}
