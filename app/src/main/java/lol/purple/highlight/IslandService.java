package lol.purple.highlight;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import lol.purple.highlight.cards.Card;
import lol.purple.highlight.cards.CardRegistry;

/**
 * Островок «Корона» v2.1 «Якорь»:
 * — события: появляется с анимацией, скрывается сам;
 * — ПОСТОЯННЫЙ РЕЖИМ (тумблер): островок всегда виден (живые часы/батарея);
 * — стабильность: защита от падений, восстановление после убийства, безопасные цвета.
 * БЕЗ размытия (MIUI-урок!), окно по размеру, касания проходят насквозь.
 */
public class IslandService extends Service {
    public static boolean running = false;

    private WindowManager wm;
    private FrameLayout root;
    private LiquidGlassView glass;
    private LinearLayout row, panel;
    private ImageView icon;
    private TextView title, text, panelHint;
    private Prefs prefs;
    private CardRegistry cards;
    private int cardIdx = 0;
    private boolean expanded = false, visible = false;
    private String currentTag = null;
    private final Handler tick = new Handler(Looper.getMainLooper());
    private Runnable hideJob;
    private View accentBar;
    private FrameLayout iconChip;
    private int battPct = -1;

    private final BroadcastReceiver battReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { onBattery(i); }
    };

    private void onBattery(Intent i) {
        try {
            int lvl = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
            int sc = Math.max(1, i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100));
            battPct = lvl >= 0 ? lvl * 100 / sc : -1;
        } catch (Exception ignored) {}
    }

    /** Показать событие в островке (безопасно). */
    public static void show(Context c, String t, String x, int iconRes, String color, long autoHideMs, String tag) {
        try {
            Intent i = new Intent(c, IslandService.class);
            i.putExtra("t", t == null ? "" : t);
            i.putExtra("x", x == null ? "" : x);
            i.putExtra("icon", iconRes);
            i.putExtra("color", color == null ? "#6FC8FF" : color);
            i.putExtra("hide", autoHideMs);
            i.putExtra("tag", tag);
            c.startForegroundService(i);
        } catch (Exception ignored) {}
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // Лицензия экосистемы: без активного GSP островок не работает
        if (!GspLicense.active(this)) {
            running = false;
            try { stopSelf(); } catch (Exception ignored) {}
            return;
        }
        running = true;
        prefs = new Prefs(this);
        cards = new CardRegistry();
        cardIdx = prefs.lastCard();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        try {
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(1, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else
                startForeground(1, notification());
        } catch (Exception ignored) {}
        buildView();
        TriggerEngine.start(this);
        try {
            IntentFilter bf = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent bs = registerReceiver(null, bf);
            if (bs != null) onBattery(bs);
            registerReceiver(battReceiver, bf);
        } catch (Exception ignored) {}
    }

    private Notification notification() {
        String ch = "island";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null)
            nm.createNotificationChannel(new NotificationChannel(ch, "Островок", NotificationManager.IMPORTANCE_MIN));
        return new Notification.Builder(this, ch)
                .setSmallIcon(R.drawable.ic_update)
                .setContentTitle("Highlight")
                .setContentText(prefs != null && prefs.alwaysOn() ? "Островок активен постоянно" : "Островок готов к событиям")
                .setOngoing(true)
                .build();
    }

    private void buildView() {
        float d = d();
        root = new FrameLayout(this);
        glass = new LiquidGlassView(this);
        glass.setRadiusDp(24);

        row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int)(14*d), 0, (int)(16*d), 0);
        icon = new ImageView(this);
        icon.setLayoutParams(new FrameLayout.LayoutParams((int)(18*d), (int)(18*d), Gravity.CENTER));
        iconChip = new FrameLayout(this);
        iconChip.addView(icon);
        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(this);
        title.setTextSize(14); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(Color.WHITE);
        text = new TextView(this);
        text.setTextSize(12); text.setTextColor(Color.argb(215,255,255,255));
        text.setMaxLines(1);
        txtCol.addView(title); txtCol.addView(text);
        accentBar = new View(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams((int)(3*d), (int)(30*d));
        blp.rightMargin = (int)(10*d);
        accentBar.setLayoutParams(blp);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams((int)(30*d), (int)(30*d));
        clp.rightMargin = (int)(10*d);
        applyAccent("#6FC8FF");
        row.addView(accentBar);
        row.addView(iconChip, clp);
        row.addView(txtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding((int)(16*d), (int)(12*d), (int)(16*d), (int)(12*d));
        panel.setVisibility(View.GONE);
        panelHint = new TextView(this);
        panelHint.setTextSize(10); panelHint.setTextColor(Color.argb(150,255,255,255));
        panelHint.setGravity(Gravity.CENTER);
        panelHint.setText("свайп — смена · тап — свернуть");

        root.addView(glass);
        root.addView(row);
        root.addView(panel);

        root.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0;
            @Override public boolean onTouch(View v, MotionEvent e) {
                try {
                    float dd = d();
                    if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); return true; }
                    if (e.getAction() == MotionEvent.ACTION_UP) {
                        float dx = e.getX() - x0, dy = e.getY() - y0;
                        if (Math.abs(dx) > 56*dd || Math.abs(dy) > 56*dd) {
                            int dir = (Math.abs(dx) > Math.abs(dy)) ? (dx < 0 ? 1 : -1) : (dy < 0 ? 1 : -1);
                            int n = Math.max(1, cards.all().size());
                            cardIdx = ((cardIdx + dir) % n + n) % n;
                            prefs.setLastCard(cardIdx);
                            if (prefs.vibOn()) SoundFx.hapticTick(IslandService.this);
                            render();
                        } else {
                            if (!expanded && currentTag != null && currentTag.startsWith("update:")) {
                                Updater.onTap(IslandService.this, currentTag);
                                if (!prefs.alwaysOn()) animateOut();
                                return true;
                            }
                            expanded = !expanded;
                            if (prefs.vibOn()) SoundFx.hapticPop(IslandService.this);
                            if (prefs.soundOn()) { if (expanded) SoundFx.show(); else SoundFx.hide(); }
                            render();
                        }
                        return true;
                    }
                } catch (Exception ignored) {}
                return false;
            }
        });

        root.setVisibility(View.GONE);
        try { wm.addView(root, makeParams()); } catch (Exception ignored) {}
        startTicker();

        // постоянный режим — показываем сразу
        if (prefs.alwaysOn()) postIdle();
    }

    private WindowManager.LayoutParams makeParams() {
        float d = d();
        int pos = prefs.pos();
        int w, h;
        if (expanded) { w = (int)(300*d); h = (int)(272*d); }
        else if (pos >= 3) { w = (int)(48*d); h = (int)(170*d); }
        else { w = (int)(250*d); h = (int)(50*d); }
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        switch (pos) {
            case 1: lp.gravity = Gravity.TOP | Gravity.LEFT; break;
            case 2: lp.gravity = Gravity.TOP | Gravity.RIGHT; break;
            case 3: lp.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT; break;
            case 4: lp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT; break;
            default: lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        }
        lp.x = (int)(prefs.offsetX() * d);
        lp.y = (int)(prefs.offsetY() * d);
        return lp;
    }

    private void render() {
        try {
            boolean side = prefs.pos() >= 3 && !expanded;
            row.setVisibility(expanded ? View.GONE : View.VISIBLE);
            panel.setVisibility(expanded ? View.VISIBLE : View.GONE);
            if (expanded) {
                panel.removeAllViews();
                Card c = current();
                ImageView iv = new ImageView(this);
                iv.setImageResource(c.iconRes());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int)(44*d()), (int)(44*d()));
                lp.gravity = Gravity.CENTER_HORIZONTAL;
                iv.setLayoutParams(lp);
                panel.addView(iv);
                panel.addView(c.expanded(this));
                panel.addView(panelHint);
            } else {
                glass.setRadiusDp(side ? 24 : 25);
                applyAccent(current().accent());
            }
            if (root != null && root.getWindowToken() != null) wm.updateViewLayout(root, makeParams());
        } catch (Exception ignored) {}
    }

    private float d() { return getResources().getDisplayMetrics().density; }

    /** Акцентная подсветка островка (цветная полоса + чип иконки) — безопасный парсинг. */
    private void applyAccent(String colorSafe) {
        int c;
        try {
            c = Color.parseColor(colorSafe == null ? "#6FC8FF" : colorSafe);
        } catch (Exception e) {
            c = Color.parseColor("#6FC8FF");
        }
        try {
            if (accentBar != null) {
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{c, Color.argb(25, Color.red(c), Color.green(c), Color.blue(c))});
                g.setCornerRadius(4 * d());
                accentBar.setBackground(g);
            }
            if (iconChip != null) {
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(10 * d());
                g.setColor(Color.argb(45, Color.red(c), Color.green(c), Color.blue(c)));
                iconChip.setBackground(g);
            }
        } catch (Exception ignored) {}
    }

    private Card current() {
        try { return cards.all().get(((cardIdx % cards.all().size()) + cards.all().size()) % cards.all().size()); }
        catch (Exception e) { return cards.all().get(0); }
    }

    /** Состояние «постоянного островка»: живые часы + батарея. */
    private void postIdle() {
        try {
            visible = true;
            currentTag = null;
            icon.setImageResource(R.drawable.ic_clock);
            applyAccent("#6FC8FF");
            title.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
            text.setText((battPct >= 0 ? battPct + "% · " : "") + "Готов к событиям");
            root.setVisibility(View.VISIBLE);
            root.setAlpha(1f);
            root.setTranslationX(0); root.setTranslationY(0);
            root.setScaleX(1f); root.setScaleY(1f);
            if (root.getWindowToken() != null) wm.updateViewLayout(root, makeParams());
        } catch (Exception ignored) {}
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        try {
            if (i != null && i.hasExtra("t")) {
                final String t = i.getStringExtra("t");
                final String x = i.getStringExtra("x");
                final int ic = i.getIntExtra("icon", R.drawable.ic_star);
                final String color = i.getStringExtra("color");
                final long hideMs = i.getLongExtra("hide", prefs.showMs());
                currentTag = i.getStringExtra("tag");
                icon.setImageResource(ic);
                applyAccent(color);
                title.setText(t);
                text.setText(x == null ? "" : x);
                try { glass.setAccent(Color.parseColor(color)); } catch (Exception e) { glass.setAccent(Color.parseColor("#6FC8FF")); }
                animateIn();
                if (prefs.soundOn()) SoundFx.show();
                if (prefs.vibOn()) SoundFx.hapticPop(this);
                if (hideJob != null) tick.removeCallbacks(hideJob);
                hideJob = () -> {
                    if (!expanded) {
                        if (prefs.alwaysOn()) postIdle();
                        else animateOut();
                    }
                };
                tick.postDelayed(hideJob, hideMs);
            } else if (prefs.alwaysOn() && !visible) {
                postIdle();
            }
        } catch (Exception ignored) {}
        return START_STICKY;
    }

    private void animateIn() {
        try {
            boolean side = prefs.pos() >= 3;
            root.animate().cancel();
            visible = true;
            root.setVisibility(View.VISIBLE);
            root.setAlpha(0f);
            if (side) root.setTranslationX(prefs.pos() == 3 ? -120 : 120);
            else root.setTranslationY(-90);
            root.setScaleX(0.85f); root.setScaleY(0.85f);
            root.animate().alpha(1f).translationX(0).translationY(0).scaleX(1f).scaleY(1f)
                    .setDuration(320).setInterpolator(new OvershootInterpolator(1.15f)).start();
        } catch (Exception ignored) {}
    }

    private void animateOut() {
        try {
            if (!visible) return;
            visible = false;
            expanded = false;
            boolean side = prefs.pos() >= 3;
            if (prefs.soundOn()) SoundFx.hide();
            root.animate().cancel();
            root.animate().alpha(0f)
                    .translationY(side ? 0 : -70).translationX(side ? (prefs.pos() == 3 ? -100 : 100) : 0)
                    .scaleX(0.88f).scaleY(0.88f)
                    .setDuration(240).setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator a) {
                            if (!visible && !prefs.alwaysOn()) {
                                root.setVisibility(View.GONE);
                                render();
                            } else if (prefs.alwaysOn()) {
                                postIdle();
                            }
                        }
                    }).start();
        } catch (Exception ignored) {}
    }

    /** Реалтайм: часы/батарея раз в секунду, пока островок виден. */
    private void startTicker() {
        tick.post(new Runnable() {
            @Override public void run() {
                try {
                    if (visible && !expanded) {
                        if (currentTag == null && prefs.alwaysOn()) {
                            title.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
                            text.setText(current().compact(IslandService.this)
                                    + (battPct >= 0 ? " · " + battPct + "%" : "") + " · готов");
                        }
                    }
                } catch (Exception ignored) {}
                tick.postDelayed(this, 1000);
            }
        });
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // перезапуск, если систему убили (стабильность)
        try {
            if (prefs.alwaysOn() || prefs.eventRestart())
                startForegroundService(new Intent(this, IslandService.class));
        } catch (Exception ignored) {}
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        running = false;
        tick.removeCallbacksAndMessages(null);
        try { if (root != null) wm.removeView(root); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
