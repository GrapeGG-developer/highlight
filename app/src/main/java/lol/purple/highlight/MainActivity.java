package lol.purple.highlight;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Highlight v2 «Корона»: живое превью островка сверху, калибровка, звуки/вибрация,
 * автообновление и КОНСТРУКТОР карточек-модов с триггерами.
 */
public class MainActivity extends Activity {
    private Prefs prefs;
    private LinearLayout modList;
    private final Handler h = new Handler(Looper.getMainLooper());

    private static final String[] POS_NAMES = {
            "Сверху — по центру", "Сверху — слева", "Сверху — справа", "Слева — вертикально", "Справа — вертикально"};
    private static final String[] ICON_KEYS = {"star","clock","battery","bolt","bell","update","heart","game"};
    private static final String[] ICON_NAMES = {"Звезда","Часы","Батарея","Молния","Колокол","Обновление","Сердце","Игра"};
    private static final String[] TRIG_KEYS = {"manual","notify","charging","battery_low","headset","screen_on","interval"};
    private static final String[] TRIG_NAMES = {"Вручную","Уведомление","Зарядка","Низкий заряд","Наушники","Экран включён","Каждые N минут"};
    private static final String[] COLORS = {"#6FC8FF","#2BE07A","#FFD24B","#FF5C7A","#B26FFF","#FF9D4D"};

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        prefs = new Prefs(this);
        SoundFx.init(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0E0C16);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(24), dp(20), dp(48));
        scroll.addView(body);

        body.addView(head("Highlight"));
        body.addView(sub("Островок «Корона» · HyperOS 4 Glass · V" + Updater.VERSION_NAME));

        // ===== ЖИВОЕ ПРЕВЬЮ =====
        body.addView(head("Живое превью (что сверху)"));
        body.addView(buildPreview());

        // ===== РАЗРЕШЕНИЯ =====
        body.addView(head("Разрешения"));
        body.addView(btn("Поверх других окон (обязательно)", v -> startActivity(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        if (Build.VERSION.SDK_INT >= 33)
            body.addView(btn("Уведомления", v -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1)));
        body.addView(btn("Доступ к уведомлениям (для карточек)", v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));

        // ===== ОСТРОВОК =====
        body.addView(head("Островок"));
        body.addView(btn(IslandService.running ? "Островок: работает" : "Островок: выключен", v -> {
            if (IslandService.running) stopService(new Intent(this, IslandService.class));
            else startForegroundService(new Intent(this, IslandService.class));
            recreate();
        }));
        body.addView(btn("Расположение: " + POS_NAMES[prefs.pos()], v -> {
            prefs.setPos((prefs.pos() + 1) % POS_NAMES.length);
            recreate();
        }));
        body.addView(btn("Тест-событие (проверить анимацию)", v -> {
            SoundFx.tap();
            IslandService.show(this, "Привет!", "Так выглядят события", R.drawable.ic_star, "#6FC8FF", 5000, null);
        }));
        body.addView(btn((prefs.alwaysOn() ? "[вкл] " : "[выкл] ") + "Постоянный островок (всегда виден)", v -> {
            prefs.setAlwaysOn(!prefs.alwaysOn());
            try { stopService(new Intent(this, IslandService.class)); } catch (Exception ignored) {}
            try { startForegroundService(new Intent(this, IslandService.class)); } catch (Exception ignored) {}
            recreate();
        }));
        body.addView(btn((prefs.eventRestart() ? "[вкл] " : "[выкл] ") + "Автозапуск после перезагрузки", v -> {
            prefs.setEventRestart(!prefs.eventRestart());
            recreate();
        }));
        body.addView(btn("Не оптимизировать батарею (стабильность)", v -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                Toast.makeText(this, "Не поддерживается системой", Toast.LENGTH_SHORT).show();
            }
        }));
        body.addView(seek("Сдвиг по X (dp)", (int) prefs.offsetX() + 100, -100, 100, val -> prefs.setOffsetX(val - 100)));
        body.addView(seek("Сдвиг по Y (dp)", (int) prefs.offsetY(), 0, 160, prefs::setOffsetY));
        body.addView(seek("Длительность показа (сек)", (int) (prefs.showMs() / 1000), 2, 15,
                val -> prefs.setShowMs((long) (val * 1000))));

        // ===== ЗВУК И ВИБРАЦИЯ =====
        body.addView(head("Звук и вибрация"));
        body.addView(btn((prefs.soundOn() ? "[вкл] " : "[выкл] ") + "Звуки (Kenney CC0)", v -> {
            prefs.setSoundOn(!prefs.soundOn()); recreate();
        }));
        body.addView(btn((prefs.vibOn() ? "[вкл] " : "[выкл] ") + "Вибрация", v -> {
            prefs.setVibOn(!prefs.vibOn()); recreate();
        }));
        body.addView(btn("Проверить звук + вибрацию", v -> {
            if (prefs.soundOn()) SoundFx.ok();
            if (prefs.vibOn()) SoundFx.hapticOk(this);
        }));

        // ===== СОБЫТИЯ =====
        body.addView(head("События"));
        body.addView(btn((prefs.notifyOn() ? "[вкл] " : "[выкл] ") + "Карточки из уведомлений", v -> {
            prefs.setNotifyOn(!prefs.notifyOn()); recreate();
        }));
        body.addView(btn((prefs.autoUpdate() ? "[вкл] " : "[выкл] ") + "Автообновление (раз в 6 часов)", v -> {
            prefs.setAutoUpdate(!prefs.autoUpdate()); recreate();
        }));
        body.addView(btn("Проверить обновление сейчас", v -> Updater.checkVisible(this)));

        // ===== GSP =====
        body.addView(head("GSP (фоновый плагин)"));
        body.addView(sub("Управляется сервером компании: команды и события приходят в островок.\nОтдельный APK без иконки на рабочем столе."));
        body.addView(btn(gspInstalled() ? "GSP: установлен, ждёт команд сервера" : "GSP: не установлен (APK в релизе)", v -> {
            Toast.makeText(this, gspInstalled()
                    ? "Управление GSP — удалённо через сервер (Turso)"
                    : "Установи GSP-APK из релиза Highlight", Toast.LENGTH_LONG).show();
        }));

        // ===== КОНСТРУКТОР МОДОВ =====
        body.addView(head("Конструктор модов и триггеров"));
        body.addView(sub("Создай свою карточку и выбери, когда она появится."));
        body.addView(btn("+ Создать мод", v -> editMod(null)));
        modList = new LinearLayout(this);
        modList.setOrientation(LinearLayout.VERTICAL);
        body.addView(modList);
        refreshMods();

        setContentView(scroll);
    }

    /** Живое превью островка прямо в приложении. */
    private View buildPreview() {
        FrameLayout box = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1A1726);
        bg.setCornerRadius(dp(20));
        box.setBackground(bg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
        blp.topMargin = dp(8);
        box.setLayoutParams(blp);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(12), 0, dp(14), 0);
        GradientDrawable pg = new GradientDrawable();
        pg.setColor(0xF0241E38);
        pg.setCornerRadius(dp(22));
        pill.setBackground(pg);
        pill.setElevation(dp(6));

        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.ic_clock);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(26), dp(26));
        ilp.rightMargin = dp(8);
        iv.setLayoutParams(ilp);
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(13);
        TextView x = new TextView(this);
        x.setTextColor(Color.argb(200, 255, 255, 255));
        x.setTextSize(11);

        pill.addView(iv);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(t);
        col.addView(x);
        pill.addView(col);

        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(230), dp(46));
        int pos = prefs.pos();
        if (pos == 1) plp.gravity = Gravity.TOP | Gravity.LEFT;
        else if (pos == 2) plp.gravity = Gravity.TOP | Gravity.RIGHT;
        else if (pos == 3) plp.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;
        else if (pos == 4) plp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT;
        else plp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        plp.leftMargin = dp(10); plp.rightMargin = dp(10); plp.topMargin = dp(8);
        box.addView(pill, plp);

        // живые часы в превью
        Runnable tick = new Runnable() {
            @Override public void run() {
                t.setText(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date()));
                x.setText("события появляются здесь");
                h.postDelayed(this, 1000);
            }
        };
        h.post(tick);

        pill.setOnClickListener(v -> {
            SoundFx.tap();
            IslandService.show(this, "Привет из превью!", "Островок сверху", R.drawable.ic_star, "#6FC8FF", 4500, null);
        });
        return box;
    }

    // ===== КОНСТРУКТОР =====

    private void refreshMods() {
        modList.removeAllViews();
        List<CustomCard> mods = new CardStore(this).all();
        for (CustomCard m : mods) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(6), dp(8), dp(6));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(18, 255, 255, 255));
            bg.setCornerRadius(dp(14));
            row.setBackground(bg);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(8);
            row.setLayoutParams(rlp);

            ImageView iv = new ImageView(this);
            iv.setImageResource(CustomCard.iconRes(m.icon));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(30), dp(30));
            ilp.rightMargin = dp(10);
            iv.setLayoutParams(ilp);
            row.addView(iv);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView n = new TextView(this);
            n.setText(m.name + (m.enabled ? "" : "  [выкл]"));
            n.setTextColor(Color.WHITE); n.setTextSize(14); n.setTypeface(Typeface.DEFAULT_BOLD);
            TextView d = new TextView(this);
            d.setText("Триггер: " + trigName(m.trigger) + " · " + m.text);
            d.setTextColor(Color.argb(180, 255, 255, 255)); d.setTextSize(11);
            col.addView(n); col.addView(d);
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.addView(miniBtn("Тест", v -> {
                SoundFx.tap();
                IslandService.show(this, m.name, m.text, CustomCard.iconRes(m.icon), m.color, 5000, m.id);
            }));
            row.addView(miniBtn("Изм.", v -> editMod(m)));
            row.addView(miniBtn("X", v -> {
                new CardStore(this).remove(m.id);
                refreshMods();
            }));
            modList.addView(row);
        }
    }

    private String trigName(String key) {
        for (int i = 0; i < TRIG_KEYS.length; i++) if (TRIG_KEYS[i].equals(key)) return TRIG_NAMES[i];
        return key;
    }

    private void editMod(CustomCard existing) {
        CustomCard m = existing != null ? existing : new CustomCard();
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(8), dp(24), dp(8));

        EditText name = new EditText(this);
        name.setHint("Название мода"); name.setText(m.name);
        EditText text = new EditText(this);
        text.setHint("Текст карточки"); text.setText(m.text);

        Spinner icon = new Spinner(this);
        icon.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, ICON_NAMES));
        for (int i = 0; i < ICON_KEYS.length; i++) if (ICON_KEYS[i].equals(m.icon)) icon.setSelection(i);

        Spinner trig = new Spinner(this);
        trig.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, TRIG_NAMES));
        for (int i = 0; i < TRIG_KEYS.length; i++) if (TRIG_KEYS[i].equals(m.trigger)) trig.setSelection(i);

        EditText interval = new EditText(this);
        interval.setHint("Интервал (минут)"); interval.setInputType(InputType.TYPE_CLASS_NUMBER);
        interval.setText(String.valueOf(m.intervalMin));

        // свотчи цветов
        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        final String[] chosen = {m.color};
        for (String c : COLORS) {
            View sw = new View(this);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(36), dp(36));
            slp.rightMargin = dp(8); slp.topMargin = dp(8);
            sw.setLayoutParams(slp);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(c));
            sw.setBackground(g);
            sw.setOnClickListener(v -> { chosen[0] = c; SoundFx.tap(); });
            swatches.addView(sw);
        }

        form.addView(label("Название")); form.addView(name);
        form.addView(label("Текст")); form.addView(text);
        form.addView(label("Иконка")); form.addView(icon);
        form.addView(label("Цвет")); form.addView(swatches);
        form.addView(label("Триггер")); form.addView(trig);
        form.addView(label("Интервал")); form.addView(interval);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Новый мод" : "Изменить мод")
                .setView(form)
                .setPositiveButton("Сохранить", (d, w) -> {
                    m.name = name.getText().toString();
                    m.text = text.getText().toString();
                    m.icon = ICON_KEYS[icon.getSelectedItemPosition()];
                    m.trigger = TRIG_KEYS[trig.getSelectedItemPosition()];
                    m.color = chosen[0];
                    try { m.intervalMin = Integer.parseInt(interval.getText().toString()); } catch (Exception ignored) {}
                    CardStore st = new CardStore(this);
                    if (existing == null) st.add(m); else st.update(m);
                    SoundFx.ok();
                    if (prefs.vibOn()) SoundFx.hapticOk(this);
                    refreshMods();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ===== ВСПОМОГАТЕЛЬНОЕ =====

    private TextView head(String t) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(19); v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(0xFF6FC8FF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(26); v.setLayoutParams(lp);
        return v;
    }

    private TextView sub(String t) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(13); v.setTextColor(Color.argb(190, 255, 255, 255));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6); v.setLayoutParams(lp);
        return v;
    }

    private TextView label(String t) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(12); v.setTextColor(Color.argb(170, 255, 255, 255));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10); v.setLayoutParams(lp);
        return v;
    }

    private TextView btn(String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText("  " + t); v.setTextSize(15); v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER_VERTICAL); v.setMinHeight(dp(48));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(22, 255, 255, 255)); bg.setCornerRadius(dp(14));
        v.setBackground(bg); v.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8); v.setLayoutParams(lp);
        return v;
    }

    private TextView miniBtn(String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(12); v.setTextColor(0xFF6FC8FF);
        v.setGravity(Gravity.CENTER); v.setPadding(dp(10), dp(8), dp(10), dp(8));
        v.setOnClickListener(l);
        return v;
    }

    private View seek(String label, int start, int min, int max, FloatCb cb) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, dp(8), 0, dp(2));
        TextView t = new TextView(this);
        t.setText(label + ": " + start);
        t.setTextSize(13); t.setTextColor(Color.argb(190, 255, 255, 255));
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min); sb.setProgress(start - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                t.setText(label + ": " + (p + min));
                if (u) cb.call(p + min);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        l.addView(t); l.addView(sb);
        return l;
    }

    interface FloatCb { void call(float v); }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private boolean gspInstalled() {
        try {
            getPackageManager().getPackageInfo("lol.purple.gsp", 0);
            return true;
        } catch (Exception e) { return false; }
    }
}
