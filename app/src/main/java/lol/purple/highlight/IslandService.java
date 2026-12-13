package lol.purple.highlight;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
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

import lol.purple.highlight.cards.Card;
import lol.purple.highlight.cards.CardRegistry;

/**
 * Островок v2 «Корона»: живёт всегда, показывается только при событиях.
 * Анимации появления/скрытия, тап → раскрытие, свайп → смена карточки.
 * БЕЗ размытия (MIUI-урок!), окно строго по размеру, касания проходят насквозь.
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
    private Runnable hideJob, tickJob;

    /** Показать событие в островке. */
    public static void show(Context c, String t, String x, int iconRes, String color, long autoHideMs, String tag) {
        Intent i = new Intent(c, IslandService.class);
        i.putExtra("t", t); i.putExtra("x", x); i.putExtra("icon", iconRes);
        i.putExtra("color", color); i.putExtra("hide", autoHideMs); i.putExtra("tag", tag);
        c.startForegroundService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        prefs = new Prefs(this);
        cards = new CardRegistry();
        cardIdx = prefs.lastCard();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else
            startForeground(1, notification());
        buildView();
        TriggerEngine.start(this);
    }

    private Notification notification() {
        String ch = "island";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel(ch, "Островок", NotificationManager.IMPORTANCE_MIN));
        return new Notification.Builder(this, ch)
                .setSmallIcon(R.drawable.ic_update)
                .setContentTitle("Highlight")
                .setContentText("Островок готов к событиям")
                .setOngoing(true)
                .build();
    }

    private void buildView() {
        float d = getResources().getDisplayMetrics().density;
        root = new FrameLayout(this);

        glass = new LiquidGlassView(this);
        glass.setRadiusDp(24);

        row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int)(14*d), 0, (int)(16*d), 0);
        icon = new ImageView(this);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams((int)(28*d), (int)(28*d));
        ilp.rightMargin = (int)(10*d);
        icon.setLayoutParams(ilp);
        LinearLayout.LayoutParams col = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(this);
        title.setTextSize(13); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(Color.WHITE);
        text = new TextView(this);
        text.setTextSize(11); text.setTextColor(Color.argb(210,255,255,255));
        text.setMaxLines(1);
        txtCol.addView(title); txtCol.addView(text);
        row.addView(icon); row.addView(txtCol, col);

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
                float d = getResources().getDisplayMetrics().density;
                if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); return true; }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    float dx = e.getX() - x0, dy = e.getY() - y0;
                    if (Math.abs(dx) > 56*d || Math.abs(dy) > 56*d) {
                        int dir = (Math.abs(dx) > Math.abs(dy)) ? (dx < 0 ? 1 : -1) : (dy < 0 ? 1 : -1);
                        cardIdx = (cardIdx + dir + cards.all().size()) % cards.all().size();
                        prefs.setLastCard(cardIdx);
                        if (prefs.vibOn()) SoundFx.hapticTick(IslandService.this);
                        render();
                    } else {
                        if (!expanded && currentTag != null && currentTag.startsWith("update:")) {
                            Updater.onTap(IslandService.this, currentTag);
                            animateOut();
                            return true;
                        }
                        expanded = !expanded;
                        if (prefs.vibOn()) SoundFx.hapticPop(IslandService.this);
                        if (prefs.soundOn()) { if (expanded) SoundFx.show(); else SoundFx.hide(); }
                        render();
                    }
                    return true;
                }
                return false;
            }
        });

        // начинаем невидимыми: островок живёт, но ждёт событий
        root.setVisibility(View.GONE);
        wm.addView(root, makeParams());
        startTicker();
    }

    private WindowManager.LayoutParams makeParams() {
        float d = getResources().getDisplayMetrics().density;
        int pos = prefs.pos();
        int w, h;
        if (expanded) { w = (int)(300*d); h = (int)(272*d); }
        else if (pos >= 3) { w = (int)(48*d); h = (int)(170*d); }   // боковой вертикальный
        else { w = (int)(250*d); h = (int)(50*d); }                  // верхний горизонтальный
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
            panel.addView(current().expanded(this));
            panel.addView(panelHint);
        } else {
            glass.setRadiusDp(side ? 24 : 25);
        }
        if (root.getWindowToken() != null) wm.updateViewLayout(root, makeParams());
    }

    private float d() { return getResources().getDisplayMetrics().density; }

    private Card current() { return cards.all().get(cardIdx % cards.all().size()); }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && i.hasExtra("t")) {
            final String t = i.getStringExtra("t");
            final String x = i.getStringExtra("x");
            final int ic = i.getIntExtra("icon", R.drawable.ic_star);
            final String color = i.getStringExtra("color");
            final long hideMs = i.getLongExtra("hide", prefs.showMs());
            currentTag = i.getStringExtra("tag");
            icon.setImageResource(ic);
            title.setText(t);
            text.setText(x == null ? "" : x);
            if (color != null) glass.setAccent(Color.parseColor(color));
            animateIn();
            if (prefs.soundOn()) SoundFx.show();
            if (prefs.vibOn()) SoundFx.hapticPop(this);
            if (hideJob != null) tick.removeCallbacks(hideJob);
            hideJob = () -> { if (!expanded) animateOut(); };
            tick.postDelayed(hideJob, hideMs);
        }
        return START_STICKY;
    }

    private void animateIn() {
        boolean side = prefs.pos() >= 3;
        visible = true;
        root.setVisibility(View.VISIBLE);
        root.setAlpha(0f);
        if (side) root.setTranslationX(prefs.pos() == 3 ? -120 : 120);
        else root.setTranslationY(-90);
        root.setScaleX(0.85f); root.setScaleY(0.85f);
        root.animate().alpha(1f).translationX(0).translationY(0).scaleX(1f).scaleY(1f)
                .setDuration(320).setInterpolator(new OvershootInterpolator(1.15f)).start();
    }

    private void animateOut() {
        if (!visible) return;
        visible = false;
        expanded = false;
        boolean side = prefs.pos() >= 3;
        if (prefs.soundOn()) SoundFx.hide();
        root.animate().alpha(0f)
                .translationY(side ? 0 : -70).translationX(side ? (prefs.pos() == 3 ? -100 : 100) : 0)
                .scaleX(0.88f).scaleY(0.88f)
                .setDuration(240).setListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator a) {
                        if (!visible) { root.setVisibility(View.GONE); render(); }
                    }
                }).start();
    }

    /** Реалтайм: обновление контента раз в секунду, пока островок виден. */
    private void startTicker() {
        tickJob = new Runnable() {
            @Override public void run() {
                if (visible && !expanded) {
                    Card c = current();
                    text.setText(c.compact(IslandService.this));
                    title.setText(c.title());
                    icon.setImageResource(c.iconRes());
                }
                tick.postDelayed(this, 1000);
            }
        };
        tick.post(tickJob);
    }

    @Override
    public void onDestroy() {
        running = false;
        tick.removeCallbacksAndMessages(null);
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
