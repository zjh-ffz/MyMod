package com.example.mymod;

/** 桌面版日志占位（替代模组主类），接口仿 SLF4J 的 {} 占位。 */
public final class MyMod {

    public static final SimpleLog LOGGER = new SimpleLog();

    private MyMod() {
    }

    public static final class SimpleLog {
        private static void out(String level, String format, Object... args) {
            if (format == null) {
                return;
            }
            String msg = format;
            if (args != null && args.length > 0) {
                StringBuilder sb = new StringBuilder();
                int arg = 0;
                int i = 0;
                while (i < msg.length()) {
                    if (i + 1 < msg.length() && msg.charAt(i) == '{' && msg.charAt(i + 1) == '}' && arg < args.length) {
                        sb.append(String.valueOf(args[arg++]));
                        i += 2;
                    } else {
                        sb.append(msg.charAt(i++));
                    }
                }
                msg = sb.toString();
            }
            System.err.println("[" + level + "] " + msg);
        }

        public void info(String format, Object... args) {
            out("INFO", format, args);
        }

        public void warn(String format, Object... args) {
            out("WARN", format, args);
        }

        public void error(String format, Object... args) {
            out("ERROR", format, args);
        }
    }
}
