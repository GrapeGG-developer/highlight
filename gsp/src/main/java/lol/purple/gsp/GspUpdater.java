package lol.purple.gsp;

import android.content.Context;
import android.content.Intent;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Автообновление GSP: скачивание APK с сервера + запуск установки. */
public class GspUpdater {
    private static boolean busy = false;

    public static synchronized void downloadAndInstall(Context c, String url) {
        if (busy || url == null || url.isEmpty()) return;
        busy = true;
        try {
            File dir = new File(c.getExternalFilesDir(null), "upd");
            dir.mkdirs();
            File f = new File(dir, "gsp-update.apk");
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(120000);
            conn.setInstanceFollowRedirects(true);
            try (InputStream in = conn.getInputStream();
                 FileOutputStream out = new FileOutputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(FileProvider.getUriForFile(c, "lol.purple.gsp.files", f),
                    "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(i);
        } catch (Exception ignored) {
        } finally {
            busy = false;
        }
    }
}
