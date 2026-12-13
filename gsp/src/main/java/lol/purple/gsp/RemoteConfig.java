package lol.purple.gsp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Удалённая конфигурация GSP (Turso REST, общая БД с экосистемой Grape).
 * Таблицы: gsp_config(keyy, value) — enabled, heartbeat_sec, script_url;
 *          gsp_heartbeat(id, ts, device, version, state).
 */
public class RemoteConfig {
    private static final String DB_URL = "https://samsa-grapegg-developer.aws-eu-west-1.turso.io/v2/pipeline";
    // JWT берётся из конфигурации при сборке (BuildConfig) — НЕ зашивать в репозиторий!
    private static final String JWT = lol.purple.gsp.BuildConfig.DB_JWT;

    public boolean enabled = false;
    public long heartbeatSec = 300;

    public static RemoteConfig fetch() throws Exception {
        JSONArray rows = sql("SELECT keyy, value FROM gsp_config");
        RemoteConfig c = new RemoteConfig();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            String k = o.optString("keyy", "");
            String v = o.optString("value", "");
            if ("enabled".equals(k)) c.enabled = "1".equals(v);
            if ("heartbeat_sec".equals(k)) {
                try { c.heartbeatSec = Long.parseLong(v); } catch (Exception ignored) {}
            }
        }
        return c;
    }

    public static void heartbeat(String device) throws Exception {
        sql("INSERT INTO gsp_heartbeat (ts, device, version, state) VALUES ("
                + System.currentTimeMillis() + ", '" + device.replace("'", "") + "', '"
                + BuildConfig.VERSION_NAME + "', 'ok')");
    }

    private static JSONArray sql(String q) throws Exception {
        JSONObject stmt = new JSONObject().put("sql", q);
        JSONObject req = new JSONObject().put("type", "execute").put("stmt", stmt);
        JSONObject body = new JSONObject().put("requests", new org.json.JSONArray().put(req).put(new JSONObject().put("type", "close")));
        HttpURLConnection c = (HttpURLConnection) new URL(DB_URL).openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Authorization", "Bearer " + JWT);
        c.setRequestProperty("Content-Type", "application/json");
        c.setDoOutput(true);
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        JSONObject resp = new JSONObject(sb.toString());
        JSONArray results = resp.optJSONArray("results");
        if (results == null) return new JSONArray();
        JSONObject result = results.optJSONObject(0);
        if (result == null) return new JSONArray();
        JSONObject response = result.optJSONObject("response");
        if (response == null) return new JSONArray();
        JSONObject res = response.optJSONObject("result");
        return res == null ? new JSONArray() : res.optJSONArray("rows") == null ? new JSONArray() : res.optJSONArray("rows");
    }
}
