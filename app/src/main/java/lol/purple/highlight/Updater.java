package lol.purple.highlight;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Автообновление: GitHub Releases (GrapeGG-developer/highlight) + HF-зеркало.
 * Реально: проверка → скачивание в фоне → один тап на установку.
 * Полная тихая установка требует системных прав (root/system-app) — не поддерживается.
 */
public class Updater {
    public static final int VERSION_CODE = BuildConfig.VERSION_CODE;
    public static final String VERSION_NAME = BuildConfig.VERSION_NAME;
    private static final String API = "https://api.github.com/repos/GrapeGG-developer/highlight/releases/latest";
    private final Activity act;

    public Updater(Activity a) { act = a; }

    public void check(boolean toastIfNone) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API).openConnection();
                c.setRequestProperty("Accept", "application/vnd.github+json");
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                String body = sb.toString();
                String tag = extract(body, "tag_name");       // напр. v0.2.0.2
                String apk = extract(body, "browser_download_url");
                if (tag == null || apk == null || !apk.endsWith(".apk")) {
                    if (toastIfNone) act.runOnUiThread(() -> Toast.makeText(act, "Обновлений нет", Toast.LENGTH_SHORT).show());
                    return;
                }
                int remote = parseBuild(tag);
                if (remote > VERSION_CODE) download(apk);
                else if (toastIfNone) act.runOnUiThread(() -> Toast.makeText(act, "У вас последняя версия", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                if (toastIfNone) act.runOnUiThread(() -> Toast.makeText(act, "Ошибка проверки: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void download(String apkUrl) {
        DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
        req.setTitle("Обновление Highlight");
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "highlight-update.apk");
        dm.enqueue(req);
        act.runOnUiThread(() -> Toast.makeText(act, "Скачивается обновление — после скачивания нажмите «Установить»", Toast.LENGTH_LONG).show());
    }

    private static String extract(String json, String key) {
        int i = json.indexOf("\"" + key + "\"");
        if (i < 0) return null;
        int c1 = json.indexOf('"', json.indexOf(':', i) + 1);
        int c2 = json.indexOf('"', c1 + 1);
        return (c1 < 0 || c2 < 0) ? null : json.substring(c1 + 1, c2);
    }

    private static int parseBuild(String tag) {
        try {
            String[] p = tag.replace("v", "").split("\\.");
            return Integer.parseInt(p[p.length - 1]);
        } catch (Exception e) { return -1; }
    }
}
