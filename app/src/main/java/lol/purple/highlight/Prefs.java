package lol.purple.highlight;

import android.content.Context;
import android.content.SharedPreferences;

/** Настройки островка. Все размеры — в dp. */
public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) { sp = c.getSharedPreferences("highlight", Context.MODE_PRIVATE); }

    // Сторона: 0 = правый край, 1 = левый край
    public int side() { return sp.getInt("side", 0); }
    public void setSide(int v) { sp.edit().putInt("side", v).apply(); }

    // Геометрия вертикальной пилюли (dp)
    public float margin() { return sp.getFloat("margin", 6f); }   // отступ от края
    public float len()    { return sp.getFloat("len", 150f); }    // длина (высота) пилюли
    public float thick()  { return sp.getFloat("thick", 38f); }   // толщина пилюли
    public void setMargin(float v) { sp.edit().putFloat("margin", v).apply(); }
    public void setLen(float v)    { sp.edit().putFloat("len", v).apply(); }
    public void setThick(float v)  { sp.edit().putFloat("thick", v).apply(); }

    // Карточки
    public boolean cardOn(String id) { return sp.getBoolean("card_" + id, true); }
    public void setCardOn(String id, boolean on) { sp.edit().putBoolean("card_" + id, on).apply(); }

    // Обновления
    public String channel() { return sp.getString("channel", "stable"); }
    public int lastCard()   { return sp.getInt("last_card", 0); }
    public void setLastCard(int i) { sp.edit().putInt("last_card", i).apply(); }
}
