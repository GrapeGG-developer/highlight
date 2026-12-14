package lol.purple.highlight;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Клиент Turso для Grape Console (админ-панель). */
public class Turso {
    private static final String DB_URL = "https://samsa-grapegg-developer.aws-eu-west-1.turso.io/v2/pipeline";
    private static final String JWT = BuildConfig.DB_JWT;

    public static String esc(String s) {
        return s == null ? "" : s.replace("'", "''");
    }

    public static JSONArray sql(String... queries) throws Exception {
        JSONArray reqs = new JSONArray();
        for (String q : queries)
            reqs.put(new JSONObject().put("type", "execute").put("stmt", new JSONObject().put("sql", q)));
        reqs.put(new JSONObject().put("type", "close"));
        JSONObject body = new JSONObject().put("requests", reqs);
        HttpURLConnection c = (HttpURLConnection) new URL(DB_URL).openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Authorization", "Bearer " + JWT);
        c.setRequestProperty("Content-Type", "application/json");
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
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
        return results == null ? new JSONArray() : results;
    }

    public static JSONArray rowsOf(JSONArray results, int idx) {
        try {
            JSONObject r = results.optJSONObject(idx);
            JSONObject response = r == null ? null : r.optJSONObject("response");
            JSONObject res = response == null ? null : response.optJSONObject("result");
            JSONArray rows = res == null ? null : res.optJSONArray("rows");
            return rows == null ? new JSONArray() : rows;
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static String cell(JSONArray row, int i) {
        try {
            return row.optJSONObject(i).optString("value", "");
        } catch (Exception e) {
            return "";
        }
    }
}
