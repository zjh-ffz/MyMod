# MyMod

[English](README.en.md) | 简体中文

Minecraft 的 OpenPGP 模组：密钥生成、文本/文件加解密、签名验签、加密口令库，以及从密钥服务器拉取公钥。
同一套功能覆盖 **1.20.1 与 1.21.1 两个版本 × Forge / NeoForge / Fabric 三个加载器**。

## 下载

最新版本：**[v1.2.3](https://github.com/zjh-ffz/MyMod/releases/tag/v1.2.3)**，按你的游戏版本和加载器取一个 jar，放进 `mods/`。

| 游戏版本 | Forge | NeoForge | Fabric |
| --- | --- | --- | --- |
| **1.20.1** | [下载](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.20.1-forge-1.2.3.jar) | [下载](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.20.1-neoforge-1.2.3.jar) | [下载](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.20.1-fabric-1.2.3.jar) |
| **1.21.1** | [下载](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.21.1-forge-1.2.3.jar) | [下载](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.21.1-neoforge-1.2.3.jar) | [下载](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.21.1-fabric-1.2.3.jar) |

想保留原始文件名（`mcOPENPGP[<游戏版本>-<加载器>].[<版本号>].jar`）就下 **[mcOPENPGP-1.2.3-all.zip](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.2.3-all.zip)**，解压后文件名与命名规则完全一致 —— GitHub Release 会把资产名里的 `[` `]` 过滤掉，所以单文件资产用的是 `-` 分隔。

```
mcOPENPGP[1.20.1-forge].[1.2.3].jar
mcOPENPGP[1.20.1-neoforge].[1.2.3].jar
mcOPENPGP[1.20.1-fabric].[1.2.3].jar
mcOPENPGP[1.21.1-forge].[1.2.3].jar
mcOPENPGP[1.21.1-neoforge].[1.2.3].jar
mcOPENPGP[1.21.1-fabric].[1.2.3].jar
```

> 命名规则：`mcOPENPGP[<游戏版本>-<加载器>].[<版本号>].jar`
> Fabric 版需要同时安装 [Fabric API](https://modrinth.com/mod/fabric-api)。
> 1.20.1 需要 Java 17+；1.21.1 需要 Java 21+。

## 作者

- **zjhffzmc(AI) / zjhffz**

## 功能

- **密钥管理**：生成 RSA 2048 密钥对，公钥/私钥以 ASCII Armor 保存；首次运行自动建立数据目录。
- **口令管理**：口令用 AES-256-GCM 加密后写入 `passwords.json`（密钥为本机 `.secret`），不落明文。
- **智能识别解密**：粘贴的内容只要含 `-----BEGIN PGP MESSAGE-----`，自动清洗（还原 `\n` 转义、裁掉前缀杂字符）并解密。
- **口令框提示**：输入框提示「无密码请直接敲空格」；单个空格等同于空口令，生成密钥与签名都不会把空格当密码。
- **文本操作**：加密、解密、签名、验签。
- **文件操作**：`/pgp encryptfile`、`/pgp decryptfile`；解密成功后可自动删除 `.gpg` 源文件。
- **进度反馈**：命令走聊天栏、GUI 走底部状态条，形如 `[██████░░░░░░░░░░░░░░] 30% 加密中`。
- **密钥服务器**：按邮箱 / Key ID / 指纹从 HKP 服务器下载公钥，地址可配置，也可在游戏内临时覆盖。

## 命令

| 命令 | 说明 |
| --- | --- |
| `/pgp gui` | 打开操作面板（客户端） |
| `/pgp genkey <identity> <passphrase>` | 生成密钥对并加密保存口令 |
| `/pgp keys` | 列出当前公钥及指纹 |
| `/pgp export public` / `private` | 导出公钥 / 私钥 |
| `/pgp encrypt <message>` | 用公钥加密文本 |
| `/pgp decrypt <ciphertext>` | 用私钥解密文本（支持整段 PGP 密文） |
| `/pgp sign <message>` | 对文本签名 |
| `/pgp verify <message>\|<signature>` | 验证签名 |
| `/pgp encryptfile <path>` | 加密文件，输出 `<文件>.gpg` |
| `/pgp decryptfile <path>` | 解密文件，默认删除 `.gpg` 源文件 |
| `/pgp fetch <query>` | 从密钥服务器下载公钥（邮箱 / KeyID / 指纹） |
| `/pgp keyserver` | 查看当前服务器 |
| `/pgp keyserver set <url>` | 本次会话临时切换服务器 |
| `/pgp keyserver reset` | 恢复配置文件里的服务器 |
| `/pgp forget <fingerprint>` | 删除记住的口令 |

## 图形界面

`/pgp gui` 打开面板，包含：

- 身份与口令输入、生成密钥
- 文本加密 / 解密 / 签名 / 验签
- 「解密文本」按钮：内容含 PGP 密文时自动识别，无需手动清洗
- 口令框提示「无密码请直接敲空格」
- 「记住口令（加密保存）」勾选

## 配置

配置文件：`config/mymod-common.toml`

```toml
[pgp]
    dataDirectory = "mods/mymoddata"     # keys/、passwords.json、.secret 所在目录
    keyserver = "https://keys.openpgp.org"
    allowInsecureHttp = false            # 允许 http:// 密钥服务器（不推荐）
    deleteSourceAfterDecrypt = true      # 解密成功后删除 .gpg 源文件
    rememberPassphrase = true            # 记住口令（AES-GCM 加密存储）
```

## 数据目录

```
mods/mymoddata/
├── keys/
│   ├── public.asc
│   └── private.asc
├── passwords.json    # AES-256-GCM 加密的口令条目
└── .secret           # 本机随机密钥（权限 600）
```

旧版的 `pgp_keys/` 会在首次启动时自动迁移；迁移完成后旧的明文 `passphrase.txt` 会被删除。

## 安全说明

- `passwords.json` 用 AES-256-GCM 加密，密钥来自本机 `.secret`：换机器或删除 `.secret` 后无法解出，避免口令明文落盘。
- 这**不等于**硬件级保护：能完整读写这台机器的人仍可解出。
- 密钥服务器只做公钥导入，不会上传私钥。

## 从源码构建

每个「版本 × 加载器」组合是独立模块，各有自己的 Gradle wrapper，互不影响。

| 模块目录 | 游戏版本 | 加载器 | JDK |
| --- | --- | --- | --- |
| `.`（根目录） | 1.20.1 | Forge 47.4.1 | 17 |
| `neoforge/` | 1.20.1 | NeoForge 47.1.106 | 17 |
| `fabric/` | 1.20.1 | Fabric Loom 1.7.4 / Loader 0.15.11 | 17 |
| `forge-1.21.1/` | 1.21.1 | Forge 52.1.21 | 21 |
| `neoforge-1.21.1/` | 1.21.1 | NeoForge 21.1.209 | 21 |
| `fabric-1.21.1/` | 1.21.1 | Fabric Loom 1.8.12 / Loader 0.16.9 | 21 |

```bash
cd neoforge-1.21.1      # 换成你要构建的模块
./gradlew build
```

产物：`build/libs/mcOPENPGP[<游戏版本>-<加载器>].[<版本号>].jar`。

CI 由 GitHub Actions 按模块路径触发，共 6 条工作流；打 `v*` 标签会自动创建 Release 并对 jar 做 `jarsigner` 签名。

## 目录结构

```
.
├── src/                 # Forge 1.20.1
├── neoforge/            # NeoForge 1.20.1
├── fabric/              # Fabric 1.20.1
├── forge-1.21.1/        # Forge 1.21.1
├── neoforge-1.21.1/     # NeoForge 1.21.1
├── fabric-1.21.1/       # Fabric 1.21.1
└── .github/workflows/   # 6 条构建工作流
```

## 许可

MIT
