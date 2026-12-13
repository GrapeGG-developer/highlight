package lol.purple.highlight;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Хранилище карточек-модов (JSON в SharedPreferences). */
public class CardStore {
    private final SharedPreferences sp;

    public CardStore(Context c) { sp = c.getSharedPreferences("highlight", Context.MODE_PRIVATE); }

    public List<CustomCard> all() {
        List<CustomCard> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("custom_cards", "[]"));
            for (int i = 0; i < arr.length(); i++)
                out.add(CustomCard.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignored) {}
        return out;
    }

    public void save(List<CustomCard> cards) {
        try {
            JSONArray arr = new JSONArray();
            for (CustomCard c : cards) arr.put(c.toJson());
            sp.edit().putString("custom_cards", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public void add(CustomCard c) {
        List<CustomCard> l = all();
        l.add(c);
        save(l);
    }

    public void update(CustomCard c) {
        List<CustomCard> l = all();
        for (int i = 0; i < l.size(); i++)
            if (l.get(i).id.equals(c.id)) { l.set(i, c); break; }
        save(l);
    }

    public void remove(String id) {
        List<CustomCard> l = all();
        for (int i = 0; i < l.size(); i++)
            if (l.get(i).id.equals(id)) { l.remove(i); break; }
        save(l);
    }

    public List<CustomCard> byTrigger(String trigger) {
        List<CustomCard> out = new ArrayList<>();
        for (CustomCard c : all())
            if (c.enabled && c.trigger.equals(trigger)) out.add(c);
        return out;
    }
}
