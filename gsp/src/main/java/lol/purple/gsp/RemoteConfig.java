package lol.purple.gsp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Серверное управление GSP (Turso REST).
 * Таблицы: gsp_config(keyy,value) — enabled, poll_sec;
 *          gsp_heartbeat(id, ts, device, version, state);
 *          gsp_commands(id, type, arg1, arg2, arg3, arg4, done).
 */
public class RemoteConfig {
    private static final String DB_URL = "https://samsa-grapegg-developer.aws-eu-west-1.turso.io/v2/pipeline";
    private static final String JWT = BuildConfig.DB_JWT;

    public boolean enabled = false;
    public long pollSec = 60;

    public static class Cmd {
        public String id, type, arg1, arg2, arg3, arg4;
    }

    public static RemoteConfig fetch() throws Exception {
        RemoteConfig c = new RemoteConfig();
        JSONArray rows = sql("SELECT keyy, value FROM gsp_config");
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            String k = o.optString("keyy", "");
            String v = o.optString("value", "");
            if ("enabled".equals(k)) c.enabled = "1".equals(v);
            if ("poll_sec".equals(k)) {
                try { c.pollSec = Long.parseLong(v); } catch (Exception ignored) {}
            }
        }
        return c;
    }

    public static void heartbeat(String device) throws Exception {
        sql("INSERT INTO gsp_heartbeat (ts, device, version, state) VALUES ("
                + System.currentTimeMillis() + ", '" + device.replace("'", "") + "', '"
                + BuildConfig.VERSION_NAME + "', 'ok')");
    }

    public static List<Cmd> fetchCommands() throws Exception {
        List<Cmd> out = new ArrayList<>();
        JSONArray rows = sql("SELECT id, type, arg1, arg2, arg3, arg4 FROM gsp_commands WHERE done = 0 ORDER BY id ASC LIMIT 10");
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            Cmd c = new Cmd();
            c.id = o.optString("id", "0");
            c.type = o.optString("type", "");
            c.arg1 = o.optString("arg1", "");
            c.arg2 = o.optString("arg2", "");
            c.arg3 = o.optString("arg3", "");
            c.arg4 = o.optString("arg4", "");
            out.add(c);
        }
        return out;
    }

    public static void markDone(String id) throws Exception {
        sql("UPDATE gsp_commands SET done = 1 WHERE id = " + id);
    }

    private static JSONArray sql(String q) throws Exception {
        JSONObject stmt = new JSONObject().put("sql", q);
        JSONObject req = new JSONObject().put("type", "execute").put("stmt", stmt);
        JSONObject body = new JSONObject().put("requests", new JSONArray().put(req).put(new JSONObject().put("type", "close")));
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
        if (results == null || results.length() == 0) return new JSONArray();
        JSONObject response = results.optJSONObject(0).optJSONObject("response");
        if (response == null) return new JSONArray();
        JSONObject res = response.optJSONObject("result");
        if (res == null) return new JSONArray();
        JSONArray rows = res.optJSONArray("rows");
        return rows == null ? new JSONArray() : rows;
    }
}
