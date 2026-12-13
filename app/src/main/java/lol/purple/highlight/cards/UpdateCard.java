package lol.purple.highlight.cards;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import lol.purple.highlight.R;
import lol.purple.highlight.Updater;

/** Обновления Highlight: текущая версия + проверка. */
public class UpdateCard implements Card {
    public String id() { return "update"; }
    public String title() { return "Обновления"; }
    public String compact(Context c) { return "v" + Updater.VERSION_NAME; }
    public int iconRes() { return R.drawable.ic_update; }
    public String accent() { return "#33D6FF"; }

    public View expanded(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(32, 24, 32, 24);
        TextView v = new TextView(c);
        v.setText("Highlight v" + Updater.VERSION_NAME + " (Build " + Updater.VERSION_CODE + ")");
        v.setTextSize(16);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Color.WHITE);
        TextView s = new TextView(c);
        s.setText("Канал: стабильный · проверка обновлений в настройках");
        s.setTextSize(13);
        s.setTextColor(Color.argb(200, 255, 255, 255));
        l.addView(v);
        l.addView(s);
        return l;
    }
}
