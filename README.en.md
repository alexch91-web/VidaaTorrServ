<p align="center">
  <img src="assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center"><a href="README.md">🇷🇺 Русский</a> · <b>🇬🇧 English</b> · <a href="docs/README.zh.md">🇨🇳 中文</a> · <a href="docs/README.es.md">🇪🇸 Español</a> · <a href="docs/README.hi.md">🇮🇳 हिन्दी</a> · <a href="docs/README.ar.md">🇸🇦 العربية</a> · <a href="docs/README.pt.md">🇧🇷 Português</a> · <a href="docs/README.fr.md">🇫🇷 Français</a> · <a href="docs/README.de.md">🇩🇪 Deutsch</a> · <a href="docs/README.ja.md">🇯🇵 日本語</a></p>

<p align="center">
  <b>4K Dolby Vision + Seeking on Hisense VIDAA TVs (via Lampa + TorrServer) — without freezing on embedded subtitles.</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ Support the Project ♥</b><br>
  Free open-source project. If it helped you watch 4K Dolby Vision smoothly — please support development!<br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d">
    <img src="assets/qr_donate.png" width="180" alt="QR Support" />
  </a><br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>👉 https://pay.cloudtips.ru/p/3871681d 👈</b></a>
</p>

---

### Why?
**Hisense VIDAA** built-in players freeze or stutter on 4K Dolby Vision MKVs with embedded subtitles. **VidaaTorrServ** bundles **TorrServer (MatriX)** with a **Zero-Copy MKV Proxy** that strips subtitles on the fly while preserving full Dolby Vision and HTTP Range seeking. UI available in 10 languages.

### 📱 Android (TV Boxes, Phones, Tablets)
Download the APK from [**Releases**](https://github.com/alexch91-web/VidaaTorrServ/releases/latest) (`VidaaTorrServ-arm64.apk` for 64-bit or `VidaaTorrServ-armv7.apk` for 32-bit boxes) and enter `http://<IP>:8091` in **Lampa**.

### 💻 Windows — One-Command Install (PowerShell)
```powershell
irm https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.ps1 | iex
```

### 🐧 Linux Desktop (GUI) — One-Command Install
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux Console (Headless / Raspberry Pi / SSH) — One-Command Install
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ Support the Project ♥</b><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>https://pay.cloudtips.ru/p/3871681d</b></a>
</p>

<sub>Disclaimer: VidaaTorrServ is an independent open-source project powered by TorrServer. Not affiliated with Hisense, VIDAA USA, or Dolby Laboratories.</sub>
