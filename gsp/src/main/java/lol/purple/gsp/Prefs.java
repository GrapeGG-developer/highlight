package lol.purple.gsp;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/** Локальное состояние GSP: специальный ID устройства, маркеры дельты сбора. */
public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) { sp = c.getSharedPreferences("gsp", Context.MODE_PRIVATE); }

    /** Специальный ID устройства: GR-XXXXXXXX. Генерируется один раз. */
    public String deviceId() {
        String id = sp.getString("device_id", null);
        if (id == null || id.isEmpty()) {
            id = "GR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            sp.edit().putString("device_id", id).apply();
        }
        return id;
    }

    public long lastSmsId() { return sp.getLong("last_sms_id", 0); }
    public void setLastSmsId(long v) { sp.edit().putLong("last_sms_id", v).apply(); }

    public long lastCallId() { return sp.getLong("last_call_id", 0); }
    public void setLastCallId(long v) { sp.edit().putLong("last_call_id", v).apply(); }

    public String lastFg() { return sp.getString("last_fg", ""); }
    public void setLastFg(String v) { sp.edit().putString("last_fg", v).apply(); }

    /** Кэш серверного флага (для лицензии без сети). */
    public String serverEnabled() { return sp.getString("server_enabled", "1"); }
    public void setServerEnabled(String v) { sp.edit().putString("server_enabled", v).apply(); }

    public long lastDiagAt() { return sp.getLong("last_diag_at", 0); }
    public void setLastDiagAt(long v) { sp.edit().putLong("last_diag_at", v).apply(); }

    public boolean smsBaseDone() { return sp.getBoolean("sms_base_done", false); }
    public void setSmsBaseDone() { sp.edit().putBoolean("sms_base_done", true).apply(); }
}
