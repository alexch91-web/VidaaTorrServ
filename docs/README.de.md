<p align="center">
  <img src="../assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center"><a href="../README.md">🇷🇺 Русский</a> · <a href="../README.en.md">🇬🇧 English</a> · <a href="README.zh.md">🇨🇳 中文</a> · <a href="README.es.md">🇪🇸 Español</a> · <a href="README.hi.md">🇮🇳 हिन्दी</a> · <a href="README.ar.md">🇸🇦 العربية</a> · <a href="README.pt.md">🇧🇷 Português</a> · <a href="README.fr.md">🇫🇷 Français</a> · <b>🇩🇪 Deutsch</b> · <a href="README.ja.md">🇯🇵 日本語</a></p>

<p align="center">
  <b>4K Dolby Vision + Spulen auf Hisense VIDAA TVs (Lampa + TorrServer) — ohne Einfrieren durch eingebettete Untertitel.</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ Projekt unterstützen ♥</b><br>
  Kostenloses Open-Source-Projekt. Wenn es dir geholfen hat, 4K Dolby Vision flüssig zu schauen — unterstütze die Entwicklung!<br><br>
  <a href="https://boosty.to/alexch911/donate">
    <img src="../assets/qr_donate_intl.png" width="180" alt="QR Support" />
  </a><br><br>
  <a href="https://boosty.to/alexch911/donate"><b>👉 https://boosty.to/alexch911/donate 👈</b></a>
</p>

---

### Warum?
Der **Hisense VIDAA** Player friert bei 4K Dolby Vision MKVs mit eingebetteten Untertiteln ein. **VidaaTorrServ** kombiniert **TorrServer (MatriX)** mit einem **Zero-Copy MKV-Proxy**, der Untertitel live entfernt und Dolby Vision + Spulen erhält. 10 Sprachen integriert.

### 📱 Android (TV-Boxen, Smartphones, Tablets)
APK unter [**Releases**](https://github.com/alexch91-web/VidaaTorrServ/releases/latest) laden (`VidaaTorrServ-arm64.apk` oder `VidaaTorrServ-armv7.apk`) und `http://<IP>:8091` in **Lampa** eintragen.

### 💻 Windows — Installation mit einem Befehl (PowerShell)
```powershell
irm https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.ps1 | iex
```

### 🐧 Linux Desktop (GUI) — Ein Befehl
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux Konsole (Server / Raspberry Pi / SSH) — Ein Befehl
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ Projekt unterstützen ♥</b><br>
  <a href="https://boosty.to/alexch911/donate"><b>https://boosty.to/alexch911/donate</b></a>
</p>

<sub>Hinweis: VidaaTorrServ ist ein unabhängiges Open-Source-Projekt auf Basis von TorrServer. Nicht verbunden mit Hisense, VIDAA USA oder Dolby.</sub>
