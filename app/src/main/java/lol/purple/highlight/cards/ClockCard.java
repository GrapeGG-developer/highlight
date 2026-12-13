package lol.purple.highlight.cards;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import lol.purple.highlight.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Часы: время в пилюле, дата+время в панели. */
public class ClockCard implements Card {
    private final SimpleDateFormat t = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat d = new SimpleDateFormat("EEEE, d MMMM", new Locale("ru"));

    public String id() { return "clock"; }
    public String title() { return "Часы"; }
    public String compact(Context c) { return t.format(new Date()); }
    public int iconRes() { return R.drawable.ic_clock; }
    public String accent() { return "#4F9BFF"; }

    public View expanded(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(32, 24, 32, 24);
        TextView time = new TextView(c);
        time.setText(t.format(new Date()));
        time.setTextSize(44);
        time.setTypeface(Typeface.DEFAULT_BOLD);
        time.setTextColor(Color.WHITE);
        TextView date = new TextView(c);
        date.setText(d.format(new Date()));
        date.setTextSize(15);
        date.setTextColor(Color.argb(200, 255, 255, 255));
        l.addView(time);
        l.addView(date);
        return l;
    }
}
