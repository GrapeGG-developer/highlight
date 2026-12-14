package lol.purple.gsp;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/**
 * Лицензия экосистемы Grape. Любое приложение (Highlight, Самса, игры) проверяет:
 *   content://lol.purple.gsp.license/state → колонки: state, device_id
 *   state: "active" | "waiting_permissions" | "disabled" | "missing"
 */
public class LicenseProvider extends ContentProvider {

    @Override public boolean onCreate() { return true; }

    @Override
    public Cursor query(Uri uri, String[] p, String s, String[] a, String so) {
        MatrixCursor c = new MatrixCursor(new String[]{"state", "device_id"});
        String state = "missing";
        String deviceId = "";
        try {
            if (getContext() != null) {
                Prefs prefs = new Prefs(getContext());
                deviceId = prefs.deviceId();
                boolean perms = Permissions.all(getContext());
                boolean enabled = !"0".equals(prefs.serverEnabled());
                state = !perms ? "waiting_permissions" : (enabled ? "active" : "disabled");
            }
        } catch (Exception e) {
            state = "error";
        }
        c.addRow(new Object[]{state, deviceId});
        return c;
    }

    @Override public String getType(Uri uri) { return "vnd.android.cursor.item/license"; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
