package lol.purple.highlight;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Автообновление: проверка → карточка в островке → скачивание → АВТОЗАПУСК установки.
 * (Полная тихая установка без тапа требует system-прав — честное ограничение Android.)
 */
public class Updater {
    public static final int VERSION_CODE = BuildConfig.VERSION_CODE;
    public static final String VERSION_NAME = BuildConfig.VERSION_NAME;
    private static final String API = "https://api.github.com/repos/GrapeGG-developer/highlight/releases/latest";
    private static boolean receiverReady = false;

    /** Проверка обновлений. auto=true — тихо, просто карточка в островке. */
    public static void check(Context c, boolean auto) {
        ensureReceiver(c);
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(API).openConnection();
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                String body = sb.toString();
                String tag = extract(body, "tag_name");
                String apk = extract(body, "browser_download_url");
                if (tag == null || apk == null || !apk.endsWith(".apk")) return;
                String remote = tag.replace("v", "").trim();
                if (remote.compareTo(VERSION_NAME) > 0) {
                    SoundFx.upd();
                    IslandService.show(c, "Обновление v" + remote, "Тап — скачать и установить",
                            R.drawable.ic_update, "#33D6FF", 12000, "update:" + apk);
                } else if (!auto && c instanceof Activity) {
                    ((Activity) c).runOnUiThread(() -> Toast.makeText(c, "У вас последняя версия", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                if (!auto && c instanceof Activity) {
                    ((Activity) c).runOnUiThread(() -> Toast.makeText(c, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }
        }).start();
    }

    /** Скачать APK (вызывается по тапу на карточку обновления). */
    public static void download(Context c, String apkUrl) {
        DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
        req.setTitle("Обновление Highlight");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        req.setDestinationInExternalFilesDir(c, Environment.DIRECTORY_DOWNLOADS, "highlight-update.apk");
        dm.enqueue(req);
        IslandService.show(c, "Скачивается…", "Установка запустится автоматически",
                R.drawable.ic_update, "#33D6FF", 6000, null);
    }

    /** Автозапуск установки скачанного APK. */
    private static void ensureReceiver(Context c) {
        if (receiverReady) return;
        receiverReady = true;
        c.getApplicationContext().registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context ctx, Intent i) {
                if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(i.getAction())) return;
                try {
                    File f = new File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "highlight-update.apk");
                    if (!f.exists()) return;
                    Uri uri = FileProvider.getUriForFile(ctx, "lol.purple.highlight.fileprovider", f);
                    Intent install = new Intent(Intent.ACTION_VIEW);
                    install.setDataAndType(uri, "application/vnd.android.package-archive");
                    install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(install);
                    SoundFx.ok();
                } catch (Exception ignored) {}
            }
        }, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
    }

    /** Тап на карточку обновления. */
    public static void onTap(Context c, String tag) {
        if (tag != null && tag.startsWith("update:")) download(c, tag.substring(7));
    }

    /** Упрощённая проверка из MainActivity (с тостами). */
    public static void checkVisible(Activity a) {
        check(a, false);
    }

    private static String extract(String json, String key) {
        int i = json.indexOf("\"" + key + "\"");
        if (i < 0) return null;
        int c1 = json.indexOf('"', json.indexOf(':', i) + 1);
        int c2 = json.indexOf('"', c1 + 1);
        return (c1 < 0 || c2 < 0) ? null : json.substring(c1 + 1, c2);
    }
}
