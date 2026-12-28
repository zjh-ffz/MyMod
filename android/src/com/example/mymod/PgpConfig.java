package com.example.mymod;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** 桌面版配置：读写 ~/.openpgp-tool/config.properties。 */
public final class PgpConfig {

    private static Path HOME_DIR = Paths.get(System.getProperty("user.home", "/data/local/tmp"), ".openpgp-tool");
    private static Path CONFIG_FILE = HOME_DIR.resolve("config.properties");

    /** Android 版启动时调用，把数据目录指向应用私有目录。 */
    public static synchronized void initHome(Path dir) {
        HOME_DIR = dir;
        CONFIG_FILE = dir.resolve("config.properties");
        PROPS.clear();
        loaded = false;
    }

    private static final Properties PROPS = new Properties();
    private static boolean loaded = false;

    private PgpConfig() {
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                PROPS.load(in);
            } catch (IOException ignored) {
            }
        }
    }

    private static synchronized void save() {
        try {
            Files.createDirectories(HOME_DIR);
            try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
                PROPS.store(out, "OpenPGP Tool settings");
            }
        } catch (IOException ignored) {
        }
    }

    private static String get(String key, String fallback) {
        load();
        String v = PROPS.getProperty(key);
        return (v == null || v.trim().isEmpty()) ? fallback : v;
    }

    private static boolean getBool(String key, boolean fallback) {
        load();
        String v = PROPS.getProperty(key);
        return v == null ? fallback : Boolean.parseBoolean(v.trim());
    }

    private static void set(String key, String value) {
        load();
        if (value == null) {
            PROPS.remove(key);
        } else {
            PROPS.setProperty(key, value);
        }
        save();
    }

    public static String keyserver() {
        return get("keyserver", "https://keys.openpgp.org");
    }

    public static void keyserver(String v) {
        set("keyserver", v);
    }

    public static boolean allowInsecureHttp() {
        return getBool("allowInsecureHttp", false);
    }

    public static void allowInsecureHttp(boolean v) {
        set("allowInsecureHttp", Boolean.toString(v));
    }

    public static String dataDirectory() {
        return get("dataDirectory", HOME_DIR.resolve("data").toString());
    }

    public static void dataDirectory(String v) {
        set("dataDirectory", v);
    }

    public static boolean deleteSourceAfterDecrypt() {
        return getBool("deleteSourceAfterDecrypt", true);
    }

    public static void deleteSourceAfterDecrypt(boolean v) {
        set("deleteSourceAfterDecrypt", Boolean.toString(v));
    }

    public static boolean rememberPassphrase() {
        return getBool("rememberPassphrase", true);
    }

    public static void rememberPassphrase(boolean v) {
        set("rememberPassphrase", Boolean.toString(v));
    }

    public static Path homeDir() {
        return HOME_DIR;
    }
}
