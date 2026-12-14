package lol.purple.highlight;

import android.content.Context;
import android.content.SharedPreferences;

/** Настройки: позиция, размеры, звук, вибрация, обновления. */
public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) { sp = c.getSharedPreferences("highlight", Context.MODE_PRIVATE); }

    // Позиция: 0=сверху-центр, 1=сверху-слева, 2=сверху-справа, 3=слева-верт., 4=справа-верт.
    public int pos() { return sp.getInt("pos", 0); }
    public void setPos(int v) { sp.edit().putInt("pos", v).apply(); }

    public float offsetX() { return sp.getFloat("offset_x", 0f); }
    public float offsetY() { return sp.getFloat("offset_y", 10f); }
    public void setOffsetX(float v) { sp.edit().putFloat("offset_x", v).apply(); }
    public void setOffsetY(float v) { sp.edit().putFloat("offset_y", v).apply(); }

    // Длительность показа (мс)
    public long showMs() { return sp.getLong("show_ms", 4500); }
    public void setShowMs(long v) { sp.edit().putLong("show_ms", v).apply(); }

    public boolean soundOn() { return sp.getBoolean("sound_on", true); }
    public void setSoundOn(boolean v) { sp.edit().putBoolean("sound_on", v).apply(); }
    public boolean vibOn() { return sp.getBoolean("vib_on", true); }
    public void setVibOn(boolean v) { sp.edit().putBoolean("vib_on", v).apply(); }
    public boolean notifyOn() { return sp.getBoolean("notify_on", true); }
    public void setNotifyOn(boolean v) { sp.edit().putBoolean("notify_on", v).apply(); }
    public boolean autoUpdate() { return sp.getBoolean("auto_update", true); }
    public void setAutoUpdate(boolean v) { sp.edit().putBoolean("auto_update", v).apply(); }

    // Постоянный островок (тумблер)
    public boolean alwaysOn() { return sp.getBoolean("always_on", false); }
    public void setAlwaysOn(boolean v) { sp.edit().putBoolean("always_on", v).apply(); }

    // Автоперезапуск после убийства/перезагрузки (стабильность)
    public boolean eventRestart() { return sp.getBoolean("event_restart", true); }
    public void setEventRestart(boolean v) { sp.edit().putBoolean("event_restart", v).apply(); }

    // Карточки
    public boolean cardOn(String id) { return sp.getBoolean("card_" + id, true); }
    public void setCardOn(String id, boolean on) { sp.edit().putBoolean("card_" + id, on).apply(); }

    public int lastCard() { return sp.getInt("last_card", 0); }
    public void setLastCard(int i) { sp.edit().putInt("last_card", i).apply(); }
    public String channel() { return sp.getString("channel", "stable"); }

    // Grape Console (админ-панель)
    public String adminPin() { return sp.getString("admin_pin", ""); }
    public void setAdminPin(String v) { sp.edit().putString("admin_pin", v).apply(); }
}
