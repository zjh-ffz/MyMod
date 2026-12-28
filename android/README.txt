OpenPGP 工具 Android 版 v1.0.0
================================

功能
  - 生成 RSA 2048 密钥对，导出公钥 / 私钥
  - 文本加密 / 解密（自动识别 PGP 密文）/ 签名 / 验签
  - 口令加密保存（AES-256-GCM）
  - 内网 HTTP 接口（给 PC 端 MyMod 联动用）

安装
  把 APK 传到手机后允许"未知来源应用"安装即可。
  签名与 MyMod 同一把 keystore（证书 SHA-256 92:B2:17:7D:...）。

内网接口（给 MyMod 调用）
  1. 打开 App 里的"启动内网接口"，记下显示的地址和 token
     （默认端口 8765，例：http://192.168.1.23:8765）
  2. 在 PC 端模组配置里设置：
       remoteEnabled = true
       remoteUrl     = "http://192.168.1.23:8765"
       remoteToken   = "App 里显示的 token"
     Forge/NeoForge: config/mymod-common.toml
     Fabric:         config/mymod.properties
  3. 之后模组的加密/解密/签名/验签会优先走手机端；连不上时自动回退本地。

  端点（POST JSON，Header: X-Pgp-Token）
    /ping        -> {"ok":true}
    /pgp/status  -> hasSecretKey, fingerprint
    /pgp/publicKey
    /pgp/encrypt {"text":"..."}             -> {"ok":true,"result":"..."}
    /pgp/decrypt {"text":"armored"}         -> {"ok":true,"result":"..."}
    /pgp/sign    {"text":"..."}             -> {"ok":true,"result":"..."}
    /pgp/verify  {"text":"...","signature":"..."} -> {"ok":true,"valid":true}

  注意：内网接口是明文 HTTP，只在局域网使用；离开局域网请关闭。

作者：zjhffzmc(AI) / zjhffz
