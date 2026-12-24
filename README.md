<p align="center">
  <img src="assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center">
  🇷🇺 <b>Русский</b> &nbsp;|&nbsp; <a href="README.en.md">🇬🇧 English</a>
</p>

<p align="center">
  <b>4K Dolby Vision + перемотка на телевизорах Hisense VIDAA (через Lampa + TorrServer) — без зависаний из-за встроенных субтитров.</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ Поддержать проект ♥</b><br>
  Бесплатный проект с открытым исходным кодом. Если приложение помогло смотреть 4K Dolby Vision без зависаний — поддержите разработку!<br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d">
    <img src="assets/qr_donate.png" width="180" alt="QR Поддержать" />
  </a><br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>👉 https://pay.cloudtips.ru/p/3871681d 👈</b></a>
</p>

---

### Зачем это нужно?
Встроенный плеер телевизоров **Hisense VIDAA** зависает или сыпет артефактами на 4K Dolby Vision MKV с встроенными субтитрами (SRT/ASS/PGS).  
**VidaaTorrServ** включает в себя встроенный **TorrServer (MatriX)** и **Zero-Copy MKV-прокси**, который на лету вырезает дорожки субтитров из заголовка `Tracks` и видеокластеров `Cluster` (заменяя их на `Void` той же длины). Размер файла не меняется, процессор почти не нагружается, **Dolby Vision** и **перемотка (HTTP Range)** работают идеально. Интерфейс поддерживает **RU / EN**.

### 📱 Android (ТВ-приставки, смартфоны, планшеты)
Скачайте готовый APK из раздела [**Releases**](https://github.com/alexch91-web/vidaa-dv-server/releases/latest):
- **`VidaaTorrServ-arm64.apk`** — для современных 64-битных Android / Android TV (Shield, Mi Box, смартфоны и т.д.)
- **`VidaaTorrServ-armv7.apk`** — для 32-битных Android TV приставок (X96Q, H96 и т.д.)

После установки откройте **VidaaTorrServ** и укажите показанный адрес (`http://<IP>:8091`) в **Lampa** на телевизоре.

### 💻 Windows — установка одной командой (PowerShell)
Автоматически установит Node.js (через `winget`), скачает TorrServer, создаст ярлыки с иконкой на Рабочем столе и в меню Пуск, включит автозапуск и откроет окно приложения:
```powershell
irm https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.ps1 | iex
```

### 🐧 Linux с графическим интерфейсом (GUI) — одной командой
Автоматически установит зависимости (`nodejs`, `curl`), скачает TorrServer под вашу архитектуру (`amd64` / `arm64` / `armv7`), создаст ярлык `.desktop` с иконкой и настроит автозапуск:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux для консоли (сервер / Raspberry Pi / Orange Pi / SSH) — одной командой
Установит зависимости, настроит и запустит службу автозапуска `systemd`, добавит команду `vidaa-dv-server --cli`:
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/vidaa-dv-server/main/desktop/install.sh | bash -s -- --cli
```

### ⚙️ Управление автозапуском
- В графическом интерфейсе (Android / Windows / Linux GUI) — галочка **«Автозапуск»** в окне **Настройки**.
- Из терминала:
  ```bash
  vidaa-dv-server --autostart on
  vidaa-dv-server --autostart off
  ```

---

<p align="center">
  <b>♥ Поддержать автора ♥</b><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>https://pay.cloudtips.ru/p/3871681d</b></a>
</p>

<sub>Дисклеймер: VidaaTorrServ — независимый open-source проект на базе TorrServer. Не связан с Hisense, VIDAA USA и Dolby Laboratories.</sub>
