package com.example.mymod;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Fabric 版配置：读取 config/mymod.properties。
 * 与 Forge/NeoForge 版保持同样的访问方法，方便核心代码共用。
 */
public final class PgpConfig {

    private static final String DEFAULT_KEYSERVER = "https://keys.openpgp.org";
    private static final String DEFAULT_DATA_DIR = "mods/mymoddata";

    private static final Properties PROPS = new Properties();
    private static Path configFile;

    static {
        try {
            Path dir = Paths.get("config");
            Files.createDirectories(dir);
            configFile = dir.resolve("mymod.properties");
            if (Files.exists(configFile)) {
                try (InputStream in = Files.newInputStream(configFile)) {
                    PROPS.load(in);
                }
            }
        } catch (IOException e) {
            MyMod.LOGGER.warn("读取 mymod.properties 失败: {}", e.getMessage());
        }
    }

    private PgpConfig() {
    }

    private static String get(String key, String def) {
        String v = PROPS.getProperty(key);
        return (v == null || v.isBlank()) ? def : v;
    }

    private static boolean getBool(String key, boolean def) {
        String v = PROPS.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    public static String keyserver() {
        return get("keyserver", DEFAULT_KEYSERVER);
    }

    public static boolean allowInsecureHttp() {
        return getBool("allowInsecureHttp", false);
    }

    public static String dataDirectory() {
        return get("dataDirectory", DEFAULT_DATA_DIR);
    }

    public static boolean deleteSourceAfterDecrypt() {
        return getBool("deleteSourceAfterDecrypt", true);
    }

    public static boolean rememberPassphrase() {
        return getBool("rememberPassphrase", true);
    }

    public static boolean remoteEnabled() {
        return getBool("remoteEnabled", false);
    }

    public static String remoteUrl() {
        return get("remoteUrl", "");
    }

    public static String remoteToken() {
        return get("remoteToken", "");
    }

    public static boolean remoteAlways() {
        return getBool("remoteAlways", false);
    }

    public static int remoteCpuThreshold() {
        try {
            return Integer.parseInt(get("remoteCpuThreshold", "85").trim());
        } catch (Exception e) {
            return 85;
        }
    }
}
