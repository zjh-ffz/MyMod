package com.example.openpgp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/** 前台服务：保持内网 HTTP 接口在后台运行。 */
public class PgpServerService extends Service {

    public static final String EXTRA_PORT = "port";
    public static final String EXTRA_TOKEN = "token";
    private static final String CHANNEL_ID = "pgp_server";

    public static volatile PgpHttpServer server;
    public static volatile String lastLog = "";

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "OpenPGP 内网接口",
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int port = intent != null ? intent.getIntExtra(EXTRA_PORT, 8765) : 8765;
        String token = intent != null ? intent.getStringExtra(EXTRA_TOKEN) : "";
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setContentTitle("OpenPGP 内网接口运行中")
                .setContentText("端口 " + port)
                .setSmallIcon(android.R.drawable.stat_sys_upload);
        startForeground(1001, b.build());

        if (server == null || !server.isRunning() || server.getPort() != port) {
            if (server != null) server.stop();
            final PgpHttpServer s = new PgpHttpServer(port, token, line -> lastLog = line);
            server = s;
            new Thread(() -> {
                try {
                    s.start();
                    lastLog = "HTTP 服务已启动: " + PgpHttpServer.localIpv4() + ":" + port;
                } catch (Exception e) {
                    lastLog = "启动失败: " + e.getMessage();
                }
            }, "pgp-http-start").start();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (server != null) {
            server.stop();
            server = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
