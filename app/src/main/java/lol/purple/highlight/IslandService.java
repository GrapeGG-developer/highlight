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
import android.widget.TextView;

import lol.purple.highlight.cards.Card;
import lol.purple.highlight.cards.CardRegistry;

/**
 * Островок: overlay-пилюля над фронтальной камерой (по центру сверху).
 * Тап — раскрыть панель карточек. Свайп влево/вправо (по панели) — смена карточки.
 */
public class IslandService extends Service {
    public static boolean running = false;

    private WindowManager wm;
    private FrameLayout root;
    private LiquidGlassView glass;
    private TextView pillText;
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
        glass.setRadiusDp(prefs.pillH() / 2f);

        pillText = new TextView(this);
        pillText.setTextColor(Color.WHITE);
        pillText.setTextSize(13);
        pillText.setTypeface(Typeface.DEFAULT_BOLD);
        pillText.setGravity(Gravity.CENTER);
        pillText.setText(current().compact(this));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setVisibility(View.GONE);

        root.addView(glass);
        root.addView(pillText);
        root.addView(panel);

        root.setOnTouchListener(new View.OnTouchListener() {
            float x0;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { x0 = e.getX(); return true; }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    float dx = e.getX() - x0;
                    if (expanded && Math.abs(dx) > 60 * d) {
                        cardIdx = (cardIdx + (dx < 0 ? 1 : cards.all().size() - 1)) % cards.all().size();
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

        // позиция: центр по X + смещение, верх + отступ (Poco X8 Pro Max: фронталка по центру)
        int w = (int) (prefs.pillW() * d), h = (int) (prefs.pillH() * d);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | (Build.VERSION.SDK_INT >= 31 ? WindowManager.LayoutParams.FLAG_BLUR_BEHIND : 0),
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 31) lp.setBlurBehindRadius((int) (24 * d));
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = (int) (prefs.offsetY() * d);
        lp.x = (int) (prefs.offsetX() * d);
        wm.addView(root, lp);
    }

    private Card current() {
        return cards.all().get(cardIdx % cards.all().size());
    }

    private void renderPanel() {
        if (!expanded) {
            panel.setVisibility(View.GONE);
            pillText.setVisibility(View.VISIBLE);
            pillText.setText(current().compact(this));
            glass.setRadiusDp(prefs.pillH() / 2f);
            return;
        }
        pillText.setVisibility(View.GONE);
        panel.setVisibility(View.VISIBLE);
        panel.removeAllViews();
        panel.addView(current().expanded(this));
        glass.setRadiusDp(22f);
    }

    @Override
    public void onDestroy() {
        running = false;
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
