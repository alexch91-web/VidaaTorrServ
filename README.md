<p align="center">
  <img src="assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center"><b>🇷🇺 Русский</b> · <a href="README.en.md">🇬🇧 English</a> · <a href="docs/README.zh.md">🇨🇳 中文</a> · <a href="docs/README.es.md">🇪🇸 Español</a> · <a href="docs/README.hi.md">🇮🇳 हिन्दी</a> · <a href="docs/README.ar.md">🇸🇦 العربية</a> · <a href="docs/README.pt.md">🇧🇷 Português</a> · <a href="docs/README.fr.md">🇫🇷 Français</a> · <a href="docs/README.de.md">🇩🇪 Deutsch</a> · <a href="docs/README.ja.md">🇯🇵 日本語</a></p>

<p align="center">
  <b>4K Dolby Vision + перемотка на телевизорах Hisense VIDAA (через Lampa + TorrServer) — без зависаний из-за встроенных субтитров.</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ Поддержать проект ♥</b><br>
  Бесплатный проект с открытым исходным кодом. Если приложение помогло смотреть 4K Dolby Vision без зависаний — поддержите разработку!<br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d">
    <img src="assets/qr_donate.png" width="180" alt="QR Support" />
  </a><br><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>👉 https://pay.cloudtips.ru/p/3871681d 👈</b></a>
</p>

---

### Зачем это нужно?
Встроенный плеер телевизоров **Hisense VIDAA** зависает или сыпет артефактами на 4K Dolby Vision MKV с встроенными субтитрами. **VidaaTorrServ** объединяет **TorrServer (MatriX)** и **Zero-Copy MKV-прокси**, вырезая субтитры на лету без потери Dolby Vision и перемотки. Интерфейс доступен на 10 языках.

### 📱 Android (ТВ-приставки, смартфоны, планшеты)
Скачайте APK из раздела [**Releases**](https://github.com/alexch91-web/VidaaTorrServ/releases/latest) (`VidaaTorrServ-arm64.apk` для 64-bit или `VidaaTorrServ-armv7.apk` для 32-bit приставок) и укажите адрес `http://<IP>:8091` в **Lampa**.

### 💻 Windows — установка одной командой (PowerShell)
```powershell
irm https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.ps1 | iex
```

### 🐧 Linux GUI — установка одной командой
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux Console (сервер / Raspberry Pi / SSH) — одной командой
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ Поддержать проект ♥</b><br>
  <a href="https://pay.cloudtips.ru/p/3871681d"><b>https://pay.cloudtips.ru/p/3871681d</b></a>
</p>

<sub>Дисклеймер: VidaaTorrServ — независимый open-source проект на базе TorrServer. Не связан с Hisense, VIDAA USA и Dolby Laboratories.</sub>
