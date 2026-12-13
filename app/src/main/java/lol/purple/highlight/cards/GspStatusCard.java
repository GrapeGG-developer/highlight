package lol.purple.highlight.cards;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Статус GSP (GrapeScript Plugin): сейчас отключён — бережём батарею. */
public class GspStatusCard implements Card {
    public String id() { return "gsp"; }
    public String title() { return "GSP"; }
    public String compact() { return "GSP выкл"; }

    public View expanded(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(32, 24, 32, 24);
        TextView v = new TextView(c);
        v.setText("GrapeScript Plugin — выключен");
        v.setTextSize(16);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Color.WHITE);
        TextView s = new TextView(c);
        s.setText("Модуль работает в фоне только когда включён компанией.\nУправление — через сервер.");
        s.setTextSize(13);
        s.setGravity(Gravity.CENTER);
        s.setTextColor(Color.argb(200, 255, 255, 255));
        l.addView(v);
        l.addView(s);
        return l;
    }
}
