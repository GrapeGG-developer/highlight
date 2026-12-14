package lol.purple.highlight;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

/** Лицензия экосистемы: Highlight не работает без активного GSP. */
public class GspLicense {

    public static String state(Context c) {
        try {
            Cursor cur = c.getContentResolver().query(
                    Uri.parse("content://lol.purple.gsp.license/state"), null, null, null, null);
            if (cur != null) {
                try {
                    if (cur.moveToFirst()) return cur.getString(0);
                } finally {
                    cur.close();
                }
            }
        } catch (Exception ignored) {}
        return "missing";
    }

    public static boolean active(Context c) {
        return "active".equals(state(c));
    }
}
