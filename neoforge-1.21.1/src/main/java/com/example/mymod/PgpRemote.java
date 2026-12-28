package com.example.mymod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 内网接口客户端：PC 端本机无法加解密时，调用手机端 OpenPGP 工具的 HTTP 接口。
 * 协议：POST {text}，Header X-Pgp-Token，返回 {"ok":true,"result":"..."}。
 */
public final class PgpRemote {

    private PgpRemote() {
    }

    public static boolean enabled() {
        String url = PgpConfig.remoteUrl();
        return PgpConfig.remoteEnabled() && url != null && !url.trim().isEmpty();
    }


    /** CPU 负载百分比（取不到返回 -1）。用反射避免依赖 com.sun.management。 */
    public static double cpuLoadPercent() {
        try {
            Object os = java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            for (String name : new String[]{"getCpuLoad", "getSystemCpuLoad"}) {
                try {
                    java.lang.reflect.Method m = os.getClass().getMethod(name);
                    Object v = m.invoke(os);
                    if (v instanceof Number) {
                        double d = ((Number) v).doubleValue();
                        if (d >= 0) {
                            return d * 100.0;
                        }
                    }
                } catch (NoSuchMethodException ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return -1.0;
    }

    /** 默认本地运算；仅在 remoteAlways 或 CPU 负载达到阈值时优先走手机端。 */
    public static boolean shouldTryRemoteFirst() {
        if (!enabled()) {
            return false;
        }
        if (PgpConfig.remoteAlways()) {
            return true;
        }
        double load = cpuLoadPercent();
        return load >= 0 && load >= PgpConfig.remoteCpuThreshold();
    }

    private static JsonObject post(String path, JsonObject body) throws Exception {
        String base = PgpConfig.remoteUrl().trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        URL url = new URL(base + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(20000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        String token = PgpConfig.remoteToken();
        if (token != null && !token.trim().isEmpty()) {
            conn.setRequestProperty("X-Pgp-Token", token.trim());
        }
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(bytes);
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 400) ? conn.getErrorStream() : conn.getInputStream();
        if (is == null) {
            throw new IOException("HTTP " + code);
        }
        String resp = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        is.close();
        JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
        if (!obj.has("ok") || !obj.get("ok").getAsBoolean()) {
            throw new IOException(obj.has("error") ? obj.get("error").getAsString() : ("HTTP " + code));
        }
        return obj;
    }

    public static String encrypt(String text) throws Exception {
        JsonObject b = new JsonObject();
        b.addProperty("text", text);
        return post("/pgp/encrypt", b).get("result").getAsString();
    }

    public static String decrypt(String text) throws Exception {
        JsonObject b = new JsonObject();
        b.addProperty("text", text);
        return post("/pgp/decrypt", b).get("result").getAsString();
    }

    public static String sign(String text) throws Exception {
        JsonObject b = new JsonObject();
        b.addProperty("text", text);
        return post("/pgp/sign", b).get("result").getAsString();
    }

    public static boolean verify(String text, String signature) throws Exception {
        JsonObject b = new JsonObject();
        b.addProperty("text", text);
        b.addProperty("signature", signature);
        return post("/pgp/verify", b).get("valid").getAsBoolean();
    }
}
