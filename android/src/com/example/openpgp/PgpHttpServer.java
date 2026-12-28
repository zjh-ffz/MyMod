package com.example.openpgp;

import com.example.mymod.PgpManager;
import com.example.mymod.PgpProgress;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 内网 HTTP 接口：给 PC 端 MyMod 调用（无 TLS，仅限局域网，带 token）。 */
public final class PgpHttpServer {

    public interface Listener {
        void onLog(String line);
    }

    private final int port;
    private final String token;
    private final Listener listener;
    private final Gson gson = new Gson();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private volatile ServerSocket serverSocket;
    private volatile boolean running;

    public PgpHttpServer(int port, String token, Listener listener) {
        this.port = port;
        this.token = token == null ? "" : token;
        this.listener = listener;
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    public static String localIpv4() {
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }

    public void start() throws Exception {
        if (running) return;
        serverSocket = new ServerSocket(port);
        running = true;
        Thread t = new Thread(this::acceptLoop, "pgp-http-accept");
        t.setDaemon(true);
        t.start();
        log("HTTP 服务已启动: " + localIpv4() + ":" + port);
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) {
        }
        serverSocket = null;
        pool.shutdownNow();
        log("HTTP 服务已停止");
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket s = serverSocket.accept();
                s.setSoTimeout(15000);
                pool.submit(() -> handle(s));
            } catch (Exception e) {
                if (running) log("accept 失败: " + e.getMessage());
            }
        }
    }

    private void handle(Socket s) {
        try (Socket sock = s) {
            BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8));
            String requestLine = in.readLine();
            if (requestLine == null) return;
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) return;
            String method = parts[0];
            String rawPath = parts[1];
            String path = rawPath;
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);

            Map<String, String> headers = new HashMap<>();
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                int c = line.indexOf(':');
                if (c > 0) headers.put(line.substring(0, c).trim().toLowerCase(), line.substring(c + 1).trim());
            }
            int len = 0;
            if (headers.containsKey("content-length")) {
                try { len = Integer.parseInt(headers.get("content-length")); } catch (Exception ignored) {}
            }
            char[] body = new char[Math.max(0, len)];
            int read = 0;
            while (read < len) {
                int r = in.read(body, read, len - read);
                if (r < 0) break;
                read += r;
            }
            String bodyStr = new String(body, 0, read);

            String tok = headers.get("x-pgp-token");
            int qi = rawPath.indexOf('?');
            if (tok == null && qi >= 0) {
                String qs = rawPath.substring(qi + 1);
                for (String kv : qs.split("&")) {
                    if (kv.startsWith("token=")) tok = kv.substring(6);
                }
            }
            if (!token.isEmpty() && (tok == null || !token.equals(tok))) {
                respond(sock, 401, error("token 无效"));
                return;
            }

            JsonObject req = new JsonObject();
            if (!bodyStr.trim().isEmpty()) {
                try {
                    req = JsonParser.parseString(bodyStr).getAsJsonObject();
                } catch (Exception e) {
                    respond(sock, 400, error("请求体不是合法 JSON"));
                    return;
                }
            }

            if ("/pgp/publicKey.asc".equals(path)) {
                String asc = PgpManager.exportPublicKey();
                respondText(sock, 200, "application/pgp-keys", asc);
                return;
            }

            JsonObject resp;
            try {
                resp = route(method, path, req);
            } catch (Throwable t) {
                resp = error(String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage()));
            }
            respond(sock, resp.has("ok") && resp.get("ok").getAsBoolean() ? 200 : 400, resp);
        } catch (Exception e) {
            log("连接处理失败: " + e.getMessage());
        }
    }

    private JsonObject route(String method, String path, JsonObject req) throws Exception {
        JsonObject out = new JsonObject();
        switch (path) {
            case "/ping": {
                out.addProperty("ok", true);
                out.addProperty("app", "openpgp-android");
                out.addProperty("version", "1.0.0");
                return out;
            }
            case "/pgp/status": {
                out.addProperty("ok", true);
                out.addProperty("hasSecretKey", PgpManager.hasSecretKey());
                out.addProperty("fingerprint", PgpManager.secretFingerprint());
                return out;
            }
            case "/keys.json": {
                JsonObject one = new JsonObject();
                one.addProperty("name", "本机公钥");
                one.addProperty("fingerprint", PgpManager.secretFingerprint());
                one.addProperty("url", "/pgp/publicKey.asc");
                JsonObject arr = new JsonObject();
                com.google.gson.JsonArray a = new com.google.gson.JsonArray();
                a.add(one);
                arr.addProperty("ok", true);
                arr.add("keys", a);
                return arr;
            }
            case "/pgp/publicKey": {
                out.addProperty("ok", true);
                out.addProperty("result", PgpManager.exportPublicKey());
                return out;
            }
            case "/pgp/encrypt": {
                out.addProperty("ok", true);
                out.addProperty("result", PgpManager.encrypt(req.get("text").getAsString(), PgpProgress.NOOP));
                return out;
            }
            case "/pgp/decrypt": {
                String text = req.get("text").getAsString();
                if (!PgpManager.looksLikePgpMessage(text)) {
                    out.addProperty("ok", false);
                    out.addProperty("error", "未检测到 PGP 密文");
                    return out;
                }
                out.addProperty("ok", true);
                out.addProperty("result", PgpManager.decryptAuto(text, PgpProgress.NOOP));
                return out;
            }
            case "/pgp/sign": {
                out.addProperty("ok", true);
                out.addProperty("result", PgpManager.sign(req.get("text").getAsString(), PgpProgress.NOOP));
                return out;
            }
            case "/pgp/verify": {
                boolean valid = PgpManager.verify(req.get("text").getAsString(),
                        req.get("signature").getAsString(), PgpProgress.NOOP);
                out.addProperty("ok", true);
                out.addProperty("valid", valid);
                return out;
            }
            default: {
                out.addProperty("ok", false);
                out.addProperty("error", "未知路径: " + path);
                return out;
            }
        }
    }

    private void respondText(Socket sock, int code, String contentType, String text) {
        try {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            String head = "HTTP/1.1 " + code + " OK\r\n"
                    + "Content-Type: " + contentType + "; charset=utf-8\r\n"
                    + "Content-Length: " + bytes.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            OutputStream out = sock.getOutputStream();
            out.write(head.getBytes(StandardCharsets.US_ASCII));
            out.write(bytes);
            out.flush();
        } catch (Exception ignored) {
        }
    }

    private JsonObject error(String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", false);
        o.addProperty("error", msg);
        return o;
    }

    private void respond(Socket sock, int code, JsonObject body) {
        try {
            byte[] bytes = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
            String head = "HTTP/1.1 " + code + (code == 200 ? " OK" : " ERROR") + "\r\n"
                    + "Content-Type: application/json; charset=utf-8\r\n"
                    + "Content-Length: " + bytes.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            OutputStream out = sock.getOutputStream();
            out.write(head.getBytes(StandardCharsets.US_ASCII));
            out.write(bytes);
            out.flush();
        } catch (Exception ignored) {
        }
    }

    private void log(String s) {
        if (listener != null) listener.onLog(s);
    }
}
