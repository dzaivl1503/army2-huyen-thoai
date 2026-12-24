# Army Multi-Layer Client/Server Security Architecture & Contract

## 1. Map of Security & Protection Layers

| Layer | Implementation (Client & Server) | Role |
|---|---|---|
| String Obfuscation | `ArmyObfuscator` + `tools/ArmyStringObfGen.java` + `ArmySecurityConfig` | Hides WS path `/g`, proxy/debugger property names, hook framework names, probe allowlist using distinct per-group `(seed, step, XOR/SUB, reversed)` keys. |
| Constant & Flow Obfuscation | `ArmyCryptoMath.deriveKeyTable16` + `ArmySecretVault` state machine | Derives 16-int key table from archive header `(magic, version, count, bodyChecksum)`; opaque predicate state machine in secret assembly. |
| Encrypted Resource Archive (`r.dat`) | `ArmyArchiveLoader` + `tools/ArmyArchivePacker.java` | Packs client resources into `r.dat` with position-XOR 20B header, FNV-1a 32-bit body checksum, LCG-encrypted sorted index, FNV-1a 64-bit binary search, lazy per-resource LCG decryption & bounded RAM cache. |
| Split Secret | `ArmySecretVault` (Client) + `ArmySecurityService` (Server) | Fresh Army-only 32-byte secret split across 4 shards in non-obvious order (`M2, M0, M3, M1`), each XORed with a different arithmetic progression; assembled transiently and zero-wiped in `finally`. Server supports `ARMY_SECURITY_SECRET_HEX` env override. |
| Transport | `MessageHandler`, `GameHelper38/15/46`, `ArmyWebSocketTransport` | Explicit config (`TRANSPORT_TCP` or `TRANSPORT_WEBSOCKET`). WebSocket performs `GET /g` HTTP 101 upgrade + random 4-byte RFC 6455 client→server mask per frame, handles 126/127 lengths, fragmentation, PING→PONG, CLOSE. |
| Handshake (`CMD -40`) & Chained Key | `GameHelper38/15` + `SessionHandler` + `ArmySecurityService` | Un-XORed `CMD -40` (`<channel>|<modVersion>`), 6s timeout watchdog; server returns XOR-chained session key + 32-hex single-use nonce (30s TTL, IP+session bound) + archive `chunkOffset/chunkLength` + allowlisted `classProbePath`. |
| Session Packet XOR | `MessageHandler` / `ArmyFrameCodec` / `MessageDecoder` / `MessageEncoder` | Independent send (`curW`) and receive (`curR`) rolling XOR counters over `[cmd][length][payload]`, reset to `0` on every connect/reconnect with stale send queue purged. Extended `CMD -128` supported for compact uint16 framing when `len > 65535`. |
| Login Dual SHA-256 & Integrity Probe | `ArmyLoginBuilder` + `AuthMessageHandler` + `ArmySecurityService` | Queues `CMD -1 [2]` after handshake, then `CMD 1` with original Army2 fields + `0x4153` security block (full + short 64-char uppercase SHA-256 signatures verified constant-time, archive chunk hash, allowlisted class/resource probe hash). |
| Device ID & Anti-Tamper | `ArmyDeviceAndTamper` | Stable `PC:<24hex>` / `MB:<24hex>` (OS/dir + RMS install seed); bitmask reporting bit 1 (debugger/agent), bit 2 (proxy), bit 4 (hook framework), bit 8 (integrity fail). |

---

## 2. Encrypted Archive Format (`r.dat`)

Big-endian layout:
- **Header (20 bytes, XORed byte-by-byte with `hdrKey(i) = ((0xA5 ^ (i * 0x29)) + (i * i * 7)) & 0xFF`):**
  - `[0..3]` `magic` (`int32 = 0x41524D59` `"ARMY"`)
  - `[4..7]` `archiveVersion` (`int32 = 1`)
  - `[8..11]` `resourceCount` (`int32`, `0..4096`)
  - `[12..15]` `indexLength` (`int32 = 4 + resourceCount * 20`)
  - `[16..19]` `bodyChecksum` (`int32`, FNV-1a 32-bit of bytes `[20 .. EOF)`)
- **Encrypted Index (`indexLength` bytes at offset 20):**
  - Decrypted with Army LCG XOR (`A=1664525, C=1013904223, B=47`) using `indexSeed = avalanche32(magic ^ (archiveVersion * 0x9E3779B9) ^ (resourceCount * 0x85EBCA6B) ^ indexLength)`.
  - Plaintext: `[seedMaterial: int32]` followed by `resourceCount` entries sorted ascending by signed `long pathHash`:
    - `[pathHash: int64]` (FNV-1a 64-bit of normalized lowercase `/...` UTF-8 path)
    - `[offset: int32]` (relative to `20 + indexLength`)
    - `[length: int32]`
    - `[entrySeed: int32]`
