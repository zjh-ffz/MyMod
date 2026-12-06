# MyMod

English | [简体中文](README.md)

An OpenPGP mod for Minecraft: key generation, text/file encryption and decryption, signing and verification, an encrypted passphrase store, and public-key lookup from keyservers.
The same feature set ships for **1.20.1 and 1.21.1, across Forge, NeoForge and Fabric**.

## Download

Latest: **[v1.2.3](https://github.com/zjh-ffz/MyMod/releases/tag/v1.2.3)**. Pick the jar matching your game version and loader, then drop it into `mods/`.

| Game version | Forge | NeoForge | Fabric |
| --- | --- | --- | --- |
| **1.20.1** | [Download](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.20.1-forge-1.2.3.jar) | [Download](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.20.1-neoforge-1.2.3.jar) | [Download](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.20.1-fabric-1.2.3.jar) |
| **1.21.1** | [Download](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.21.1-forge-1.2.3.jar) | [Download](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.21.1-neoforge-1.2.3.jar) | [Download](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.21.1-fabric-1.2.3.jar) |

Want the canonical file names (`mcOPENPGP[<game version>-<loader>].[<version>].jar`)? Grab **[mcOPENPGP-1.2.3-all.zip](https://github.com/zjh-ffz/MyMod/releases/download/v1.2.3/mcOPENPGP-1.2.3-all.zip)** — after extracting, the names match the convention exactly. GitHub strips `[` and `]` from release asset names, so individual assets use `-` separators.

```
mcOPENPGP[1.20.1-forge].[1.2.3].jar
mcOPENPGP[1.20.1-neoforge].[1.2.3].jar
mcOPENPGP[1.20.1-fabric].[1.2.3].jar
mcOPENPGP[1.21.1-forge].[1.2.3].jar
mcOPENPGP[1.21.1-neoforge].[1.2.3].jar
mcOPENPGP[1.21.1-fabric].[1.2.3].jar
```

> Naming: `mcOPENPGP[<game version>-<loader>].[<version>].jar`
> Fabric builds also require [Fabric API](https://modrinth.com/mod/fabric-api).
> 1.20.1 runs on Java 17+; 1.21.1 requires Java 21+.

## Author

- **zjhffzmc(AI) / zjhffz**

## Features

- **Key management** — generates an RSA 2048 key pair; public and private keys are stored as ASCII Armor. The data directory is created on first launch.
- **Passphrase vault** — passphrases are encrypted with AES-256-GCM into `passwords.json`, keyed by a local `.secret` file. No plaintext on disk.
- **Automatic ciphertext detection** — any pasted text containing `-----BEGIN PGP MESSAGE-----` is cleaned up (escaped `\n` restored, stray prefix characters trimmed) and decrypted in one step.
- **Passphrase field hint** — the input shows "无密码请直接敲空格" (press space if there is no passphrase); a single space is treated as an empty passphrase for key generation and signing.
- **Text operations** — encrypt, decrypt, sign, verify.
- **File operations** — `/pgp encryptfile`, `/pgp decryptfile`; the `.gpg` source can be deleted automatically after a successful decrypt.
- **Progress feedback** — chat bar for commands, a status bar at the bottom of the GUI, e.g. `[██████░░░░░░░░░░░░░░] 30% encrypting`.
- **Keyserver lookup** — fetch public keys by email / Key ID / fingerprint over HKP. The server URL is configurable and can be overridden in-game for a session.

## Commands

| Command | Description |
| --- | --- |
| `/pgp gui` | Open the control panel (client) |
| `/pgp genkey <identity> <passphrase>` | Generate a key pair and store the passphrase encrypted |
| `/pgp keys` | List current public keys and fingerprints |
| `/pgp export public` / `private` | Export the public / private key |
| `/pgp encrypt <message>` | Encrypt text with the public key |
| `/pgp decrypt <ciphertext>` | Decrypt text with the private key (accepts a full PGP block) |
| `/pgp sign <message>` | Sign text |
| `/pgp verify <message>\|<signature>` | Verify a signature |
| `/pgp encryptfile <path>` | Encrypt a file to `<file>.gpg` |
| `/pgp decryptfile <path>` | Decrypt a file; deletes the `.gpg` source by default |
| `/pgp fetch <query>` | Download a public key from the keyserver (email / KeyID / fingerprint) |
| `/pgp keyserver` | Show the current keyserver |
| `/pgp keyserver set <url>` | Switch keyserver for this session |
| `/pgp keyserver reset` | Restore the configured keyserver |
| `/pgp forget <fingerprint>` | Remove a stored passphrase |

## GUI

Run `/pgp gui` to open a panel with:

- identity and passphrase fields plus key generation
- text encrypt / decrypt / sign / verify
- a **Decrypt text** button that detects PGP ciphertext automatically, no manual cleanup needed
- a passphrase field hinting "press space if there is no passphrase"
- a **Remember passphrase (encrypted)** checkbox

## Configuration

File: `config/mymod-common.toml`

```toml
[pgp]
    dataDirectory = "mods/mymoddata"     # holds keys/, passwords.json, .secret
    keyserver = "https://keys.openpgp.org"
    allowInsecureHttp = false            # allow http:// keyservers (not recommended)
    deleteSourceAfterDecrypt = true      # delete the .gpg source after decrypting
    rememberPassphrase = true            # remember passphrases (AES-GCM encrypted)
```

## Data directory

```
mods/mymoddata/
├── keys/
│   ├── public.asc
│   └── private.asc
├── passwords.json    # AES-256-GCM encrypted passphrase entries
└── .secret           # local random key (mode 600)
```

A legacy `pgp_keys/` directory is migrated automatically on first launch; the old plaintext `passphrase.txt` is removed after migration.

## Security notes

- `passwords.json` is encrypted with AES-256-GCM using a key from the local `.secret`. Moving to another machine or deleting `.secret` makes the vault unreadable — that is what keeps passphrases off disk in plaintext.
- This is **not** hardware-grade protection: anyone with full read/write access to the machine can still recover them.
- The keyserver integration only imports public keys; your private key is never uploaded.

## Building from source

Every "game version × loader" pair is an independent module with its own Gradle wrapper.

| Module | Game version | Loader | JDK |
| --- | --- | --- | --- |
| `.` (root) | 1.20.1 | Forge 47.4.1 | 17 |
| `neoforge/` | 1.20.1 | NeoForge 47.1.106 | 17 |
| `fabric/` | 1.20.1 | Fabric Loom 1.7.4 / Loader 0.15.11 | 17 |
| `forge-1.21.1/` | 1.21.1 | Forge 52.1.21 | 21 |
| `neoforge-1.21.1/` | 1.21.1 | NeoForge 21.1.209 | 21 |
| `fabric-1.21.1/` | 1.21.1 | Fabric Loom 1.8.12 / Loader 0.16.9 | 21 |

```bash
cd neoforge-1.21.1      # or any other module
./gradlew build
```

Output: `build/libs/mcOPENPGP[<mc>-<loader>].[<version>].jar`.

CI is path-filtered per module — six GitHub Actions workflows. Pushing a `v*` tag creates a Release and signs every jar with `jarsigner`.

## Layout

```
.
├── src/                 # Forge 1.20.1
├── neoforge/            # NeoForge 1.20.1
├── fabric/              # Fabric 1.20.1
├── forge-1.21.1/        # Forge 1.21.1
├── neoforge-1.21.1/     # NeoForge 1.21.1
├── fabric-1.21.1/       # Fabric 1.21.1
└── .github/workflows/   # six build workflows
```

## License

MIT
