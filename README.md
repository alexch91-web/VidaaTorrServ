# VIDAA DV Server

**4K Dolby Vision + Seeking on Hisense VIDAA TVs (via Lampa + TorrServer) — without freezing on embedded subtitles.**  
**4K Dolby Vision + перемотка на телевизорах Hisense VIDAA (через Lampa + TorrServer) — без зависаний из-за встроенных субтитров.**

> **Android (all devices: arm64 & armv7)** · **Windows (GUI)** · **Linux (GUI)** · **Linux (Console / Server / Raspberry Pi)**  
> **Interface / Интерфейс:** Русский & English (RU / EN toggle)

---

<p align="center">
  <b>♥ Поддержать проект / Support the Project ♥</b><br>
  Бесплатный проект с открытым исходным кодом. Если приложение помогло смотреть 4K Dolby Vision без зависаний — поддержите разработку!<br>
  Free open-source project. If it helped you watch 4K Dolby Vision smoothly — please support development!<br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d">
    <img src="assets/qr_donate.png" width="180" alt="QR Support / Поддержать" />
  </a><br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>👉 https://pay.cloudtips.ru/p/3871681d 👈</b></a>
</p>

---

## 🇷🇺 Русский

### Зачем это нужно?
Встроенный плеер телевизоров **Hisense VIDAA** зависает или сыпет артефактами на 4K Dolby Vision MKV с встроенными субтитрами (SRT/ASS/PGS).  
**VIDAA DV Server** включает в себя встроенный **TorrServer (MatriX)** и **Zero-Copy MKV-прокси**, который на лету вырезает дорожки субтитров из заголовка `Tracks` и видеокластеров `Cluster` (заменяя их на `Void` той же длины). Размер файла не меняется, процессор почти не нагружается, **Dolby Vision** и **перемотка (HTTP Range)** работают идеально.

### 📱 Android (ТВ-приставки, смартфоны, планшеты)
Скачайте готовый APK из раздела [**Releases**](https://github.com/alexch91-web/vidaa-dv-server/releases/latest):
- **`VIDAA-DV-Server-arm64.apk`** — для современных 64-битных Android / Android TV (Shield, Mi Box, смартфоны и т.д.)
- **`VIDAA-DV-Server-armv7.apk`** — для 32-битных Android TV приставок (X96Q, H96 и т.д.)

После установки просто откройте приложение и укажите показанный адрес (`http://<IP>:8091`) в **Lampa** на телевизоре.

### 💻 Windows — установка одной командой (PowerShell)
Автоматически установит Node.js (через `winget`), скачает TorrServer, создаст ярлыки на Рабочем столе и в меню Пуск, включит автозапуск и откроет окно приложения:
```powershell
irm https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.ps1 | iex
```

### 🐧 Linux с графическим интерфейсом (GUI) — одной командой
Автоматически установит зависимости (`nodejs`, `curl`), скачает TorrServer под вашу архитектуру (`amd64` / `arm64` / `armv7`), создаст ярлык `.desktop` и настроит автозапуск:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux для консоли (сервер / Raspberry Pi / Orange Pi / SSH) — одной командой
Установит зависимости, настроит и запустит службу автозапуска `systemd`, добавит команду `vidaa-dv-server --cli`:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --cli
```

### ⚙️ Управление автозапуском
- В графическом интерфейсе (Windows / Linux GUI / Android) — переключатель **«Автозапуск»** в окне **Настройки**.
- Из терминала:
  ```bash
  vidaa-dv-server --autostart on
  vidaa-dv-server --autostart off
  ```

---

## 🇬🇧 English

### Why?
**Hisense VIDAA** built-in media players freeze or stutter on 4K Dolby Vision MKV streams containing embedded subtitle tracks.  
**VIDAA DV Server** bundles **TorrServer (MatriX)** with a **Zero-Copy MKV Proxy** that strips subtitle tracks from MKV `Tracks` headers and wipes subtitle blocks inside `Cluster`s to equal-length `Void` elements on the fly — keeping exact file size, near-zero CPU usage, full **Dolby Vision**, and instant **HTTP Range seeking**.

### 📱 Android (TV Boxes, Phones, Tablets)
Download the latest APK from [**Releases**](https://github.com/alexch91-web/vidaa-dv-server/releases/latest):
- **`VIDAA-DV-Server-arm64.apk`** — for modern 64-bit Android / Android TV devices
- **`VIDAA-DV-Server-armv7.apk`** — for 32-bit Android TV boxes (X96Q, etc.)

Open the app and enter the displayed URL (`http://<IP>:8091`) in **Lampa** on your Hisense TV.

### 💻 Windows — One-Command Install (PowerShell)
Auto-installs Node.js (via `winget`), downloads TorrServer, creates Desktop & Start Menu shortcuts, enables autostart, and launches the GUI:
```powershell
irm https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.ps1 | iex
```

### 🐧 Linux Desktop (GUI) — One-Command Install
Auto-installs dependencies (`nodejs`, `curl` via `apt`/`dnf`/`pacman`/`apk`/`zypper`), downloads TorrServer for `amd64`/`arm64`/`armv7`, creates `.desktop` shortcuts, and enables autostart:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux Console (Headless / Raspberry Pi / Server / SSH) — One-Command Install
Auto-installs dependencies, sets up and starts a `systemd` autostart service, and adds `vidaa-dv-server --cli`:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ Поддержать автора / Support the Author ♥</b><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>https://pay.cloudtips.ru/p/3871681d</b></a>
</p>