- **Encrypted Resource Blobs (starting at `20 + indexLength`):**
  - Each resource decrypted on demand with Army LCG XOR using `entrySeedFinal = avalanche32((int)(pathHash ^ (pathHash >>> 32)) ^ entrySeed ^ (archiveVersion * 0x27D4EB2D) ^ seedMaterial)`.

---

## 3. Server Protocol Contract (Old → New)

| Stage | Old Army2 | New Army Security v2 |
|---|---|---|
| Handshake Request (plain) | `CMD -27`, len `0` | `CMD -40`, `UTF("<channel>|<modVersion>")` |
| Handshake Response (plain) | `CMD -27`, `[keyLen:1][chainedKey:keyLen]` | `CMD -40`, `[keyLen:1][chainedKey:keyLen][nonce:UTF][chunkOffset:4][chunkLength:4][classProbePath:UTF]` |
| Protocol Ack (XOR) | None | `CMD -1`, `[2:1]` |
| Login Request (XOR) | `CMD 1`: `UTF user, UTF pass, UTF ver` | `CMD 1`: `UTF user, UTF pass, UTF ver`, then `short 0x4153`, `UTF platform`, `byte clientPro`, `byte provider`, `UTF agent`, `byte reserved`, `short screenWidth`, `byte deviceFlag`, `byte transportMode`, `UTF modVersion`, `UTF fullSig(64)`, `UTF shortSig(64)`, `UTF deviceId`, `int antiTamperMask`, `UTF classProbeHash` |
| Post-Login Gameplay | All existing opcodes unchanged | 100% unchanged |

### Signature Formulas (UTF-8, `|` delimiter, 64-char uppercase SHA-256 hex)
- `secretHash = SHA256(secretBytes)`
- `nonceHash = SHA256(utf8(nonce))`
- `userHash = SHA256(utf8(username.trim().toLowerCase()))`
- `auxHash = SHA256(utf8(classProbeHash + "|" + deviceId + "|" + antiTamperMask))`
- **Short Signature:** `SHA256(secretBytes || utf8("|S|" + secretHash + "|" + nonceHash + "|" + userHash + "|" + modVersion))`
- **Full Signature:** `SHA256(secretBytes || utf8("|F|" + secretHash + "|" + nonceHash + "|" + userHash + "|" + chunkHash + "|" + auxHash + "|" + clientVersion + "|" + modVersion))`

### Public Dummy Test Vector (using dummy secret `"DUMMY-PUBLIC-TEST-VECTOR-32BYTES"`, NEVER production secret)
- Inputs: `nonce="NONCE001"`, `username="TestUser"` (canonical `"testuser"`), `chunkHash="CHUNKHEX"`, `classProbeHash="PROBEHEX"`, `deviceId="PC:0123456789ABCDEF01234567"`, `antiTamperMask=0`, `clientVersion="2.4.2"`, `modVersion="2.4.2-sec1"`
- `shortSignature` = `30D60C257E07E67217445313E291281FAD9AAD8543EA68F2CDBB8FA753063CDB`
- `fullSignature`  = `874043A80467B10199B0F404B253A150393EDE08C2378ED13D490310EDC2CB85`

---

## 4. Windows CLI Commands

### Pack & Verify `r.dat`
```powershell
java -cp build\security_tools ArmyArchivePacker pack resources build\security\r_v1_242.dat --verify --copy resources\r.dat --copy assets\r.dat
```

### Generate Obfuscated String Literal
```powershell
java -cp build\security_tools ArmyStringObfGen 0x2B41 17 XOR false "/g"
```

### Run Local Mock Server (TCP or WebSocket `/g`)
```powershell
java -cp "build\midlet\Army2Promax_run.jar;build\security_tools" ArmySecurityMockServer 19229 tcp resources\r.dat
java -cp "build\midlet\Army2Promax_run.jar;build\security_tools" ArmySecurityMockServer 19229 ws resources\r.dat
```

### Run Full Automated Security Test Suite (Part H)
```powershell
java -cp "build\midlet\Army2Promax_run.jar;<serverJar>;lib\cldc_1.1.jar;lib\midp_2.1.jar;build\security_tools" ArmySecurityTestSuite
```
