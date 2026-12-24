<p align="center">
  <img src="../assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center"><a href="../README.md">🇷🇺 Русский</a> · <a href="../README.en.md">🇬🇧 English</a> · <b>🇨🇳 中文</b> · <a href="README.es.md">🇪🇸 Español</a> · <a href="README.hi.md">🇮🇳 हिन्दी</a> · <a href="README.ar.md">🇸🇦 العربية</a> · <a href="README.pt.md">🇧🇷 Português</a> · <a href="README.fr.md">🇫🇷 Français</a> · <a href="README.de.md">🇩🇪 Deutsch</a> · <a href="README.ja.md">🇯🇵 日本語</a></p>

<p align="center">
  <b>海信 VIDAA 电视 4K 杜比视界 + 进度拖动（Lampa + TorrServer）— 解决内嵌字幕卡顿问题。</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ 支持项目开发 ♥</b><br>
  免费开源项目。如果它帮您流畅观看了 4K 杜比视界影片，欢迎扫码支持作者！<br><br>
  <a href="https://boosty.to/alexch911/donate">
    <img src="../assets/qr_donate_intl.png" width="180" alt="QR Support" />
  </a><br><br>
  <a href="https://boosty.to/alexch911/donate"><b>👉 https://boosty.to/alexch911/donate 👈</b></a>
</p>

---

### 为什么需要它？
**海信 VIDAA** 内置播放器在播放带内嵌字幕的 4K 杜比视界 MKV 时容易卡死或花屏。**VidaaTorrServ** 内置 **TorrServer (MatriX)** 与 **零拷贝 MKV 代理**，实时移除内嵌字幕，完整保留杜比视界与快进拖动。支持 10 种语言界面。

### 📱 Android（电视盒子、手机、平板）
从 [**Releases**](https://github.com/alexch91-web/VidaaTorrServ/releases/latest) 下载 APK（64位选 `VidaaTorrServ-arm64.apk`，32位盒子选 `VidaaTorrServ-armv7.apk`），在 **Lampa** 中填入 `http://<IP>:8091`。

### 💻 Windows — 一键安装 (PowerShell)
```powershell
irm https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.ps1 | iex
```

### 🐧 Linux 桌面版 (GUI) — 一键安装
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux 命令行版 (服务器 / 树莓派 / SSH) — 一键安装
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ 支持项目开发 ♥</b><br>
  <a href="https://boosty.to/alexch911/donate"><b>https://boosty.to/alexch911/donate</b></a>
</p>

<sub>免责声明：VidaaTorrServ 是基于 TorrServer 的独立开源项目，与海信、VIDAA USA 或杜比实验室无关。</sub>
