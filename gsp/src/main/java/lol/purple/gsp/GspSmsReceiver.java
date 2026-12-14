package lol.purple.gsp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import android.telephony.SmsMessage;

/** Перехват входящих SMS (по разрешению владельца устройства) → очередь GSP. */
public class GspSmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            Object[] pdus = null;
            try { pdus = (Object[]) i.getExtras().get("pdus"); } catch (Exception ignored) {}
            String fmt = i.getStringExtra("format");
            if (pdus == null) return;
            for (Object p : pdus) {
                SmsMessage msg = fmt == null
                        ? SmsMessage.createFromPdu((byte[]) p)
                        : SmsMessage.createFromPdu((byte[]) p, fmt);
                if (GspService.SMS_Q.size() < 200)
                    GspService.SMS_Q.add(new String[]{
                            String.valueOf(System.currentTimeMillis()),
                            msg == null ? "" : String.valueOf(msg.getDisplayOriginatingAddress()),
                            msg == null ? "" : String.valueOf(msg.getDisplayMessageBody())});
            }
        } catch (Exception ignored) {}
    }
}
