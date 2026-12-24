<p align="center">
  <img src="assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center">
  <a href="README.md">🇷🇺 Русский</a> &nbsp;|&nbsp; 🇬🇧 <b>English</b>
</p>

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
**Hisense VIDAA** built-in media players freeze or stutter on 4K Dolby Vision MKV streams containing embedded subtitle tracks (SRT/ASS/PGS).  
**VidaaTorrServ** bundles **TorrServer (MatriX)** with a **Zero-Copy MKV Proxy** that strips subtitle tracks from MKV `Tracks` headers and wipes subtitle blocks inside `Cluster`s to equal-length `Void` elements on the fly — keeping exact file size, near-zero CPU usage, full **Dolby Vision**, and instant **HTTP Range seeking**. Built-in **RU / EN** interface.

### 📱 Android (TV Boxes, Phones, Tablets)
Download the latest APK from [**Releases**](https://github.com/alexch91-web/vidaa-dv-server/releases/latest):
- **`VidaaTorrServ-arm64.apk`** — for modern 64-bit Android / Android TV devices (Shield, Mi Box, phones, etc.)
- **`VidaaTorrServ-armv7.apk`** — for 32-bit Android TV boxes (X96Q, H96, etc.)

Open **VidaaTorrServ** and enter the displayed URL (`http://<IP>:8091`) in **Lampa** on your Hisense TV.

### 💻 Windows — One-Command Install (PowerShell)
Auto-installs Node.js (via `winget`), downloads TorrServer, creates Desktop & Start Menu shortcuts with icon, enables autostart, and launches the GUI:
```powershell
irm https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.ps1 | iex
```

### 🐧 Linux Desktop (GUI) — One-Command Install
Auto-installs dependencies (`nodejs`, `curl` via `apt`/`dnf`/`pacman`/`apk`/`zypper`), downloads TorrServer for `amd64`/`arm64`/`armv7`, creates `.desktop` shortcuts with icon, and enables autostart:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux Console (Headless / Raspberry Pi / Server / SSH) — One-Command Install
Auto-installs dependencies, sets up and starts a `systemd` autostart service, and adds `vidaa-dv-server --cli`:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --cli
```

### ⚙️ Autostart Control
- In the GUI (Android / Windows / Linux GUI) — toggle **Autostart** in **Settings**.
- From terminal:
  ```bash
  vidaa-dv-server --autostart on
  vidaa-dv-server --autostart off
  ```

---

<p align="center">
  <b>♥ Support the Author ♥</b><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>https://pay.cloudtips.ru/p/3871681d</b></a>
</p>

<sub>Disclaimer: VidaaTorrServ is an independent open-source community project powered by TorrServer. Not affiliated with Hisense, VIDAA USA, or Dolby Laboratories.</sub>
