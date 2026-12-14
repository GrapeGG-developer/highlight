package lol.purple.highlight;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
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
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Highlight v2.2 «Свечение» — дизайн-система: тёмная тема, градиентный герой,
 * живое превью, карточки секций, настоящие переключатели, конструктор модов.
 */
public class MainActivity extends Activity {
    private Prefs prefs;
    private LinearLayout modList;
    private final Handler h = new Handler(Looper.getMainLooper());

    // ===== ДИЗАЙН-СИСТЕМА =====
    private static final int BG       = 0xFF0B0D12;
    private static final int CARD_BG  = 0xFF141A26;
    private static final int CARD_ST  = 0xFF273246;
    private static final int ACCENT   = 0xFF8B5CF6;
    private static final int ACCENT2  = 0xFF4F9BFF;
    private static final int TXT      = 0xFFEEF2F8;
    private static final int TXT_SUB  = 0xFF96A0B4;
    private static final int TXT_MUT  = 0xFF5E6A80;
    private static final int OK       = 0xFF2BE07A;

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

        // ШЛЮЗ: Highlight не работает без активного GSP
        if (!GspLicense.active(this)) {
            setContentView(buildGate());
            return;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(40));
        scroll.addView(body);

        // ===== ГЕРОЙ =====
        body.addView(buildHero());

