package com.example.mymod;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 模组配置（COMMON）。可在 config/mymod-common.toml 里改。
 */
public final class PgpConfig {

    private static final String DEFAULT_KEYSERVER = "https://keys.openpgp.org";
    private static final String DEFAULT_DATA_DIR = "mods/mymoddata";

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.ConfigValue<String> KEYSERVER;
    private static final ForgeConfigSpec.BooleanValue ALLOW_INSECURE_HTTP;
    private static final ForgeConfigSpec.ConfigValue<String> DATA_DIRECTORY;
    private static final ForgeConfigSpec.BooleanValue DELETE_SOURCE_AFTER_DECRYPT;
    private static final ForgeConfigSpec.BooleanValue REMEMBER_PASSPHRASE;
    private static final ForgeConfigSpec.BooleanValue REMOTE_ENABLED;
    private static final ForgeConfigSpec.ConfigValue<String> REMOTE_URL;
    private static final ForgeConfigSpec.ConfigValue<String> REMOTE_TOKEN;
    private static final ForgeConfigSpec.BooleanValue REMOTE_ALWAYS;
    private static final ForgeConfigSpec.IntValue REMOTE_CPU_THRESHOLD;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("OpenPGP 设置").push("pgp");

        KEYSERVER = builder
                .comment("默认 OpenPGP 公钥服务器（HKP over HTTPS）",
                        "可用 /pgp keyserver set <url> 在游戏内临时覆盖")
                .define("keyserver", DEFAULT_KEYSERVER);

        ALLOW_INSECURE_HTTP = builder
                .comment("允许使用明文 http:// 连接密钥服务器（不推荐）")
                .define("allowInsecureHttp", false);

        DATA_DIRECTORY = builder
                .comment("数据目录：存放 keys/、passwords.json、.secret")
                .define("dataDirectory", DEFAULT_DATA_DIR);

        DELETE_SOURCE_AFTER_DECRYPT = builder
                .comment("文件解密成功后删除 .gpg 源文件（原型要求的行为）")
                .define("deleteSourceAfterDecrypt", true);

        REMEMBER_PASSPHRASE = builder
                .comment("记住密钥口令（AES-256-GCM 加密后存入 passwords.json）")
                .define("rememberPassphrase", true);

        REMOTE_ENABLED = builder
                .comment("启用内网接口：本机无法加解密时调用手机端 OpenPGP 工具")
                .define("remoteEnabled", false);
        REMOTE_URL = builder
                .comment("手机端地址，例如 http://192.168.1.23:8765")
                .define("remoteUrl", "");
        REMOTE_TOKEN = builder
                .comment("手机端访问令牌（与 App 里设置的一致）")
                .define("remoteToken", "");
        REMOTE_ALWAYS = builder
                .comment("始终优先走手机端（默认 false：本地优先）")
                .define("remoteAlways", false);
        REMOTE_CPU_THRESHOLD = builder
                .comment("CPU 负载达到该百分比时优先改走手机端")
                .defineInRange("remoteCpuThreshold", 85, 1, 100);

        builder.pop();
        SPEC = builder.build();
    }

    private PgpConfig() {
    }

    public static String keyserver() {
        return read(KEYSERVER, DEFAULT_KEYSERVER);
    }

    public static boolean allowInsecureHttp() {
        try {
            return ALLOW_INSECURE_HTTP.get();
        } catch (Exception e) {
            return false;
        }
    }

    public static String dataDirectory() {
        return read(DATA_DIRECTORY, DEFAULT_DATA_DIR);
    }

    public static boolean deleteSourceAfterDecrypt() {
        try {
            return DELETE_SOURCE_AFTER_DECRYPT.get();
        } catch (Exception e) {
            return true;
        }
    }

    public static boolean rememberPassphrase() {
        try {
            return REMEMBER_PASSPHRASE.get();
        } catch (Exception e) {
            return true;
        }
    }

    public static boolean remoteEnabled() {
        try {
            return REMOTE_ENABLED.get();
        } catch (Exception e) {
            return false;
        }
    }

    public static String remoteUrl() {
        return read(REMOTE_URL, "");
    }

    public static String remoteToken() {
        return read(REMOTE_TOKEN, "");
    }

    public static boolean remoteAlways() {
        try {
            return REMOTE_ALWAYS.get();
        } catch (Exception e) {
            return false;
        }
    }

    public static int remoteCpuThreshold() {
        try {
            return REMOTE_CPU_THRESHOLD.get();
        } catch (Exception e) {
            return 85;
        }
    }

    private static String read(ForgeConfigSpec.ConfigValue<String> value, String fallback) {
        try {
            String v = value.get();
            return (v == null || v.isBlank()) ? fallback : v;
        } catch (Exception e) {
            return fallback;
        }
    }
}
