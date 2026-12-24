package com.vidaadv.server;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String DONATE_URL = "https://pay.cloudtips.ru/p/3871681d";
    private boolean isEn;

    private String t(String ru, String en) {
        return isEn ? en : ru;
    }
    private Typeface fontLight;
    private Typeface fontRegular;
    private Typeface fontSemiBold;

    private TextView statusBadge;
    private TextView sysChipView;
    private TextView urlView;
    private TextView webUrlView;
    private TextView speedValView;
    private TextView peersValView;
    private TextView countValView;
    private TextView modeInfoView;
    private LinearLayout torrentsContainer;
    private Button toggleBtn;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private boolean polling = false;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!polling) return;
            fetchTorrStats();
            uiHandler.postDelayed(this, 2500);
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshHeaderState();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }

        isEn = "en".equals(Prefs.getLang(this));
        loadFonts();

        FrameLayout rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(Color.parseColor("#060A14"));

        ImageView bgImg = new ImageView(this);
        bgImg.setImageResource(R.drawable.bg_wallpaper);
        bgImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        rootFrame.addView(bgImg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View scrim = new View(this);
        scrim.setBackgroundColor(Color.parseColor("#70050914"));
        rootFrame.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(20), dp(24), dp(20));
        rootFrame.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // === TOP BAR ===
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView logoImg = new ImageView(this);
        logoImg.setImageResource(R.drawable.ic_logo);
        logoImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        logoLp.rightMargin = dp(12);
        titleRow.addView(logoImg, logoLp);

        TextView brandTitle = makeText("VidaaTorrServ", 25, Color.WHITE, fontSemiBold);
        brandTitle.setLetterSpacing(0.04f);
        titleRow.addView(brandTitle);

        statusBadge = makeText("● ОНЛАЙН", 11, Color.parseColor("#4ADE80"), fontSemiBold);
        statusBadge.setPadding(dp(12), dp(4), dp(12), dp(4));
        statusBadge.setBackground(makePillBg("#2422C55E", "#664ADE80", 20));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.leftMargin = dp(14);
        titleRow.addView(statusBadge, badgeLp);
        titleCol.addView(titleRow);

        TextView subtitle = makeText(t(
                "TorrServer + фикс Dolby Vision для Hisense VIDAA  ·  Бесплатный проект — поддержите автора",
                "TorrServer + Dolby Vision fix for Hisense VIDAA  ·  Free project — please support the author"),
                12, Color.parseColor("#94A3B8"), fontRegular);
        subtitle.setPadding(0, dp(3), 0, 0);
        titleCol.addView(subtitle);

        topBar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button langBtn = makeGlassButton(isEn ? "RU" : "EN");
        langBtn.setTextSize(12);
        langBtn.setPadding(dp(14), dp(6), dp(14), dp(6));
        langBtn.setOnClickListener(v -> {
            Prefs.setLang(this, isEn ? "ru" : "en");
            recreate();
        });
        LinearLayout.LayoutParams langLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        langLp.rightMargin = dp(10);
        topBar.addView(langBtn, langLp);

        sysChipView = makeText("", 12, Color.parseColor("#CBD5E1"), fontRegular);
        sysChipView.setPadding(dp(14), dp(7), dp(14), dp(7));
        sysChipView.setBackground(makePillBg("#660F172A", "#26FFFFFF", 18));
        topBar.addView(sysChipView);
        content.addView(topBar);

        // === CENTER DASHBOARD ===
        LinearLayout cardsRow = new LinearLayout(this);
        cardsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cardsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        cardsLp.topMargin = dp(20);
        cardsLp.bottomMargin = dp(18);
        content.addView(cardsRow, cardsLp);

        // Left card: Connection & live metrics
        LinearLayout leftCard = makeGlassCard();
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
        leftLp.rightMargin = dp(10);
        cardsRow.addView(leftCard, leftLp);

        TextView addrLabel = makeText(t("АДРЕС ДЛЯ LAMPA НА ТЕЛЕВИЗОРЕ", "LAMPA SERVER ADDRESS ON TV"), 11, Color.parseColor("#94A3B8"), fontSemiBold);
        addrLabel.setLetterSpacing(0.12f);
        leftCard.addView(addrLabel);

        LinearLayout urlBox = new LinearLayout(this);
        urlBox.setOrientation(LinearLayout.VERTICAL);
        urlBox.setBackground(makePillBg("#4038BDF8", "#6638BDF8", 14));
        urlBox.setPadding(dp(14), dp(11), dp(14), dp(11));
        LinearLayout.LayoutParams urlBoxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        urlBoxLp.topMargin = dp(8);
        urlBoxLp.bottomMargin = dp(14);

        urlView = makeText("", 20, Color.WHITE, fontSemiBold);
        urlView.setSingleLine(true);
        urlBox.addView(urlView);

        webUrlView = makeText("", 11, Color.parseColor("#BAE6FD"), fontRegular);
        webUrlView.setSingleLine(true);
        webUrlView.setPadding(0, dp(3), 0, 0);
        urlBox.addView(webUrlView);
        leftCard.addView(urlBox, urlBoxLp);

        LinearLayout metricsRow = new LinearLayout(this);
        metricsRow.setOrientation(LinearLayout.HORIZONTAL);
        speedValView = addMetricTile(metricsRow, t("СКОРОСТЬ", "SPEED"), t("0.0 МБ/с", "0.0 MB/s"), false);
        peersValView = addMetricTile(metricsRow, t("ПИРЫ", "PEERS"), "0", false);
        countValView = addMetricTile(metricsRow, t("ТОРРЕНТЫ", "TORRENTS"), "0", true);
        leftCard.addView(metricsRow);

        View spacer = new View(this);
        leftCard.addView(spacer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        modeInfoView = makeText(t("Подключение к TorrServer...", "Connecting to TorrServer..."), 12, Color.parseColor("#94A3B8"), fontRegular);
        leftCard.addView(modeInfoView);

        // Middle card: Active torrents / ready state
        LinearLayout rightCard = makeGlassCard();
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f);
        rightLp.leftMargin = dp(6);
        rightLp.rightMargin = dp(6);
        cardsRow.addView(rightCard, rightLp);

        TextView listTitle = makeText(t("АКТИВНЫЕ РАЗДАЧИ TORRSERVER", "ACTIVE TORRENTS"), 11, Color.parseColor("#94A3B8"), fontSemiBold);
        listTitle.setLetterSpacing(0.12f);
        listTitle.setPadding(0, 0, 0, dp(12));
        rightCard.addView(listTitle);

        ScrollView listScroll = new ScrollView(this);
        listScroll.setVerticalScrollBarEnabled(false);
        torrentsContainer = new LinearLayout(this);
        torrentsContainer.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(torrentsContainer);
        rightCard.addView(listScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Right card: Always-visible Support / Donate QR card
        LinearLayout donateCard = new LinearLayout(this);
        donateCard.setOrientation(LinearLayout.VERTICAL);
        donateCard.setGravity(Gravity.CENTER_HORIZONTAL);
        donateCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        donateCard.setBackground(makePillBg("#B8141B2D", "#88F59E0B", 20));
        LinearLayout.LayoutParams donateCardLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.78f);
        donateCardLp.leftMargin = dp(10);
        cardsRow.addView(donateCard, donateCardLp);

        TextView donateTitle = makeText(t("♥ ПОДДЕРЖАТЬ", "♥ SUPPORT"), 12, Color.parseColor("#FBBF24"), fontSemiBold);
        donateTitle.setLetterSpacing(0.12f);
        donateCard.addView(donateTitle);

        TextView donateSub = makeText(t("Поддержать разработку\nи новые обновления", "Support development\nand future updates"), 11, Color.parseColor("#E2E8F0"), fontRegular);
        donateSub.setGravity(Gravity.CENTER);
        donateSub.setPadding(0, dp(4), 0, dp(10));
        donateCard.addView(donateSub);

        ImageView mainQr = new ImageView(this);
        mainQr.setImageResource(R.drawable.qr_donate);
        mainQr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mainQr.setPadding(dp(8), dp(8), dp(8), dp(8));
        mainQr.setBackground(makePillBg("#FFFFFFFF", "#44F59E0B", 14));
        LinearLayout.LayoutParams mainQrLp = new LinearLayout.LayoutParams(dp(146), dp(146));
        donateCard.addView(mainQr, mainQrLp);

        TextView qrScanHint = makeText(t("Наведите камеру телефона", "Scan with phone camera"), 11, Color.parseColor("#94A3B8"), fontRegular);
        qrScanHint.setPadding(0, dp(8), 0, dp(2));
        donateCard.addView(qrScanHint);

        TextView qrUrlText = makeText("pay.cloudtips.ru/p/3871681d", 11, Color.parseColor("#FDE68A"), fontSemiBold);
        qrUrlText.setSingleLine(true);
        donateCard.addView(qrUrlText);

        View donateSpacer = new View(this);
        donateCard.addView(donateSpacer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button cardDonateBtn = makeAccentButton(t("♥ Поддержать", "♥ Support"));
        cardDonateBtn.setOnClickListener(v -> showDonateDialog());
        LinearLayout.LayoutParams cdbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cdbLp.topMargin = dp(8);
        donateCard.addView(cardDonateBtn, cdbLp);

        // === BOTTOM BAR ===
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        toggleBtn = makeGlassButton(t("Остановить", "Stop"));
        toggleBtn.setOnClickListener(v -> {
            if (ServerService.isRunning()) stopSvc(); else startSvc();
        });
        addBottomButton(bottomBar, toggleBtn);

        Button settingsBtn = makeGlassButton(t("Настройки", "Settings"));
        settingsBtn.setOnClickListener(v -> showSettingsDialog());
        addBottomButton(bottomBar, settingsBtn);

        Button helpBtn = makeGlassButton(t("Как это работает", "How it works"));
        helpBtn.setOnClickListener(v -> showHelpDialog());
        addBottomButton(bottomBar, helpBtn);

        Button donateBtn = makeAccentButton(t("♥ Поддержать", "♥ Support"));
        donateBtn.setOnClickListener(v -> showDonateDialog());
        addBottomButton(bottomBar, donateBtn);

        TextView bgHint = makeText(t("♥ Поддержать проект: pay.cloudtips.ru/p/3871681d", "♥ Support project: pay.cloudtips.ru/p/3871681d"),
                12, Color.parseColor("#FDE68A"), fontRegular);
        bgHint.setGravity(Gravity.END);
        bottomBar.addView(bgHint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        content.addView(bottomBar);
        setContentView(rootFrame);
        cardDonateBtn.requestFocus();

        if (!ServerService.isRunning() && Prefs.isAutoStart(this)) {
            startSvc();
        }
        refreshHeaderState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(ServerService.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stateReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, f);
        }
        polling = true;
        uiHandler.post(pollTask);
        refreshHeaderState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        polling = false;
        uiHandler.removeCallbacks(pollTask);
        unregisterReceiver(stateReceiver);
    }

    @Override
    protected void onDestroy() {
        bg.shutdownNow();
        super.onDestroy();
    }

    private void loadFonts() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                fontLight = getResources().getFont(R.font.font_light);
                fontRegular = getResources().getFont(R.font.font_regular);
                fontSemiBold = getResources().getFont(R.font.font_semibold);
                return;
            } catch (Exception ignored) {
            }
        }
        fontLight = Typeface.create("sans-serif-light", Typeface.NORMAL);
        fontRegular = Typeface.create("sans-serif", Typeface.NORMAL);
        fontSemiBold = Typeface.create("sans-serif-medium", Typeface.BOLD);
    }

    private void refreshHeaderState() {
        boolean on = ServerService.isRunning();
        String ip = ServerService.getLocalIp();
        int pp = Prefs.getProxyPort(this);
        int tp = Prefs.getTorrPort(this);

        statusBadge.setText(on ? t("● ОНЛАЙН", "● ONLINE") : t("○ ОСТАНОВЛЕН", "○ STOPPED"));
        statusBadge.setTextColor(on ? Color.parseColor("#4ADE80") : Color.parseColor("#F87171"));
        statusBadge.setBackground(makePillBg(
                on ? "#2422C55E" : "#24EF4444",
                on ? "#664ADE80" : "#66F87171",
                20));
        urlView.setText("http://" + ip + ":" + pp);
        webUrlView.setText(t("Веб-панель TorrServer: http://", "TorrServer Web UI: http://") + ip + ":" + tp);
        toggleBtn.setText(on ? t("Остановить", "Stop") : t("Запустить", "Start"));
    }

    private void fetchTorrStats() {
        final int tp = Prefs.getTorrPort(this);
        final String fmt = Prefs.getFormat(this);
        final boolean strip = Prefs.isStripSubs(this);
        bg.execute(() -> {
            String version = httpGet("http://127.0.0.1:" + tp + "/echo");
            String listJson = httpPost("http://127.0.0.1:" + tp + "/torrents", "{\"action\":\"list\"}");
            String sysChip = getNetSummary() + t("  ·  ОЗУ свободно: ", "  ·  Free RAM: ") + getRamFreeMb() + t(" МБ", " MB");

            int total = 0;
            int totalPeers = 0;
            double totalSpeed = 0;
            List<String[]> rows = new ArrayList<>();

            if (listJson != null) {
                try {
                    JSONArray arr = new JSONArray(listJson);
                    total = arr.length();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject t = arr.getJSONObject(i);
                        String name = t.optString("title", t.optString("name", "Без названия"));
                        int peers = t.optInt("active_peers", 0);
                        double speed = t.optDouble("download_speed", 0) / 1048576.0;
                        long sizeMb = t.optLong("torrent_size", 0) / 1048576L;
                        String stat = t.optString("stat_string", "");
                        totalPeers += peers;
                        totalSpeed += speed;
                        if (i < 6) {
                            String meta = String.format(Locale.US, "%.1f ГБ  ·  %s  ·  пиры: %d  ·  %.1f МБ/с",
                                    sizeMb / 1024.0, stat, peers, speed);
                            rows.add(new String[]{name, meta});
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            String modeLabel = "mp4".equals(fmt) ? "MP4 (FFmpeg)"
                    : ("mkv_ffmpeg".equals(fmt) ? "MKV (FFmpeg)" : t("MKV + перемотка", "MKV + seek"));
            String subsLabel = strip ? t("без субтитров", "no subtitles") : t("оригинал", "original");
            final String fMode = (version != null ? "TorrServer " + version.trim() : t("TorrServer запускается...", "TorrServer starting..."))
                    + "  ·  " + modeLabel + " (" + subsLabel + ")";
            final int fTotal = total;
            final int fPeers = totalPeers;
            final double fSpeed = totalSpeed;

            uiHandler.post(() -> {
                sysChipView.setText(sysChip);
                speedValView.setText(String.format(Locale.US, isEn ? "%.1f MB/s" : "%.1f МБ/с", fSpeed));
                peersValView.setText(String.valueOf(fPeers));
                countValView.setText(String.valueOf(fTotal));
                modeInfoView.setText(fMode);

                torrentsContainer.removeAllViews();
                if (rows.isEmpty()) {
                    addHintRow(t("1. В Lampa на Hisense укажите адрес слева", "1. Enter the left URL in Lampa on Hisense TV"));
                    addHintRow(t("2. Выберите фильм в 4K Dolby Vision", "2. Pick any 4K Dolby Vision movie"));
                    addHintRow(t("3. Сервер на лету уберёт титры — видео пойдёт без зависаний и с перемоткой", "3. Embedded subtitles are stripped on the fly — smooth playback + seeking"));
                    addHintRow(t("♥ Нравится приложение? Поддержать автора можно по QR-коду справа", "♥ Like this app? Support the author via the QR code on the right"));
                } else {
                    for (String[] r : rows) {
                        LinearLayout item = new LinearLayout(this);
                        item.setOrientation(LinearLayout.VERTICAL);
                        item.setBackground(makePillBg("#381E293B", "#22FFFFFF", 12));
                        item.setPadding(dp(13), dp(9), dp(13), dp(9));

                        TextView tName = makeText(r[0], 14, Color.WHITE, fontSemiBold);
                        tName.setSingleLine(true);
                        tName.setEllipsize(TextUtils.TruncateAt.END);
                        item.addView(tName);

                        TextView tMeta = makeText(r[1], 12, Color.parseColor("#94A3B8"), fontRegular);
                        tMeta.setPadding(0, dp(3), 0, 0);
                        item.addView(tMeta);

                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = dp(8);
                        torrentsContainer.addView(item, lp);
                    }
                }
            });
        });
    }

    private void addHintRow(String text) {
        TextView tv = makeText(text, 13, Color.parseColor("#CBD5E1"), fontRegular);
        tv.setBackground(makePillBg("#281E293B", "#1AFFFFFF", 12));
        tv.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        torrentsContainer.addView(tv, lp);
    }

    private void showHelpDialog() {
        String msg = t(
                "Что внутри приложения:\n\n"
                        + "• Встроенный TorrServer (MatriX) — качает торрент в буфер и отдаёт поток по локальной сети.\n\n"
                        + "• DV-прокси — на лету вырезает встроенные субтитры из заголовка MKV и видеокластеров, не меняя размер файла и не нагружая процессор. На Hisense VIDAA сохраняется Dolby Vision и работает перемотка.\n\n"
                        + "• Фоновая служба — продолжает работать после сворачивания и запускается сама при включении приставки.",
                "What's inside:\n\n"
                        + "• Built-in TorrServer (MatriX) — buffers torrents and streams over LAN.\n\n"
                        + "• Zero-Copy DV Proxy — strips embedded subtitles from MKV Tracks and Clusters on the fly without changing file size or CPU load. Preserves Dolby Vision and HTTP Range seeking on Hisense VIDAA.\n\n"
                        + "• Background service — keeps running in the background and auto-starts on boot.");
        new AlertDialog.Builder(this)
                .setTitle(t("Как работает VidaaTorrServ", "How VidaaTorrServ works"))
                .setMessage(msg)
                .setPositiveButton(t("Понятно", "Got it"), null)
                .setNeutralButton(t("♥ Поддержать", "♥ Support"), (d, w) -> showDonateDialog())
                .show();
    }

    private void showDonateDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(24), dp(18), dp(24), dp(10));

        TextView desc = makeText(t(
                "Если приложение оказалось полезным, можно поддержать автора.\nОтсканируйте QR-код камерой телефона:",
                "If this app helped you, please support the author.\nScan the QR code with your phone camera:"),
                13, Color.parseColor("#CBD5E1"), fontRegular);
        desc.setGravity(Gravity.CENTER);
        box.addView(desc);

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.qr_donate);
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qr.setPadding(dp(10), dp(10), dp(10), dp(10));
        qr.setBackground(makePillBg("#FFFFFFFF", "#33FFFFFF", 14));
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(dp(200), dp(200));
        qrLp.topMargin = dp(14);
        qrLp.bottomMargin = dp(12);
        box.addView(qr, qrLp);

        TextView link = makeText(DONATE_URL, 14, Color.parseColor("#38BDF8"), fontSemiBold);
        link.setGravity(Gravity.CENTER);
        box.addView(link);

        new AlertDialog.Builder(this)
                .setTitle(t("♥ Поддержать автора", "♥ Support the author"))
                .setView(box)
                .setPositiveButton(t("Открыть ссылку", "Open link"), (d, w) -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(DONATE_URL)));
                    } catch (Exception e) {
                        Toast.makeText(this, DONATE_URL, Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(t("Закрыть", "Close"), null)
                .show();
    }

    private void showSettingsDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(14), dp(22), dp(8));

        EditText proxyInput = new EditText(this);
        proxyInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        proxyInput.setText(String.valueOf(Prefs.getProxyPort(this)));
        box.addView(makeDialogLabel("Порт прокси (этот порт указывать в Lampa)"));
        box.addView(proxyInput);

        EditText torrInput = new EditText(this);
        torrInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        torrInput.setText(String.valueOf(Prefs.getTorrPort(this)));
        box.addView(makeDialogLabel("Порт встроенного TorrServer"));
        box.addView(torrInput);

        RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(LinearLayout.VERTICAL);
        RadioButton rbMkv = new RadioButton(this);
        rbMkv.setText("MKV + перемотка (быстрый, рекомендуется)");
        RadioButton rbMkvFf = new RadioButton(this);
        rbMkvFf.setText("MKV (FFmpeg ремукс, запасной)");
        RadioButton rbMp4 = new RadioButton(this);
        rbMp4.setText("MP4 (FFmpeg ремукс)");
        rg.addView(rbMkv);
        rg.addView(rbMkvFf);
        rg.addView(rbMp4);
        String curFmt = Prefs.getFormat(this);
        if ("mp4".equals(curFmt)) rbMp4.setChecked(true);
        else if ("mkv_ffmpeg".equals(curFmt)) rbMkvFf.setChecked(true);
        else rbMkv.setChecked(true);
        box.addView(makeDialogLabel("Режим обработки видео"));
        box.addView(rg);

        CheckBox cbSubs = new CheckBox(this);
        cbSubs.setText("Убирать встроенные субтитры (фикс VIDAA)");
        cbSubs.setChecked(Prefs.isStripSubs(this));
        box.addView(cbSubs);

        CheckBox cbBoot = new CheckBox(this);
        cbBoot.setText("Автозапуск при включении приставки");
        cbBoot.setChecked(Prefs.isAutoStart(this));
        box.addView(cbBoot);

        new AlertDialog.Builder(this)
                .setTitle("Настройки сервера")
                .setView(box)
                .setPositiveButton("Сохранить", (d, w) -> {
                    int pp = parsePort(proxyInput.getText().toString(), 8091);
                    int tp = parsePort(torrInput.getText().toString(), 8090);
                    String fmt = rbMp4.isChecked() ? "mp4" : (rbMkvFf.isChecked() ? "mkv_ffmpeg" : "mkv");
                    Prefs.save(this, pp, tp, fmt, cbSubs.isChecked(), cbBoot.isChecked());
                    startSvc();
                    Toast.makeText(this, "Сохранено, сервер перезапущен", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private LinearLayout makeGlassCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(22), dp(18), dp(22), dp(18));
        card.setBackground(makePillBg("#A00B1220", "#2EFFFFFF", 20));
        return card;
    }

    private TextView addMetricTile(LinearLayout parent, String label, String initialVal, boolean isLast) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(12), dp(10), dp(12), dp(10));
        tile.setBackground(makePillBg("#551E293B", "#22FFFFFF", 14));

        TextView lbl = makeText(label, 10, Color.parseColor("#94A3B8"), fontSemiBold);
        lbl.setLetterSpacing(0.1f);
        tile.addView(lbl);

        TextView val = makeText(initialVal, 14, Color.WHITE, fontSemiBold);
        val.setSingleLine(true);
        val.setPadding(0, dp(4), 0, 0);
        tile.addView(val);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (!isLast) lp.rightMargin = dp(8);
        parent.addView(tile, lp);
        return val;
    }

    private Button makeGlassButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(Color.WHITE);
        b.setTypeface(fontSemiBold);
        b.setFocusable(true);
        b.setPadding(dp(20), dp(10), dp(20), dp(10));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_focused}, makePillBg("#5538BDF8", "#FF38BDF8", 24));
        sld.addState(new int[]{android.R.attr.state_pressed}, makePillBg("#7738BDF8", "#FF38BDF8", 24));
        sld.addState(new int[]{}, makePillBg("#880F172A", "#33FFFFFF", 24));
        b.setBackground(sld);
        return b;
    }

    private Button makeAccentButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(Color.parseColor("#FEF3C7"));
        b.setTypeface(fontSemiBold);
        b.setFocusable(true);
        b.setPadding(dp(18), dp(10), dp(18), dp(10));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_focused}, makePillBg("#99F59E0B", "#FFFBBF24", 24));
        sld.addState(new int[]{android.R.attr.state_pressed}, makePillBg("#CCF59E0B", "#FFFBBF24", 24));
        sld.addState(new int[]{}, makePillBg("#44F59E0B", "#AAFB923C", 24));
        b.setBackground(sld);
        return b;
    }

    private void addBottomButton(LinearLayout bar, Button btn) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(12);
        bar.addView(btn, lp);
    }

    private GradientDrawable makePillBg(String fillHex, String strokeHex, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setStroke(dp(1), Color.parseColor(strokeHex));
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private TextView makeText(String text, int sp, int color, Typeface tf) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        if (tf != null) tv.setTypeface(tf);
        return tv;
    }

    private TextView makeDialogLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setPadding(0, dp(8), 0, dp(2));
        return tv;
    }

    private long getRamFreeMb() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.availMem / 1048576L;
    }

    private String getNetSummary() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return "Сеть ?";
        Network net = cm.getActiveNetwork();
        if (net == null) return "Нет сети";
        NetworkCapabilities nc = cm.getNetworkCapabilities(net);
        if (nc == null) return "Нет сети";
        if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
        if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
        return "Сеть";
    }

    private void startSvc() {
        Intent i = new Intent(this, ServerService.class).setAction(ServerService.ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
        else startService(i);
    }

    private void stopSvc() {
        startService(new Intent(this, ServerService.class).setAction(ServerService.ACTION_STOP));
    }

    private static String httpGet(String urlStr) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(urlStr).openConnection();
            c.setConnectTimeout(1500);
            c.setReadTimeout(1500);
            if (c.getResponseCode() != 200) return null;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                return sb.toString();
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String httpPost(String urlStr, String body) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(urlStr).openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(1500);
            c.setReadTimeout(2000);
            c.setRequestProperty("Content-Type", "application/json");
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
            if (c.getResponseCode() != 200) return null;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                return sb.toString();
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static int parsePort(String s, int def) {
        try {
            int p = Integer.parseInt(s.trim());
            return (p >= 1024 && p <= 65535) ? p : def;
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
