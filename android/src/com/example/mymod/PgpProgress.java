package com.example.mymod;

/** 进度反馈：桌面版用 Swing 状态条显示。 */
public interface PgpProgress {

    void update(int percent, String stage);

    default void done(String message) {
    }

    PgpProgress NOOP = (percent, stage) -> {
    };

    static String bar(int percent) {
        int p = Math.max(0, Math.min(100, percent));
        int filled = Math.round(p * 20.0f / 100.0f);
        StringBuilder sb = new StringBuilder(20);
        for (int i = 0; i < 20; i++) {
            sb.append(i < filled ? '\u2588' : '\u2591');
        }
        return sb.toString();
    }
}
