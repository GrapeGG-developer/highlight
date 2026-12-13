package lol.purple.highlight;

import org.json.JSONException;
import org.json.JSONObject;

/** Пользовательская карточка-мод (создаётся в конструкторе). */
public class CustomCard {
    public String id = String.valueOf(System.currentTimeMillis());
    public String name = "Мой мод";
    public String text = "Привет!";
    public String icon = "star";        // ключ иконки: clock|battery|bolt|bell|update|star|heart|game|rocket|moon
    public String color = "#6FC8FF";    // акцент
    public String trigger = "manual";   // manual|notify|charging|battery_low|headset|screen_on|interval
    public int intervalMin = 30;
    public boolean enabled = true;

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id); o.put("name", name); o.put("text", text);
        o.put("icon", icon); o.put("color", color); o.put("trigger", trigger);
        o.put("intervalMin", intervalMin); o.put("enabled", enabled);
        return o;
    }

    public static CustomCard fromJson(JSONObject o) {
        CustomCard c = new CustomCard();
        c.id = o.optString("id", c.id);
        c.name = o.optString("name", "Мод");
        c.text = o.optString("text", "");
        c.icon = o.optString("icon", "star");
        c.color = o.optString("color", "#6FC8FF");
        c.trigger = o.optString("trigger", "manual");
        c.intervalMin = o.optInt("intervalMin", 30);
        c.enabled = o.optBoolean("enabled", true);
        return c;
    }

    public static int iconRes(String key) {
        switch (key) {
            case "clock": return R.drawable.ic_clock;
            case "battery": return R.drawable.ic_battery;
            case "bolt": return R.drawable.ic_bolt;
            case "bell": return R.drawable.ic_bell;
            case "update": return R.drawable.ic_update;
            case "heart": return R.drawable.ic_heart;
            case "game": return R.drawable.ic_game;
            case "rocket": return R.drawable.ic_star;
            case "moon": return R.drawable.ic_star;
            default: return R.drawable.ic_star;
        }
    }
}
