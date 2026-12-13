package lol.purple.highlight;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/** Звуки (Kenney CC0) + приятная вибрация. */
public class SoundFx {
    private static SoundPool pool;
    private static int sShow, sHide, sTap, sSwitch, sSuccess, sUpdate;
    private static boolean loaded = false;

    @SuppressWarnings("deprecation")
    public static void init(Context c) {
        if (pool != null) return;
        pool = new SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        sShow = pool.load(c, R.raw.fx_show, 1);
        sHide = pool.load(c, R.raw.fx_hide, 1);
        sTap = pool.load(c, R.raw.fx_tap, 1);
        sSwitch = pool.load(c, R.raw.fx_switch, 1);
        sSuccess = pool.load(c, R.raw.fx_success, 1);
        sUpdate = pool.load(c, R.raw.fx_update, 1);
        loaded = true;
    }

    private static void play(int id) {
        if (loaded && pool != null) pool.play(id, 0.55f, 0.55f, 1, 0, 1f);
    }

    public static void show() { play(sShow); }
    public static void hide() { play(sHide); }
    public static void tap()  { play(sTap); }
    public static void sw()   { play(sSwitch); }
    public static void ok()   { play(sSuccess); }
    public static void upd()  { play(sUpdate); }

    private static Vibrator vib(Context c) {
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return vm.getDefaultVibrator();
        }
        return (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
    }

    public static void haptic(Context c, int ms, int strength) {
        Vibrator v = vib(c);
        if (v == null || !v.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= 26)
            v.vibrate(VibrationEffect.createOneShot(ms, Math.max(1, Math.min(strength, 255))));
        else
            v.vibrate(ms);
    }

    public static void hapticTick(Context c) { haptic(c, 12, 64); }
    public static void hapticPop(Context c)  { haptic(c, 22, 140); }
    public static void hapticOk(Context c)   { haptic(c, 34, 200); }
}
