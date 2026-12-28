# OpenPGP Tool · Android

独立安卓版 OpenPGP 工具，与 PC 端 MyMod 的内网接口联动。

- 生成 RSA 2048 密钥对、导出公钥/私钥
- 文本加密 / 解密（自动识别 PGP 密文）/ 签名 / 验签
- 口令 AES-256-GCM 加密保存
- 内网 HTTP 接口（带 token），供 PC 端模组在本地无法加解密时调用

## 安装

`dist/OpenPGPTool-1.0.0-android-signed.apk` 直接安装（Android 8.0+，minSdk 26）。

## 与 MyMod 联动

1. 打开 App 的「启动内网接口」，记下地址（默认端口 8765）与 token
2. PC 端模组配置（`remoteEnabled/remoteUrl/remoteToken`）填上
3. 模组的加密/解密/签名/验签会优先走手机端，失败自动回退本地

端点（POST JSON，Header `X-Pgp-Token`）：`/ping` `/pgp/status` `/pgp/publicKey` `/pgp/encrypt` `/pgp/decrypt` `/pgp/sign` `/pgp/verify`

## 构建

见 `build.sh`（无 Gradle，aapt2 + javac + d8 + apksigner）。
