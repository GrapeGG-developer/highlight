package lol.purple.highlight;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import lol.purple.highlight.cards.Card;
import lol.purple.highlight.cards.CardRegistry;

/**
 * Островок «Кромка»: вертикальная пилюля у БОКОВОГО края экрана.
 * - Касания МИМО пилюли проходят в приложения ниже (FLAG_NOT_TOUCH_MODAL) — экран НЕ блокируется.
 * - БЕЗ размытия (на MIUI/HyperOS blur-behind накрывает весь экран).
 * - Тап — раскрыть карточку. Свайп ВВЕРХ/ВНИЗ по раскрытой панели — смена карточки.
 */
public class IslandService extends Service {
    public static boolean running = false;

    private WindowManager wm;
    private FrameLayout root;
    private LiquidGlassView glass;
    private VerticalTextView pillText;
    private LinearLayout panel;
    private Prefs prefs;
    private CardRegistry cards;
    private int cardIdx = 0;
    private boolean expanded = false;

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
    }

    private Notification notification() {
        String ch = "island";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel(ch, "Островок", NotificationManager.IMPORTANCE_MIN));
        return new Notification.Builder(this, ch)
                .setSmallIcon(R.drawable.ic_island)
                .setContentTitle("Highlight")
                .setContentText("Островок активен")
                .setOngoing(true)
                .build();
    }

    private void buildView() {
        float d = getResources().getDisplayMetrics().density;
        root = new FrameLayout(this);

        glass = new LiquidGlassView(this);
        glass.setRadiusDp(prefs.thick() / 2f);

        pillText = new VerticalTextView(this);
        pillText.setTextColor(Color.WHITE);
        pillText.setTextSize(12);
        pillText.setTypeface(Typeface.DEFAULT_BOLD);
        pillText.setGravity(Gravity.CENTER);
        pillText.setText(current().compact(this));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setVisibility(View.GONE);

        root.addView(glass);
        root.addView(pillText);
        root.addView(panel);

        root.setOnTouchListener(new View.OnTouchListener() {
            float y0;
            @Override public boolean onTouch(View v, MotionEvent e) {
                float d = getResources().getDisplayMetrics().density;
                if (e.getAction() == MotionEvent.ACTION_DOWN) { y0 = e.getY(); return true; }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    float dy = e.getY() - y0;
                    if (expanded && Math.abs(dy) > 60 * d) {
                        cardIdx = (cardIdx + (dy < 0 ? 1 : cards.all().size() - 1)) % cards.all().size();
                        prefs.setLastCard(cardIdx);
                        renderPanel();
                    } else {
                        expanded = !expanded;
                        renderPanel();
                    }
                    return true;
                }
                return false;
            }
        });

        // окно СТРОГО по размеру пилюли: чужие касания проходят насквозь
        root.setLayoutParams(new FrameLayout.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT));
        wm.addView(root, makeParams());
    }

    private WindowManager.LayoutParams makeParams() {
        float d = getResources().getDisplayMetrics().density;
        int w = expanded ? (int) (230 * d) : (int) (prefs.thick() * d);
        int h = expanded ? (int) (300 * d) : (int) (prefs.len() * d);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = (prefs.side() == 1 ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL;
        lp.x = (int) (prefs.margin() * d);
        return lp;
    }

    private void relayout() {
        if (root != null && root.getWindowToken() != null) wm.updateViewLayout(root, makeParams());
    }

    private Card current() {
        return cards.all().get(cardIdx % cards.all().size());
    }

    private void renderPanel() {
        if (!expanded) {
            panel.setVisibility(View.GONE);
            pillText.setVisibility(View.VISIBLE);
            pillText.setText(current().compact(this));
            glass.setRadiusDp(prefs.thick() / 2f);
            relayout();
            return;
        }
        pillText.setVisibility(View.GONE);
        panel.setVisibility(View.VISIBLE);
        panel.removeAllViews();
        panel.addView(current().expanded(this));
        glass.setRadiusDp(20f);
        relayout();
    }

    @Override
    public void onDestroy() {
        running = false;
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
