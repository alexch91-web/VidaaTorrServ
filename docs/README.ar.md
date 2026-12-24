<p align="center">
  <img src="../assets/logo.png" width="128" alt="VidaaTorrServ Logo" />
</p>

<h1 align="center">VidaaTorrServ</h1>

<p align="center"><a href="../README.md">🇷🇺 Русский</a> · <a href="../README.en.md">🇬🇧 English</a> · <a href="README.zh.md">🇨🇳 中文</a> · <a href="README.es.md">🇪🇸 Español</a> · <a href="README.hi.md">🇮🇳 हिन्दी</a> · <b>🇸🇦 العربية</b> · <a href="README.pt.md">🇧🇷 Português</a> · <a href="README.fr.md">🇫🇷 Français</a> · <a href="README.de.md">🇩🇪 Deutsch</a> · <a href="README.ja.md">🇯🇵 日本語</a></p>

<p align="center">
  <b>تشغيل 4K Dolby Vision مع التقديم على تلفازات Hisense VIDAA (عبر Lampa + TorrServer) — بدون تجمّد بسبب الترجمة المدمجة.</b><br>
  <b>Android (arm64 & armv7)</b> · <b>Windows (GUI)</b> · <b>Linux (GUI)</b> · <b>Linux (Console / Raspberry Pi)</b>
</p>

---

<p align="center">
  <b>♥ ادعم المشروع ♥</b><br>
  مشروع مجاني مفتوح المصدر. إذا ساعدك على مشاهدة 4K Dolby Vision بسلاسة — يرجى دعم التطوير!<br><br>
  <a href="https://boosty.to/alexch911/donate">
    <img src="../assets/qr_donate_intl.png" width="180" alt="QR Support" />
  </a><br><br>
  <a href="https://boosty.to/alexch911/donate"><b>👉 https://boosty.to/alexch911/donate 👈</b></a>
</p>

---

### لماذا؟
يتجمّد مشغّل **Hisense VIDAA** عند تشغيل ملفات MKV بتقنية Dolby Vision التي تحتوي على ترجمة مدمجة. يدمج **VidaaTorrServ** بين **TorrServer** وبروكسي **Zero-Copy MKV** لإزالة الترجمة المدمجة فورياً مع الحفاظ على Dolby Vision والتقديم. يدعم 10 لغات.

### 📱 Android (أجهزة TV Box والهواتف)
حمّل ملف APK من [**Releases**](https://github.com/alexch91-web/VidaaTorrServ/releases/latest) (`VidaaTorrServ-arm64.apk` أو `VidaaTorrServ-armv7.apk`) وأدخل `http://<IP>:8091` في **Lampa**.

### 💻 Windows — التثبيت بأمر واحد (PowerShell)
```powershell
irm https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.ps1 | iex
```

### 🐧 Linux بواجهة رسومية (GUI) — بأمر واحد
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --gui
```

### 🖥️ Linux للطرفية (خادم / Raspberry Pi / SSH) — بأمر واحد
```bash
curl -fsSL https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop/install.sh | bash -s -- --cli
```

---

<p align="center">
  <b>♥ ادعم المشروع ♥</b><br>
  <a href="https://boosty.to/alexch911/donate"><b>https://boosty.to/alexch911/donate</b></a>
</p>

<sub>إخلاء مسؤولية: VidaaTorrServ مشروع مفتوح المصدر مستقل وغير تابع لـ Hisense أو VIDAA USA أو Dolby.</sub>
