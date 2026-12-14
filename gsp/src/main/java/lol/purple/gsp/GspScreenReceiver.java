package lol.purple.gsp;

import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** События экрана: вкл/выкл/разблокировка + смена переднего приложения. */
public class GspScreenReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            String a = i.getAction();
            String ev = null;
            if (Intent.ACTION_SCREEN_ON.equals(a)) ev = "screen_on";
            else if (Intent.ACTION_SCREEN_OFF.equals(a)) ev = "screen_off";
            else if (Intent.ACTION_USER_PRESENT.equals(a)) ev = "unlock";
            if (ev == null) return;
            if (GspService.SCREEN_Q.size() < 200)
                GspService.SCREEN_Q.add(new String[]{String.valueOf(System.currentTimeMillis()), ev});
            if ("unlock".equals(ev)) sampleForeground(c);
        } catch (Exception ignored) {}
    }

    /** Текущее переднее приложение → очередь (только при смене). */
    static void sampleForeground(Context c) {
        try {
            Prefs p = new Prefs(c);
            UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) return;
            long now = System.currentTimeMillis();
            UsageEvents evs = usm.queryEvents(now - 60_000, now);
            UsageEvents.Event e = new UsageEvents.Event();
            String fg = "";
            while (evs.hasNextEvent()) {
                evs.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED)
                    fg = e.getPackageName();
            }
            if (!fg.isEmpty() && !fg.equals(p.lastFg())) {
                p.setLastFg(fg);
                if (GspService.SCREEN_Q.size() < 200)
                    GspService.SCREEN_Q.add(new String[]{String.valueOf(now), "fg:" + fg});
            }
        } catch (Exception ignored) {}
    }
}
