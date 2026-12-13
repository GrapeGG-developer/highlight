package lol.purple.highlight.cards;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Батарея: процент в пилюле, процент+состояние в панели. */
public class BatteryCard implements Card {
    private int pct(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return -1;
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        return scale > 0 ? (level * 100 / scale) : -1;
    }

    public String id() { return "battery"; }
    public String title() { return "Батарея"; }
    public String compact() { return pctCache + "%"; }

    private String pctCache = "--";

    public void tick() { /* обновляется при показе, см. compactImpl */ }

    public String compactImpl(Context c) { pctCache = pct(c) + ""; return pctCache; }

    public View expanded(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(32, 24, 32, 24);
        TextView v = new TextView(c);
        v.setText(pct(c) + "%");
        v.setTextSize(40);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Color.WHITE);
        TextView s = new TextView(c);
        s.setText("Заряд батареи");
        s.setTextSize(14);
        s.setTextColor(Color.argb(200, 255, 255, 255));
        l.addView(v);
        l.addView(s);
        return l;
    }
}
