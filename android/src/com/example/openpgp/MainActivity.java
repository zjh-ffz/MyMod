package com.example.openpgp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.mymod.PgpManager;
import com.example.mymod.PgpProgress;

import java.io.File;
import java.security.SecureRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** OpenPGP 工具 Android 版：本机加解密 + 内网 HTTP 接口供 PC 端模组调用。 */
public class MainActivity extends Activity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private EditText identity, passphrase, textIn, sigIn;
    private TextView statusView, outputView;
    private EditText portField, tokenField, pubUrlField, lanUrlField;
    private Button serverBtn;

    private static final String PREFS = "pgp_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PgpConfig_android_init();

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(12);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        // ---------- 状态 ----------
        statusView = new TextView(this);
        statusView.setTextSize(13);
        root.addView(statusView);

        // ---------- 密钥 ----------
        root.addView(sectionTitle("密钥"));
        identity = addInput(root, "身份（如 名字 <邮箱>）", false, "");
        passphrase = addInput(root, "口令（无密码请直接敲空格）", true, "");
        passphrase.setHint("无密码请直接敲空格");
        LinearLayout keyRow = row(root);
        keyRow.addView(button("生成密钥", v -> doGenerate()));
        keyRow.addView(button("导出公钥", v -> doWork("导出公钥", () -> PgpManager.exportPublicKey())));
        keyRow.addView(button("导出私钥", v -> doWork("导出私钥", () -> PgpManager.exportPrivateKey())));
        keyRow.addView(button("刷新状态", v -> refreshStatus()));

        // ---------- 文本 ----------
        root.addView(sectionTitle("文本加解密"));
        textIn = addInput(root, "输入（明文 / PGP 密文）", false, "");
        LinearLayout textRow = row(root);
        textRow.addView(button("加密", v -> doWork("加密", () -> PgpManager.encrypt(textIn.getText().toString(), PgpProgress.NOOP))));
        textRow.addView(button("解密", v -> doWork("解密", () -> {
            String t = textIn.getText().toString();
            if (!PgpManager.looksLikePgpMessage(t)) return "未检测到 PGP 密文";
            return PgpManager.decryptAuto(t, PgpProgress.NOOP);
        })));
        textRow.addView(button("签名", v -> doWork("签名", () -> PgpManager.sign(textIn.getText().toString(), PgpProgress.NOOP))));
        sigIn = addInput(root, "签名（验签时粘贴到这里）", false, "");
        LinearLayout verifyRow = row(root);
        verifyRow.addView(button("验签", v -> doWork("验签", () -> {
            boolean ok = PgpManager.verify(textIn.getText().toString(), sigIn.getText().toString(), PgpProgress.NOOP);
            return ok ? "签名有效" : "签名无效";
        })));

        outputView = new TextView(this);
        outputView.setTextSize(13);
        outputView.setTextIsSelectable(true);
        outputView.setPadding(0, dp(8), 0, dp(8));
        root.addView(outputView);
        LinearLayout outRow = row(root);
        outRow.addView(button("复制输出", v -> copy(outputView.getText().toString())));

        // ---------- 公钥同步 ----------
        root.addView(sectionTitle("公钥同步"));
        pubUrlField = addInput(root, "公网公钥地址（.asc / .pgp 直链）", false, "");
        LinearLayout pubRow = row(root);
        pubRow.addView(button("下载并导入", v -> {
            final String url = pubUrlField.getText().toString().trim();
            if (url.isEmpty()) { toast("请填写公钥地址"); return; }
            doWork("下载公钥", () -> {
                int n = PgpSync.downloadAndImport(url);
                return "导入完成，新增 " + n + " 个公钥";
            });
        }));
        lanUrlField = addInput(root, "内网同步地址（如 http://192.168.1.5:8765）", false, "");
        LinearLayout lanRow = row(root);
        lanRow.addView(button("获取列表（选择性同步）", v -> fetchLanList()));

        // ---------- 内网接口 ----------
        root.addView(sectionTitle("内网接口（给 MyMod 调用）"));
        portField = addInput(root, "端口", false, getSharedPreferences(PREFS, MODE_PRIVATE).getInt("port", 8765) + "");
        portField.setInputType(InputType.TYPE_CLASS_NUMBER);
        tokenField = addInput(root, "访问令牌 token", false, loadToken());
        LinearLayout tokenRow = row(root);
        tokenRow.addView(button("随机生成 token", v -> {
            tokenField.setText(randomToken());
            saveToken(tokenField.getText().toString());
        }));
        tokenRow.addView(button("保存设置", v -> saveToken(tokenField.getText().toString())));
        serverBtn = button("启动内网接口", v -> toggleServer());
        root.addView(serverBtn);

        setContentView(scroll);
        refreshStatus();
    }

    private void PgpConfig_android_init() {
        File dir = new File(getFilesDir(), "openpgp");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        com.example.mymod.PgpConfig.initHome(dir.toPath());
    }

    // ------------------------------------------------------------ helpers

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView sectionTitle(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(16);
        tv.setPadding(0, dp(14), 0, dp(4));
        return tv;
    }

    private EditText addInput(LinearLayout parent, String hint, boolean password, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        if (password) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }
        parent.addView(e);
        return e;
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(row);
        return row;
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        return b;
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("pgp", text));
        toast("已复制");
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void refreshStatus() {
        try {
            String fp = PgpManager.secretFingerprint();
            boolean has = PgpManager.hasSecretKey();
            statusView.setText("私钥: " + (has ? "已就绪" : "无") + (fp.isEmpty() ? "" : "\n指纹: " + fp));
        } catch (Exception e) {
            statusView.setText("状态读取失败: " + e.getMessage());
        }
    }

    private void doGenerate() {
        String id = identity.getText().toString().trim();
        if (id.isEmpty()) {
            toast("请填写身份");
            return;
        }
        String pass = passphrase.getText().toString().trim();
        executor.execute(() -> {
            try {
                PgpManager.generateKeyPair(id, pass, true, PgpProgress.NOOP);
                PgpManager.setSessionPassphrase(pass);
                ui.post(() -> {
                    outputView.setText("密钥已生成");
                    refreshStatus();
                });
            } catch (Exception e) {
                ui.post(() -> outputView.setText("生成失败: " + e.getMessage()));
            }
        });
    }

    interface Work {
        String run() throws Exception;
    }

    private void doWork(String label, Work w) {
        // 解密/签名前把口令框内容设为会话口令（空格 = 空口令）
        PgpManager.setSessionPassphrase(passphrase.getText().toString().trim());
        executor.execute(() -> {
            try {
                String res = w.run();
                ui.post(() -> {
                    outputView.setText(res);
                    toast(label + " 完成");
                });
            } catch (Exception e) {
                ui.post(() -> outputView.setText(label + " 失败: " + e.getMessage()));
            }
        });
    }

    private void fetchLanList() {
        final String base = lanUrlField.getText().toString().trim();
        if (base.isEmpty()) { toast("请填写内网同步地址"); return; }
        outputView.setText("正在获取内网密钥列表…");
        executor.execute(() -> {
            try {
                java.util.List<PgpSync.KeyItem> items = PgpSync.fetchManifest(base);
                if (items.isEmpty()) { ui.post(() -> outputView.setText("内网没有可用公钥")); return; }
                ui.post(() -> showSelectDialog(items));
            } catch (Exception e) {
                ui.post(() -> outputView.setText("获取列表失败: " + e.getMessage()));
            }
        });
    }

    private void showSelectDialog(java.util.List<PgpSync.KeyItem> items) {
        final boolean[] checked = new boolean[items.size()];
        String[] labels = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            labels[i] = items.get(i).toString();
            checked[i] = true;
        }
        new AlertDialog.Builder(this)
                .setTitle("选择要同步的公钥")
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("同步所选", (d, w) -> {
                    int picked = 0;
                    for (boolean b : checked) if (b) picked++;
                    if (picked == 0) { toast("未选择任何公钥"); return; }
                    executor.execute(() -> {
                        int ok = 0, added = 0;
                        StringBuilder err = new StringBuilder();
                        for (int i = 0; i < items.size(); i++) {
                            if (!checked[i]) continue;
                            try {
                                added += PgpSync.importItem(items.get(i));
                                ok++;
                            } catch (Exception e) {
                                err.append(items.get(i).name).append(": ").append(e.getMessage()).append("\n");
                            }
                        }
                        final int okF = ok, addedF = added;
                        final String errF = err.toString();
                        ui.post(() -> outputView.setText("同步完成: " + okF + " 个公钥，新增 " + addedF
                                + (errF.isEmpty() ? "" : "\n失败:\n" + errF)));
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // ------------------------------------------------------------ HTTP server

    private String randomToken() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private String loadToken() {
        String t = getSharedPreferences(PREFS, MODE_PRIVATE).getString("token", "");
        if (t == null || t.trim().isEmpty()) {
            t = randomToken();
            saveToken(t);
        }
        return t;
    }

    private void saveToken(String t) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("token", t).apply();
    }

    private void toggleServer() {
        boolean running = PgpServerService.server != null && PgpServerService.server.isRunning();
        Intent intent = new Intent(this, PgpServerService.class);
        if (running) {
            stopService(intent);
            serverBtn.setText("启动内网接口");
            outputView.setText("内网接口已停止");
            return;
        }
        int port0;
        try {
            port0 = Integer.parseInt(portField.getText().toString().trim());
        } catch (Exception e) {
            port0 = 8765;
        }
        final int port = port0;
        String token = tokenField.getText().toString().trim();
        saveToken(token);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("port", port).apply();
        intent.putExtra(PgpServerService.EXTRA_PORT, port);
        intent.putExtra(PgpServerService.EXTRA_TOKEN, token);
        startForegroundService(intent);
        serverBtn.setText("停止内网接口");
        ui.postDelayed(() -> outputView.setText(
                "内网地址: http://" + PgpHttpServer.localIpv4() + ":" + port + "\n"
                        + "token: " + token + "\n"
                        + "端点: /pgp/status /pgp/publicKey /pgp/encrypt /pgp/decrypt /pgp/sign /pgp/verify"), 800);
    }
}
