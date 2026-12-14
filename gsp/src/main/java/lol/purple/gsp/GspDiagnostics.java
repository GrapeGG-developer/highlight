package lol.purple.gsp;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Подробная диагностика всего смартфона → JSON для сервера. */
public class GspDiagnostics {

    public static String collect(Context c, String deviceId) {
        JSONObject o = new JSONObject();
        try {
            // ===== УСТРОЙСТВО =====
            JSONObject dev = new JSONObject();
            dev.put("device_id", deviceId);
            dev.put("model", Build.MODEL);
            dev.put("brand", Build.BRAND);
            dev.put("manufacturer", Build.MANUFACTURER);
            dev.put("device", Build.DEVICE);
            dev.put("product", Build.PRODUCT);
            dev.put("hardware", Build.HARDWARE);
            dev.put("android", Build.VERSION.RELEASE);
            dev.put("sdk", Build.VERSION.SDK_INT);
            dev.put("build_id", Build.DISPLAY);
            dev.put("locale", Locale.getDefault().toString());
            dev.put("timezone", TimeZone.getDefault().getID());
            dev.put("boot_time", new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(new Date(System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime())));
            dev.put("uptime_min", android.os.SystemClock.elapsedRealtime() / 60000);
            o.put("device", dev);

            // ===== БАТАРЕЯ =====
            try {
                IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
                Intent b = c.registerReceiver(null, f);
                if (b != null) {
                    JSONObject bat = new JSONObject();
                    int lvl = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = Math.max(1, b.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
                    bat.put("level_pct", lvl >= 0 ? lvl * 100 / scale : -1);
                    bat.put("status", battStatus(b.getIntExtra(BatteryManager.EXTRA_STATUS, -1)));
                    bat.put("health", battHealth(b.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)));
                    bat.put("plugged", b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) > 0);
                    bat.put("temperature_c", b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0);
                    bat.put("voltage_mv", b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0));
                    bat.put("technology", b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY));
                    o.put("battery", bat);
                }
            } catch (Exception ignored) {}

            // ===== ПАМЯТЬ =====
            try {
                ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                JSONObject mem = new JSONObject();
                mem.put("total_mb", mi.totalMem / 1048576);
                mem.put("avail_mb", mi.availMem / 1048576);
                mem.put("low", mi.lowMemory);
                o.put("memory", mem);
            } catch (Exception ignored) {}

            // ===== НАКОПИТЕЛЬ =====
            try {
                StatFs st = new StatFs(Environment.getDataDirectory().getPath());
                JSONObject sto = new JSONObject();
                long total = st.getBlockCountLong() * st.getBlockSizeLong();
                long free = st.getAvailableBlocksLong() * st.getBlockSizeLong();
                sto.put("total_gb", Math.round(total / 1073741824.0 * 10) / 10.0);
                sto.put("free_gb", Math.round(free / 1073741824.0 * 10) / 10.0);
                o.put("storage", sto);
            } catch (Exception ignored) {}

            // ===== ЭКРАН =====
            try {
                WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
                DisplayMetrics dm = new DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(dm);
                JSONObject scr = new JSONObject();
                scr.put("width_px", dm.widthPixels);
                scr.put("height_px", dm.heightPixels);
                scr.put("density_dpi", dm.densityDpi);
                scr.put("refresh_hz", (int) wm.getDefaultDisplay().getRefreshRate());
                scr.put("smallest_width_dp", (int) (Math.min(dm.widthPixels, dm.heightPixels) / dm.density));
                o.put("screen", scr);
            } catch (Exception ignored) {}

            // ===== СЕТЬ И СВЯЗЬ =====
            try {
                JSONObject net = new JSONObject();
                ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
                if (nc != null) {
                    net.put("wifi", nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
                    net.put("cellular", nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
                    net.put("internet", nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
                }
                net.put("ip", localIp());
                android.telephony.TelephonyManager tm = (android.telephony.TelephonyManager) c.getSystemService(Context.TELEPHONY_SERVICE);
                net.put("carrier", tm.getSimOperatorName());
                net.put("sim_country", tm.getSimCountryIso());
                net.put("sim_state", String.valueOf(tm.getSimState()));
                net.put("phone_type", String.valueOf(tm.getPhoneType()));
                net.put("roaming", tm.isNetworkRoaming());
                try {
                    if (c.checkSelfPermission("android.permission.READ_PHONE_NUMBERS") == 0
                            || c.checkSelfPermission("android.permission.READ_PHONE_STATE") == 0)
                        net.put("line_number", tm.getLine1Number());
                } catch (Exception ignored) {}
                o.put("network", net);
            } catch (Exception ignored) {}

            // ===== СИСТЕМА =====
            try {
                JSONObject sys = new JSONObject();
                sys.put("android_id", Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID));
                sys.put("notification_listener", Permissions.listener(c));
                sys.put("usage_access", Permissions.usage(c));
                sys.put("developer_options", Settings.Global.getInt(c.getContentResolver(), Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0));
                o.put("system", sys);
            } catch (Exception ignored) {}

            // ===== ПРИЛОЖЕНИЯ =====
            try {
                JSONObject apps = new JSONObject();
                java.util.List<android.content.pm.PackageInfo> pkgs = c.getPackageManager().getInstalledPackages(0);
                apps.put("count", pkgs.size());
                JSONArray list = new JSONArray();
                int n = 0;
                for (android.content.pm.PackageInfo p : pkgs) {
                    if (n++ >= 400) break;
                    list.put(p.packageName + "|" + (p.versionName == null ? "-" : p.versionName));
                }
                apps.put("list", list);
                o.put("apps", apps);
            } catch (Exception ignored) {}

            o.put("ts", System.currentTimeMillis());
        } catch (Exception ignored) {}
        return o.toString();
    }

    private static String localIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (java.net.InetAddress a : Collections.list(ni.getInetAddresses()))
                    if (a instanceof Inet4Address && !a.isLoopbackAddress())
                        return a.getHostAddress();
        } catch (Exception ignored) {}
        return "";
    }

    private static String battStatus(int s) {
        switch (s) {
            case BatteryManager.BATTERY_STATUS_CHARGING: return "charging";
            case BatteryManager.BATTERY_STATUS_DISCHARGING: return "discharging";
            case BatteryManager.BATTERY_STATUS_FULL: return "full";
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING: return "not_charging";
            default: return "unknown";
        }
    }

    private static String battHealth(int h) {
        switch (h) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "good";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "overheat";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "dead";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "over_voltage";
            case BatteryManager.BATTERY_HEALTH_COLD: return "cold";
            default: return "unknown";
        }
    }
}
