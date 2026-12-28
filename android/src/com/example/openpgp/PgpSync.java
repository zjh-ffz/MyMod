package com.example.openpgp;

import com.example.mymod.PgpManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 公钥同步：从公网 URL 下载 .asc，或从内网清单选择性同步。 */
public final class PgpSync {

    public static final class KeyItem {
        public final String name;
        public final String fingerprint;
        public final String url;
        public final String armored;

        KeyItem(String name, String fingerprint, String url, String armored) {
            this.name = name;
            this.fingerprint = fingerprint;
            this.url = url;
            this.armored = armored;
        }

        @Override
        public String toString() {
            return fingerprint == null || fingerprint.isEmpty() ? name : (name + "  " + fingerprint);
        }
    }

    private PgpSync() {
    }

    public static String httpGet(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(15000);
        c.setRequestMethod("GET");
        c.setRequestProperty("User-Agent", "openpgp-android/1.0");
        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (is == null) throw new Exception("HTTP " + code);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close();
        if (code >= 400) throw new Exception("HTTP " + code + ": " + bos.toString("UTF-8"));
        return bos.toString("UTF-8");
    }

    /** 公网：直接下载一段 ASCII Armor 并导入。 */
    public static int downloadAndImport(String url) throws Exception {
        String text = httpGet(url.trim());
        if (!text.contains("BEGIN PGP PUBLIC KEY BLOCK")) {
            throw new Exception("返回内容不是 PGP 公钥");
        }
        return PgpManager.importPublicKeyArmored(text);
    }

    /** 内网：读取清单（[{"name","fingerprint","url"}] 或 {"keys":[...]}）；失败则当作单体 .asc 处理。 */
    public static List<KeyItem> fetchManifest(String baseUrl) throws Exception {
        String base = baseUrl.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        String body;
        try {
            body = httpGet(base + "/keys.json");
        } catch (Exception e) {
            body = httpGet(base);
        }
        List<KeyItem> items = new ArrayList<>();
        if (body.contains("BEGIN PGP PUBLIC KEY BLOCK")) {
            items.add(new KeyItem("公钥", "", base, body));
            return items;
        }
        JsonElement root = JsonParser.parseString(body);
        JsonArray arr = null;
        if (root.isJsonArray()) arr = root.getAsJsonArray();
        else if (root.isJsonObject() && root.getAsJsonObject().has("keys")) arr = root.getAsJsonObject().getAsJsonArray("keys");
        if (arr == null) throw new Exception("清单格式无效");
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            String name = o.has("name") ? o.get("name").getAsString() : "未命名";
            String fp = o.has("fingerprint") ? o.get("fingerprint").getAsString() : "";
            String url = o.has("url") ? o.get("url").getAsString() : "";
            String armored = o.has("armored") ? o.get("armored").getAsString() : "";
            if (url.startsWith("/")) {
                url = base + url;
            }
            items.add(new KeyItem(name, fp, url, armored));
        }
        return items;
    }

    public static int importItem(KeyItem item) throws Exception {
        String armored = item.armored;
        if (armored == null || armored.trim().isEmpty()) {
            armored = httpGet(item.url);
        }
        if (!armored.contains("BEGIN PGP PUBLIC KEY BLOCK")) {
            throw new Exception("不是 PGP 公钥: " + item.name);
        }
        return PgpManager.importPublicKeyArmored(armored);
    }
}
