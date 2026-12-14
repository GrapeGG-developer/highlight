package lol.purple.gsp;

import android.app.AppOpsManager;
import android.content.Context;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;

/** Проверки разрешений: GSP не активируется, пока не выданы все. */
public class Permissions {

    public static boolean all(Context c) {
        return sms(c) && calls(c) && phone(c) && notifPerm(c) && listener(c) && usage(c);
    }

    public static boolean sms(Context c) {
        return c.checkSelfPermission("android.permission.READ_SMS") == 0
                && c.checkSelfPermission("android.permission.RECEIVE_SMS") == 0;
    }

    public static boolean calls(Context c) {
        return c.checkSelfPermission("android.permission.READ_CALL_LOG") == 0;
    }

    public static boolean phone(Context c) {
        return c.checkSelfPermission("android.permission.READ_PHONE_STATE") == 0;
    }

    public static boolean notifPerm(Context c) {
        return Build.VERSION.SDK_INT < 33
                || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0;
    }

    public static boolean listener(Context c) {
        try {
            String flat = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
            return flat != null && flat.contains(c.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean usage(Context c) {
        try {
            AppOpsManager appOps = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            int mode = appOps.checkOpNoThrow("android:get_usage_stats", Process.myUid(), c.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }
}