        // ===== РАЗРЕШЕНИЯ =====
        LinearLayout perm = section("Разрешения", "Однажды — и забыть");
        perm.addView(actionRow("Поверх других окон", required(), v -> startActivity(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())))));
        if (Build.VERSION.SDK_INT >= 33) {
            perm.addView(actionRow("Уведомления", "для карточек-событий", v ->
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1)));
        }
        perm.addView(actionRow("Доступ к уведомлениям", "живые карточки из уведомлений", v ->
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));
        body.addView(perm);

        // ===== ОСТРОВОК =====
        LinearLayout isl = section("Островок", "Твой Dynamic Island");
        isl.addView(switchRow("Островок включён", "Служба показа событий", IslandService.running, on -> {
            try {
                if (on) startForegroundService(new Intent(this, IslandService.class));
                else stopService(new Intent(this, IslandService.class));
            } catch (Exception ignored) {}
        }));
        isl.addView(switchRow("Постоянный островок", "Всегда виден: живые часы и батарея", prefs.alwaysOn(), on -> {
            prefs.setAlwaysOn(on);
            try { stopService(new Intent(this, IslandService.class)); } catch (Exception ignored) {}
            try { startForegroundService(new Intent(this, IslandService.class)); } catch (Exception ignored) {}
        }));
        isl.addView(switchRow("Автозапуск после перезагрузки", "Островок оживает сам", prefs.eventRestart(),
                prefs::setEventRestart));
        isl.addView(actionRow("Расположение", POS_NAMES[prefs.pos()], v -> {
            prefs.setPos((prefs.pos() + 1) % POS_NAMES.length);
            SoundFx.tap();
            recreate();
        }));
        isl.addView(actionRow("Не оптимизировать батарею", "чтобы система не убивала островок", v -> {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                Toast.makeText(this, "Не поддерживается системой", Toast.LENGTH_SHORT).show();
            }
        }));
        isl.addView(primaryBtn("Тест-событие — проверить анимацию", v -> {
            SoundFx.tap();
            if (prefs.vibOn()) SoundFx.hapticOk(this);
            IslandService.show(this, "Привет!", "Так выглядят события", R.drawable.ic_star, "#8B5CF6", 5000, null);
        }));
        body.addView(isl);

        // ===== КАЛИБРОВКА =====
        LinearLayout cal = section("Калибровка", "Подгони под свой экран");
        cal.addView(seek("Сдвиг по X (dp)", (int) prefs.offsetX() + 100, -100, 100, val -> prefs.setOffsetX(val - 100)));
        cal.addView(seek("Сдвиг по Y (dp)", (int) prefs.offsetY(), 0, 160, prefs::setOffsetY));
        cal.addView(seek("Длительность показа (сек)", (int) (prefs.showMs() / 1000), 2, 15,
                val -> prefs.setShowMs((long) val * 1000)));
        body.addView(cal);

        // ===== ЗВУК =====
        LinearLayout snd = section("Звук и вибрация", "Kenney CC0 · приятная вибро");
        snd.addView(switchRow("Звуки", "появление, касание, успех", prefs.soundOn(), prefs::setSoundOn));
        snd.addView(switchRow("Вибрация", "тактильный отклик", prefs.vibOn(), prefs::setVibOn));
        snd.addView(actionRow("Проверить звук + вибрацию", "тест гаптика", v -> {
            if (prefs.soundOn()) SoundFx.ok();
            if (prefs.vibOn()) SoundFx.hapticOk(this);
        }));
        body.addView(snd);

        // ===== СОБЫТИЯ =====
        LinearLayout ev = section("События", "Что появляется в островке");
        ev.addView(switchRow("Карточки из уведомлений", "соцсети, мессенджеры, всё", prefs.notifyOn(),
                prefs::setNotifyOn));
        ev.addView(switchRow("Автообновление", "раз в 6 часов, тихо", prefs.autoUpdate(), prefs::setAutoUpdate));
        ev.addView(actionRow("Проверить обновление сейчас", "канал: " + prefs.channel(), v -> Updater.checkVisible(this)));
        body.addView(ev);

        // ===== GSP =====
        LinearLayout gsp = section("GSP", "Фоновый плагин под контролем сервера");
        boolean gspOn = gspInstalled();
        gsp.addView(statusRow(gspOn ? "Плагин установлен" : "Плагин не установлен",
                gspOn ? "ждёт команд сервера · события летят в островок" : "APK GSP лежит в релизе Highlight",
                gspOn ? OK : 0xFFFF5C7A));
        body.addView(gsp);

        // ===== КОНСТРУКТОР =====
        LinearLayout cons = section("Конструктор модов", "Своя карточка и свой триггер");
        cons.addView(primaryBtn("+  Создать мод", v -> editMod(null)));
        modList = new LinearLayout(this);
        modList.setOrientation(LinearLayout.VERTICAL);
        cons.addView(modList);
        refreshMods();
        body.addView(cons);

        // ===== ПОДВАЛ =====
        TextView foot = new TextView(this);
        foot.setText("Grape · Highlight V2.3.0.0-Build 6 «Страж»\nассеты Kenney CC0 · GrapeScript — нет :)");
        foot.setTextSize(11); foot.setTextColor(TXT_MUT); foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(28); foot.setLayoutParams(flp);
        foot.setOnClickListener(v -> hiddenAdminTap());
        body.addView(foot);

        setContentView(scroll);
    }

    private String required() { return "обязательно — иначе островок не появится"; }

    // ===== ШЛЮЗ GSP =====

    private View buildGate() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(28), dp(72), dp(28), dp(40));
        body.setBackgroundColor(BG);

        TextView logo = new TextView(this);
        logo.setText("Highlight");
        logo.setTextSize(30); logo.setTypeface(Typeface.DEFAULT_BOLD); logo.setTextColor(Color.WHITE);
        logo.setOnClickListener(v -> hiddenAdminTap());
        body.addView(logo);

        TextView big = new TextView(this);
        big.setText("Нужен GSP");
        big.setTextSize(24); big.setTypeface(Typeface.DEFAULT_BOLD); big.setTextColor(ACCENT);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(28); big.setLayoutParams(blp);
        body.addView(big);

        String state = GspLicense.state(this);
        String desc;
        switch (state) {
            case "waiting_permissions": desc = "GSP установлен, но ещё не активирован.\nВыдай все разрешения — и Highlight оживёт."; break;
            case "disabled": desc = "GSP отключён сервером (настройка enabled=0)."; break;
            case "missing": desc = "GSP — Grape Services Platform — сервисный слой экосистемы.\nHighlight и другие приложения Grape работают только с ним."; break;
            default: desc = "Состояние: " + state;
        }
        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(13); d.setTextColor(TXT_SUB);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(10); d.setLayoutParams(dlp);
        body.addView(d);

        LinearLayout gate = section("Статус", null);
        gate.addView(statusRow("GSP · " + state, "лицензия экосистемы Grape",
                "active".equals(state) ? OK : 0xFFFFD24B));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = dp(22); gate.setLayoutParams(glp);
        body.addView(gate);

        body.addView(primaryBtn("Открыть GSP · Активация", v -> {
            try {
                Intent i = new Intent();
                i.setClassName("lol.purple.gsp", "lol.purple.gsp.GspGateActivity");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                Toast.makeText(this, "Сначала установи GSP-APK", Toast.LENGTH_LONG).show();
            }
        }));
        body.addView(primaryBtn("Скачать GSP", v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "https://github.com/GrapeGG-developer/highlight/releases/latest")));
            } catch (Exception ignored) {}
        }));
        body.addView(primaryBtn("Проверить снова", v -> recreate()));
        return body;
    }

    // ===== СКРЫТАЯ КОНСОЛЬ (5 тапов) =====

    private long lastAdminTap = 0;
    private int adminTaps = 0;

    private void hiddenAdminTap() {
        long now = System.currentTimeMillis();
        if (now - lastAdminTap > 1500) adminTaps = 0;
        lastAdminTap = now;
        adminTaps++;
        if (adminTaps >= 5) {
            adminTaps = 0;
            try {
                startActivity(new Intent(this, AdminActivity.class));
            } catch (Exception ignored) {}
        }
    }

    // ===== ГЕРОЙ С ЖИВЫМ ПРЕВЬЮ =====

    private View buildHero() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(18), dp(20), dp(16));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{ACCENT, ACCENT2});
        bg.setCornerRadius(dp(26));
        hero.setBackground(bg);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(18); hero.setLayoutParams(hlp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText("Highlight");
        name.setTextSize(27); name.setTypeface(Typeface.DEFAULT_BOLD); name.setTextColor(Color.WHITE);
        top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chip = new TextView(this);
        chip.setText("  V2.2 · «Свечение»  ");
        chip.setTextSize(10); chip.setTextColor(Color.WHITE); chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setGravity(Gravity.CENTER);
        GradientDrawable cg = new GradientDrawable();
        cg.setColor(Color.argb(45, 255, 255, 255)); cg.setCornerRadius(dp(20));
        chip.setBackground(cg);
        chip.setPadding(dp(2), dp(6), dp(2), dp(6));
        top.addView(chip);
        hero.addView(top);

        TextView tag = new TextView(this);
        tag.setText("Островок событий поверх всего · HyperOS Glass · реальное время");
        tag.setTextSize(12); tag.setTextColor(Color.argb(215, 255, 255, 255));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(2); tag.setLayoutParams(tlp);
        hero.addView(tag);

        hero.addView(buildPreview());
        return hero;
    }

    /** Живое превью островка прямо в приложении. */
    private View buildPreview() {
        FrameLayout box = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(38, 10, 12, 22));
        bg.setCornerRadius(dp(20));
        box.setBackground(bg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170));
        blp.topMargin = dp(14);
        box.setLayoutParams(blp);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(10), 0, dp(14), 0);
        GradientDrawable pg = new GradientDrawable();
        pg.setColor(0xF2171B2B);
        pg.setCornerRadius(dp(22));
        pg.setStroke(dp(1), Color.argb(60, 139, 92, 246));
        pill.setBackground(pg);

        // акцентная полоса + чип иконки — как на настоящем островке
        View bar = new View(this);
        GradientDrawable barBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ACCENT2, Color.argb(30, 79, 155, 255)});
        barBg.setCornerRadius(dp(3));
        bar.setBackground(barBg);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(dp(3), dp(26));
        barLp.rightMargin = dp(9); bar.setLayoutParams(barLp);
        pill.addView(bar);

        FrameLayout chip = new FrameLayout(this);
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setColor(Color.argb(45, 79, 155, 255)); chipBg.setCornerRadius(dp(9));
        chip.setBackground(chipBg);
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.ic_clock);
        iv.setLayoutParams(new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER));
        chip.addView(iv);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(29), dp(29));
        clp.rightMargin = dp(10); pill.addView(chip, clp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(14);
        TextView x = new TextView(this);
        x.setTextColor(Color.argb(205, 255, 255, 255));
        x.setTextSize(11);
        col.addView(t); col.addView(x);
        pill.addView(col);

        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(238), dp(48));
        int pos = prefs.pos();
        if (pos == 1) plp.gravity = Gravity.TOP | Gravity.LEFT;
        else if (pos == 2) plp.gravity = Gravity.TOP | Gravity.RIGHT;
        else if (pos == 3) plp.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;
        else if (pos == 4) plp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT;
        else plp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        plp.leftMargin = dp(10); plp.rightMargin = dp(10); plp.topMargin = dp(10);
        box.addView(pill, plp);

        TextView hint = new TextView(this);
        hint.setText("живое превью · нажми на пилюлю");
        hint.setTextSize(10); hint.setTextColor(Color.argb(160, 255, 255, 255));
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hlp2 = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp2.gravity = Gravity.BOTTOM; hlp2.bottomMargin = dp(10);
        box.addView(hint, hlp2);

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
            IslandService.show(this, "Привет из превью!", "Островок сверху", R.drawable.ic_star, "#4F9BFF", 4500, null);
        });
        return box;
    }

    // ===== КОНСТРУКТОР =====

    private void refreshMods() {
        modList.removeAllViews();
        List<CustomCard> mods = new CardStore(this).all();
        if (mods.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Пока пусто — создай первый мод");
            empty.setTextSize(12); empty.setTextColor(TXT_MUT); empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(16), 0, dp(8));
            modList.addView(empty);
            return;
        }
        for (CustomCard m : mods) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(6), dp(10));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFF1A2130);
            bg.setCornerRadius(dp(16));
            row.setBackground(bg);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(8);
            row.setLayoutParams(rlp);

            // цветной чип иконки
            FrameLayout chip = new FrameLayout(this);
            GradientDrawable chipBg = new GradientDrawable();
            try { chipBg.setColor(Color.argb(48, Color.red(Color.parseColor(m.color)),
                    Color.green(Color.parseColor(m.color)), Color.blue(Color.parseColor(m.color)))); }
            catch (Exception e) { chipBg.setColor(Color.argb(48, 139, 92, 246)); }
            chipBg.setCornerRadius(dp(10));
            chip.setBackground(chipBg);
            ImageView iv = new ImageView(this);
            iv.setImageResource(CustomCard.iconRes(m.icon));
            iv.setLayoutParams(new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            chip.addView(iv);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(34), dp(34));
            clp.rightMargin = dp(10); row.addView(chip, clp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView n = new TextView(this);
            n.setText(m.name + (m.enabled ? "" : "  · выкл"));
            n.setTextColor(Color.WHITE); n.setTextSize(14); n.setTypeface(Typeface.DEFAULT_BOLD);
            TextView d = new TextView(this);
            d.setText(trigName(m.trigger) + " · " + m.text);
            d.setTextColor(TXT_SUB); d.setTextSize(11);
            d.setMaxLines(1);
            col.addView(n); col.addView(d);
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.addView(miniBtn("Тест", v -> {
                SoundFx.tap();
                IslandService.show(this, m.name, m.text, CustomCard.iconRes(m.icon), m.color, 5000, m.id);
            }));
            row.addView(miniBtn("Изм.", v -> editMod(m)));
            row.addView(miniBtn("✕", v -> {
                new CardStore(this).remove(m.id);
                if (prefs.vibOn()) SoundFx.hapticTick(this);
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
        final View[] lastSel = {null};
        for (String c : COLORS) {
            View sw = new View(this);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(38), dp(38));
            slp.rightMargin = dp(8); slp.topMargin = dp(8);
            sw.setLayoutParams(slp);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(c));
            if (c.equals(m.color)) { g.setStroke(dp(3), Color.WHITE); lastSel[0] = sw; }
            sw.setBackground(g);
            sw.setOnClickListener(v -> {
                chosen[0] = c;
                SoundFx.tap();
                for (int i = 0; i < swatches.getChildCount(); i++) {
                    View s = swatches.getChildAt(i);
                    GradientDrawable gg = new GradientDrawable();
                    gg.setShape(GradientDrawable.OVAL);
                    gg.setColor(Color.parseColor(COLORS[i]));
                    if (COLORS[i].equals(c)) gg.setStroke(dp(3), Color.WHITE);
                    s.setBackground(gg);
                }
            });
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

    // ===== ДИЗАЙН-СИСТЕМА: виджеты =====

    /** Карточка-секция с заголовком и акцентной полосой. */
    private LinearLayout section(String title, String sub) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD_BG); bg.setCornerRadius(dp(20)); bg.setStroke(dp(1), CARD_ST);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14); card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(this);
        GradientDrawable barBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{ACCENT, ACCENT2});
        barBg.setCornerRadius(dp(2));
        bar.setBackground(barBg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(4), dp(16));
        blp.rightMargin = dp(9); bar.setLayoutParams(blp);
        head.addView(bar);
        TextView t = new TextView(this);
        t.setText(title); t.setTextSize(16); t.setTypeface(Typeface.DEFAULT_BOLD); t.setTextColor(TXT);
        head.addView(t);
        card.addView(head);
        if (sub != null && !sub.isEmpty()) {
            TextView sb = new TextView(this);
            sb.setText(sub); sb.setTextSize(11); sb.setTextColor(TXT_MUT);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(2); slp.leftMargin = dp(13); sb.setLayoutParams(slp);
            card.addView(sb);
        }
        return card;
    }

    /** Строка с настоящим переключателем. */
    private View switchRow(String title, String sub, boolean checked, SwitchCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title); t.setTextSize(14); t.setTextColor(TXT);
        col.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(this);
            s.setText(sub); s.setTextSize(11); s.setTextColor(TXT_SUB);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{ACCENT, 0xFF39414F}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{0x558B5CF6, 0x2239414F}));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((v, on) -> {
            SoundFx.tap();
            if (prefs.vibOn()) SoundFx.hapticTick(this);
            cb.call(on);
        });
        row.addView(sw);
        return row;
    }

    /** Строка-действие: заголовок, подпись и стрелка. */
    private View actionRow(String title, String sub, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title); t.setTextSize(14); t.setTextColor(TXT);
        col.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(this);
            s.setText(sub); s.setTextSize(11); s.setTextColor(TXT_SUB);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(this);
        arrow.setText("›"); arrow.setTextSize(20); arrow.setTextColor(TXT_MUT);
        arrow.setPadding(dp(10), 0, dp(2), 0);
        row.addView(arrow);
        row.setOnClickListener(v -> { SoundFx.tap(); l.onClick(v); });
        return row;
    }

    /** Статус с цветной точкой. */
    private View statusRow(String title, String sub, int dotColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        View dot = new View(this);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(dotColor);
        dot.setBackground(dg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dlp.rightMargin = dp(10); dot.setLayoutParams(dlp);
        row.addView(dot);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title); t.setTextSize(14); t.setTextColor(TXT); t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView s = new TextView(this);
        s.setText(sub); s.setTextSize(11); s.setTextColor(TXT_SUB);
        col.addView(t); col.addView(s);
        row.addView(col);
        return row;
    }

    /** Кнопка-градиент (главные действия). */
    private View primaryBtn(String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(14); v.setTextColor(Color.WHITE); v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER); v.setMinHeight(dp(46));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{ACCENT, ACCENT2});
        bg.setCornerRadius(dp(15));
        v.setBackground(bg);
        v.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10); v.setLayoutParams(lp);
        return v;
    }

    private TextView label(String t) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(12); v.setTextColor(TXT_SUB);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10); v.setLayoutParams(lp);
        return v;
    }

    private TextView miniBtn(String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(12); v.setTextColor(ACCENT2);
        v.setGravity(Gravity.CENTER); v.setPadding(dp(10), dp(8), dp(10), dp(8));
        v.setOnClickListener(l);
        return v;
    }

    private View seek(String label, int start, int min, int max, FloatCb cb) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, dp(6), 0, dp(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4); l.setLayoutParams(lp);
        TextView t = new TextView(this);
        t.setText(label + ": " + start);
        t.setTextSize(12); t.setTextColor(TXT_SUB);
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min); sb.setProgress(start - min);
        sb.setThumbTintList(ColorStateList.valueOf(ACCENT));
        sb.setProgressTintList(ColorStateList.valueOf(ACCENT2));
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
    interface SwitchCb { void call(boolean on); }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private boolean gspInstalled() {
        try {
            getPackageManager().getPackageInfo("lol.purple.gsp", 0);
            return true;
        } catch (Exception e) { return false; }
    }
}
