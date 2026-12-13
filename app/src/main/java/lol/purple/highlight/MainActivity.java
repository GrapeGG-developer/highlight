package lol.purple.highlight;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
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

/** Настройки Highlight: разрешения, калибровка островка, карточки, GSP, обновления. */
public class MainActivity extends Activity {
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        prefs = new Prefs(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(48, 64, 48, 64);
        scroll.addView(body);

        body.addView(head("Highlight"));
        body.addView(sub("Динамический островок · Liquid Glass · Poco X8 Pro Max"));

        body.addView(head("Разрешения"));
        body.addView(btn("Поверх других окон (обязательно)", v -> startActivity(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        if (Build.VERSION.SDK_INT >= 33)
            body.addView(btn("Уведомления", v -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1)));

        body.addView(head("Островок"));
        body.addView(btn(IslandService.running ? "Выключить островок" : "Включить островок", v -> {
            if (IslandService.running) stopService(new Intent(this, IslandService.class));
            else startForegroundService(new Intent(this, IslandService.class));
            recreate();
        }));
        body.addView(seek("Отступ сверху (dp)", (int) prefs.offsetY(), 0, 80, val -> prefs.setOffsetY(val)));
        body.addView(seek("Сдвиг по X (dp)", (int) prefs.offsetX() + 100, -100, 100, val -> prefs.setOffsetX(val - 100)));
        body.addView(seek("Ширина пилюли (dp)", (int) prefs.pillW(), 60, 300, val -> prefs.setPillW(val)));
        body.addView(seek("Высота пилюли (dp)", (int) prefs.pillH(), 24, 60, val -> prefs.setPillH(val)));

        body.addView(head("Карточки"));
        for (lol.purple.highlight.cards.Card c : new lol.purple.highlight.cards.CardRegistry().all()) {
            final String id = c.id();
            body.addView(btn((prefs.cardOn(id) ? "[вкл] " : "[выкл] ") + c.title(), v -> {
                prefs.setCardOn(id, !prefs.cardOn(id));
                recreate();
            }));
        }

        body.addView(head("GSP (GrapeScript Plugin)"));
        body.addView(sub("Фоновый модуль без иконки. Сейчас ВЫКЛ — бережём батарею.\nВключается удалённо компанией через сервер."));
        body.addView(btn(prefs.gspEnabled() ? "GSP: локально включён" : "GSP: выключен", v ->
                Toast.makeText(this, "Управление GSP — через сервер компании", Toast.LENGTH_LONG).show()));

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
        lp.topMargin = 44;
        v.setLayoutParams(lp);
        return v;
    }

    private TextView sub(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(13);
        v.setTextColor(Color.argb(190, 255, 255, 255));
        return v;
    }

    private TextView btn(String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText("  " + t);
        v.setTextSize(15);
        v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMinHeight(110);
        v.setBackgroundColor(Color.argb(26, 255, 255, 255));
        v.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 12;
        v.setLayoutParams(lp);
        return v;
    }

    private View seek(String label, int start, int min, int max, IntCb cb) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, 16, 0, 8);
        TextView t = new TextView(this);
        t.setText(label);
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

    interface IntCb { void call(int v); }
}
