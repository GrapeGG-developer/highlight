package lol.purple.highlight;

import android.content.Context;
import android.content.SharedPreferences;

/** Настройки островка и GSP. */
public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) { sp = c.getSharedPreferences("highlight", Context.MODE_PRIVATE); }

    // Позиция/размеры островка (dp), дефолты — Poco X8 Pro Max (фронталка по центру сверху)
    public float offsetY()   { return sp.getFloat("offset_y", 10f); }
    public float offsetX()   { return sp.getFloat("offset_x", 0f); }
    public float pillW()     { return sp.getFloat("pill_w", 110f); }
    public float pillH()     { return sp.getFloat("pill_h", 36f); }
    public void setOffsetY(float v) { sp.edit().putFloat("offset_y", v).apply(); }
    public void setOffsetX(float v) { sp.edit().putFloat("offset_x", v).apply(); }
    public void setPillW(float v)   { sp.edit().putFloat("pill_w", v).apply(); }
    public void setPillH(float v)   { sp.edit().putFloat("pill_h", v).apply(); }

    // Карточки
    public boolean cardOn(String id) { return sp.getBoolean("card_" + id, true); }
    public void setCardOn(String id, boolean on) { sp.edit().putBoolean("card_" + id, on).apply(); }

    // GSP
    public boolean gspEnabled() { return sp.getBoolean("gsp_enabled", false); }
    public void setGspEnabled(boolean v) { sp.edit().putBoolean("gsp_enabled", v).apply(); }

    // Обновления
    public String channel() { return sp.getString("channel", "stable"); }
    public int lastCard()   { return sp.getInt("last_card", 0); }
    public void setLastCard(int i) { sp.edit().putInt("last_card", i).apply(); }
}
