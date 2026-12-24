package com.vidaadv.server;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.io.File;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Enumeration;
import java.util.Locale;

public class ServerService extends Service {
    public static final String ACTION_START = "com.vidaadv.server.START";
    public static final String ACTION_STOP = "com.vidaadv.server.STOP";
    public static final String ACTION_STATE = "com.vidaadv.server.STATE";
    private static final String CHANNEL_ID = "vidaa_dv_channel";

    private static volatile boolean running = false;
    private static final ArrayDeque<String> LOGS = new ArrayDeque<>();

    private Process torrProcess;
    private DvProxyServer proxyServer;
    private PowerManager.WakeLock wakeLock;

    public static boolean isRunning() {
        return running;
    }

    public static synchronized String getLogsText() {
        StringBuilder sb = new StringBuilder();
        for (String line : LOGS) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private void addLog(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        synchronized (LOGS) {
            LOGS.addLast("[" + ts + "] " + msg);
            while (LOGS.size() > 35) LOGS.removeFirst();
        }
        sendBroadcast(new Intent(ACTION_STATE).setPackage(getPackageName()));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            stopServer();
            stopSelf();
            return START_NOT_STICKY;
        }
        startServer();
        return START_STICKY;
    }

    private void startServer() {
        stopServer();
        int proxyPort = Prefs.getProxyPort(this);
        int torrPort = Prefs.getTorrPort(this);
        String format = Prefs.getFormat(this);
        boolean stripSubs = Prefs.isStripSubs(this);

        createNotificationChannel();
        String url = "http://" + getLocalIp() + ":" + proxyPort;
        startForeground(1, buildNotification("Работает: " + url));

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VidaaDvServer::WakeLock");
            wakeLock.acquire();
        }

        File nativeDir = new File(getApplicationInfo().nativeLibraryDir);
        File torrBin = new File(nativeDir, "libtorrserver.so");
        File torrData = new File(getFilesDir(), "torrserver");
        torrData.mkdirs();

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    torrBin.getAbsolutePath(),
                    "-p", String.valueOf(torrPort),
                    "-d", torrData.getAbsolutePath()
            );
            pb.environment().put("LD_LIBRARY_PATH", nativeDir.getAbsolutePath());
            pb.redirectErrorStream(true);
            torrProcess = pb.start();
            addLog("TorrServer started on :" + torrPort);
        } catch (IOException e) {
            addLog("TorrServer start error: " + e.getMessage());
        }

        try {
            proxyServer = new DvProxyServer(proxyPort, torrPort, format, stripSubs, nativeDir, this::addLog);
            proxyServer.start();
            running = true;
            addLog("Ready -> " + url);
        } catch (IOException e) {
            addLog("Proxy error: " + e.getMessage());
            running = false;
        }
        sendBroadcast(new Intent(ACTION_STATE).setPackage(getPackageName()));
    }

    private void stopServer() {
        running = false;
        if (proxyServer != null) {
            proxyServer.stop();
            proxyServer = null;
        }
        if (torrProcess != null) {
            torrProcess.destroyForcibly();
            torrProcess = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            wakeLock = null;
        }
        sendBroadcast(new Intent(ACTION_STATE).setPackage(getPackageName()));
    }

    @Override
    public void onDestroy() {
        stopServer();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "VIDAA DV Server", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return b.setContentTitle("VIDAA DV Server")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    public static String getLocalIp() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (ip != null && (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172."))) {
                            return ip;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }
}
