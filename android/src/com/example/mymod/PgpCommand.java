package com.example.mymod;

/** 桌面版占位：命令行版的临时密钥服务器覆盖在 GUI 里用输入框代替。 */
public final class PgpCommand {

    private PgpCommand() {
    }

    public static String keyserverOverride() {
        return null;
    }
}
