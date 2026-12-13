package lol.purple.highlight;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** Настройки Highlight: разрешения, калибровка бокового островка, карточки, обновления. */
public class MainActivity extends Activity {
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        prefs = new Prefs(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF121018);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(28), dp(20), dp(40));
        scroll.addView(body);

        body.addView(head("Highlight"));
        body.addView(sub("Островок «Кромка» · Liquid Glass · Poco X8 Pro Max / X3 Pro"));

        body.addView(head("Разрешения"));
        body.addView(btn("Поверх других окон (обязательно)", v -> startActivity(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        if (Build.VERSION.SDK_INT >= 33)
            body.addView(btn("Уведомления", v -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1)));
        body.addView(sub("На MIUI/HyperOS также включите «Показывать всплывающие окна» в настройках приложения."));

        body.addView(head("Островок"));
        body.addView(btn(IslandService.running ? "Выключить островок" : "Включить островок", v -> {
            if (IslandService.running) stopService(new Intent(this, IslandService.class));
            else startForegroundService(new Intent(this, IslandService.class));
            recreate();
        }));
        body.addView(btn(prefs.side() == 1 ? "Сторона: левый край" : "Сторона: правый край", v -> {
            prefs.setSide(prefs.side() == 1 ? 0 : 1);
            recreate();
        }));
        body.addView(seek("Отступ от края (dp)", (int) prefs.margin(), 0, 40, prefs::setMargin));
        body.addView(seek("Длина пилюли (dp)", (int) prefs.len(), 80, 320, prefs::setLen));
        body.addView(seek("Толщина пилюли (dp)", (int) prefs.thick(), 26, 64, prefs::setThick));

        body.addView(head("Карточки"));
        for (lol.purple.highlight.cards.Card c : new lol.purple.highlight.cards.CardRegistry().all()) {
            final String id = c.id();
            body.addView(btn((prefs.cardOn(id) ? "[вкл] " : "[выкл] ") + c.title(), v -> {
                prefs.setCardOn(id, !prefs.cardOn(id));
                recreate();
            }));
        }

        body.addView(head("Обновления"));
        body.addView(btn("Проверить обновление", v -> new Updater(this).check(true)));
        body.addView(sub("Версия " + Updater.VERSION_NAME + " · Build " + Updater.VERSION_CODE));

        setContentView(scroll);
    }

    private TextView head(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(19);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(0xFF6FC8FF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(26);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView sub(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(13);
        v.setTextColor(Color.argb(190, 255, 255, 255));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView btn(String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText("  " + t);
        v.setTextSize(15);
        v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMinHeight(dp(48));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(22, 255, 255, 255));
        bg.setCornerRadius(dp(14));
        v.setBackground(bg);
        v.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        v.setLayoutParams(lp);
        return v;
    }

    private View seek(String label, int start, int min, int max, FloatCb cb) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, dp(8), 0, dp(2));
        TextView t = new TextView(this);
        t.setText(label + ": " + start);
        t.setTextSize(13);
        t.setTextColor(Color.argb(190, 255, 255, 255));
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(start - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                t.setText(label + ": " + (p + min));
                if (u) cb.call(p + min);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        l.addView(t);
        l.addView(sb);
        return l;
    }

    interface FloatCb { void call(float v); }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
