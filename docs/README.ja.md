<p align="center">
  <img src="../assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center"><a href="../README.md">🇷🇺 Русский</a> · <a href="../README.en.md">🇬🇧 English</a> · <a href="README.zh.md">🇨🇳 中文</a> · <a href="README.es.md">🇪🇸 Español</a> · <a href="README.hi.md">🇮🇳 हिन्दी</a> · <a href="README.ar.md">🇸🇦 العربية</a> · <a href="README.pt.md">🇧🇷 Português</a> · <a href="README.fr.md">🇫🇷 Français</a> · <a href="README.de.md">🇩🇪 Deutsch</a> · <b>🇯🇵 日本語</b></p>

<p align="center">
  <b>Hisense VIDAA テレビで 4K Dolby Vision ＋ シーク再生（Lampa + TorrServer）— 埋め込み字幕によるフリーズを解消。</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ プロジェクトを支援 ♥</b><br>
  無料のオープンソースプロジェクトです。4K Dolby Vision を快適に視聴できたら、ぜひ開発をご支援ください！<br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d">
    <img src="../assets/qr_donate.png" width="180" alt="QR Support" />
  </a><br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>👉 https://pay.cloudtips.ru/p/3871681d 👈</b></a>
</p>

---

### なぜ必要？
**Hisense VIDAA** 標準プレーヤーは埋め込み字幕付き 4K Dolby Vision MKV で停止・ブロックノイズが発生します。**VidaaTorrServ** は **TorrServer (MatriX)** と **ゼロコピー MKV プロキシ** を統合し、字幕を即時除去して Dolby Vision とシークを維持します。10言語対応。

### 📱 Android（TVボックス・スマホ・タブレット）
[**Releases**](https://github.com/alexch91-web/VidaaTorrServ/releases/latest) から APK（64bit: `VidaaTorrServ-arm64.apk` / 32bit: `VidaaTorrServ-armv7.apk`）を入手し、**Lampa** に `http://<IP>:8091` を入力してください。

### 💻 Windows — ワンコマンドインストール (PowerShell)
```powershell
irm https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.ps1 | iex
```

### 🐧 Linux デスクトップ (GUI) — ワンコマンド
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux コンソール (サーバー / Raspberry Pi / SSH) — ワンコマンド
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ プロジェクトを支援 ♥</b><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>https://pay.cloudtips.ru/p/3871681d</b></a>
</p>

<sub>免責事項：VidaaTorrServ は TorrServer を利用した独立オープンソースプロジェクトであり、Hisense・VIDAA USA・Dolby とは無関係です。</sub>
