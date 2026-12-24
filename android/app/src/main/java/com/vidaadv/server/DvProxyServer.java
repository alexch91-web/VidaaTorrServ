package com.vidaadv.server;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.SequenceInputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DvProxyServer {
    public interface Logger {
        void log(String msg);
    }

    private final int proxyPort;
    private final int torrPort;
    private final String format;
    private final boolean stripSubs;
    private final File nativeLibDir;
    private final Logger logger;

    private volatile boolean running;
    private ServerSocket serverSocket;
    private ExecutorService pool;
    private final ConcurrentHashMap<String, boolean[]> subTracksCache = new ConcurrentHashMap<>();

    public DvProxyServer(int proxyPort, int torrPort, String format, boolean stripSubs, File nativeLibDir, Logger logger) {
        this.proxyPort = proxyPort;
        this.torrPort = torrPort;
        if ("mp4".equalsIgnoreCase(format)) this.format = "mp4";
        else if ("mkv_ffmpeg".equalsIgnoreCase(format)) this.format = "mkv_ffmpeg";
        else this.format = "mkv";
        this.stripSubs = stripSubs;
        this.nativeLibDir = nativeLibDir;
        this.logger = logger;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress("0.0.0.0", proxyPort));
        running = true;
        pool = Executors.newCachedThreadPool();
        pool.execute(() -> {
            logger.log("Proxy started on :" + proxyPort + " -> :" + torrPort + " [" + format + ", subs=" + (!stripSubs) + "]");
            while (running) {
                try {
                    Socket client = serverSocket.accept();
                    pool.execute(() -> handleClient(client));
                } catch (IOException e) {
                    if (running) logger.log("Accept error: " + e.getMessage());
                }
            }
        });
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {
        }
        if (pool != null) pool.shutdownNow();
    }

    static boolean isVideoStream(String rawTarget) {
        int qIdx = rawTarget.indexOf('?');
        String path = qIdx >= 0 ? rawTarget.substring(0, qIdx) : rawTarget;
        String query = qIdx >= 0 ? rawTarget.substring(qIdx + 1) : "";
        if (path.startsWith("/play/")) return true;
        if (path.equals("/stream") || path.startsWith("/stream/")) {
            boolean hasStat = hasQueryParam(query, "stat");
            boolean hasM3u = hasQueryParam(query, "m3u");
            if (hasStat || hasM3u) return false;
            return hasQueryParam(query, "play") || hasQueryParam(query, "index");
        }
        return false;
    }

    private static boolean hasQueryParam(String query, String key) {
        if (query.isEmpty()) return false;
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            String k = eq >= 0 ? part.substring(0, eq) : part;
            if (k.equals(key)) return true;
        }
        return false;
    }

    private void handleClient(Socket client) {
        try (Socket c = client) {
            c.setSoTimeout(30000);
            BufferedInputStream in = new BufferedInputStream(c.getInputStream());
            OutputStream out = c.getOutputStream();

            String requestLine = readLine(in);
            if (requestLine == null || requestLine.isEmpty()) return;

            String[] parts = requestLine.split(" ");
            if (parts.length < 3) return;
            String method = parts[0];
            String target = parts[1];

            List<String> headers = new ArrayList<>();
            long contentLength = 0;
            String rangeHeader = null;
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                headers.add(line);
                int colon = line.indexOf(':');
                if (colon > 0) {
                    String name = line.substring(0, colon).trim().toLowerCase(Locale.US);
                    if ("content-length".equals(name)) {
                        try {
                            contentLength = Long.parseLong(line.substring(colon + 1).trim());
                        } catch (NumberFormatException ignored) {
                        }
                    } else if ("range".equals(name)) {
                        rangeHeader = line.substring(colon + 1).trim().toLowerCase(Locale.US);
                    }
                }
            }

            if ("OPTIONS".equalsIgnoreCase(method)) {
                String resp = "HTTP/1.1 204 No Content\r\n"
                        + "Access-Control-Allow-Origin: *\r\n"
                        + "Access-Control-Allow-Methods: GET, POST, HEAD, OPTIONS\r\n"
                        + "Access-Control-Allow-Headers: *\r\n"
                        + "Connection: close\r\n\r\n";
                out.write(resp.getBytes(StandardCharsets.US_ASCII));
                out.flush();
                return;
            }

            if (stripSubs && ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)) && isVideoStream(target)) {
                c.setSoTimeout(0);
                if ("mkv".equals(format)) {
                    // Zero-copy MKV patch: strips sub tracks in header + wipes sub blocks in Clusters while preserving HTTP Range seeking
                    boolean fromZero = "GET".equalsIgnoreCase(method)
                            && (rangeHeader == null || rangeHeader.startsWith("bytes=0-"));
                    if (fromZero) {
                        proxyPatchMkv(target, requestLine, headers, out, true);
                    } else if ("GET".equalsIgnoreCase(method) && subTracksCache.containsKey(target)) {
                        proxyPatchMkv(target, requestLine, headers, out, false);
                    } else {
                        proxyPass(requestLine, headers, contentLength, in, out);
                    }
                } else {
                    remuxStream(method, target, out);
                }
                return;
            }

            proxyPass(requestLine, headers, contentLength, in, out);
        } catch (IOException ignored) {
        }
    }

    private void proxyPass(String requestLine, List<String> headers, long contentLength, InputStream clientIn, OutputStream clientOut) throws IOException {
        try (Socket up = new Socket()) {
            up.connect(new InetSocketAddress("127.0.0.1", torrPort), 5000);
            OutputStream upOut = up.getOutputStream();
            StringBuilder sb = new StringBuilder();
            sb.append(requestLine).append("\r\n");
            for (String h : headers) {
                String low = h.toLowerCase(Locale.US);
                if (low.startsWith("host:") || low.startsWith("connection:")) continue;
                sb.append(h).append("\r\n");
            }
            sb.append("Host: 127.0.0.1:").append(torrPort).append("\r\n");
            sb.append("Connection: close\r\n\r\n");
            upOut.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));

            if (contentLength > 0) {
                byte[] buf = new byte[8192];
                long rem = contentLength;
                while (rem > 0) {
                    int n = clientIn.read(buf, 0, (int) Math.min(buf.length, rem));
                    if (n < 0) break;
                    upOut.write(buf, 0, n);
                    rem -= n;
                }
            }
            upOut.flush();

            InputStream upIn = up.getInputStream();
            byte[] buf = new byte[32768];
            int n;
            while ((n = upIn.read(buf)) >= 0) {
                clientOut.write(buf, 0, n);
            }
            clientOut.flush();
        }
    }

    private void proxyPatchMkv(String target, String requestLine, List<String> headers, OutputStream rawClientOut, boolean patchHeader) throws IOException {
        try (Socket up = new Socket()) {
            up.connect(new InetSocketAddress("127.0.0.1", torrPort), 5000);
            OutputStream upOut = up.getOutputStream();
            StringBuilder sb = new StringBuilder();
            sb.append(requestLine).append("\r\n");
            for (String h : headers) {
                String low = h.toLowerCase(Locale.US);
                if (low.startsWith("host:") || low.startsWith("connection:")) continue;
                sb.append(h).append("\r\n");
            }
            sb.append("Host: 127.0.0.1:").append(torrPort).append("\r\n");
            sb.append("Connection: close\r\n\r\n");
            upOut.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
            upOut.flush();

            BufferedInputStream upIn = new BufferedInputStream(up.getInputStream(), 65536);
            String statusLine = readLine(upIn);
            if (statusLine == null) return;

            StringBuilder respHdr = new StringBuilder();
            respHdr.append(statusLine).append("\r\n");
            long respLen = -1;
            boolean isChunked = false;
            String hLine;
            while ((hLine = readLine(upIn)) != null && !hLine.isEmpty()) {
                respHdr.append(hLine).append("\r\n");
                String low = hLine.toLowerCase(Locale.US);
                if (low.startsWith("content-length:")) {
                    try {
                        respLen = Long.parseLong(hLine.substring(15).trim());
                    } catch (NumberFormatException ignored) {
                    }
                } else if (low.startsWith("transfer-encoding:") && low.contains("chunked")) {
                    isChunked = true;
                }
            }
            respHdr.append("\r\n");

            BufferedOutputStream clientOut = new BufferedOutputStream(rawClientOut, 65536);
            clientOut.write(respHdr.toString().getBytes(StandardCharsets.ISO_8859_1));

            boolean[] subTracks = subTracksCache.get(target);
            InputStream bodyIn = upIn;

            if (!isChunked && patchHeader) {
                int maxBuf = 262144; // 256 KB covers MKV EBML Tracks header
                if (respLen >= 0 && respLen < maxBuf) maxBuf = (int) respLen;
                byte[] head = new byte[maxBuf];
                int filled = 0;
                while (filled < maxBuf) {
                    int n = upIn.read(head, filled, maxBuf - filled);
                    if (n < 0) break;
                    filled += n;
                }
                boolean[] detected = patchMkvTracks(head, filled);
                if (detected != null) {
                    if (subTracksCache.size() > 64) subTracksCache.clear();
                    subTracksCache.put(target, detected);
                    subTracks = detected;
                    int count = 0;
                    for (boolean b : detected) if (b) count++;
                    logger.log("MKV patch: stripped " + count + " sub track(s) + live Cluster wipe");
                }
                bodyIn = new BufferedInputStream(
                        new SequenceInputStream(new ByteArrayInputStream(head, 0, filled), upIn), 65536);
            }

            if (!isChunked && subTracks != null) {
                streamWipeSubClusters(bodyIn, clientOut, subTracks);
            } else {
                byte[] buf = new byte[65536];
                int n;
                while ((n = bodyIn.read(buf)) >= 0) {
                    clientOut.write(buf, 0, n);
                }
            }
            clientOut.flush();
        }
    }

    // Replaces subtitle TrackEntry elements (TrackType=0x11) with Void (0xEC) of identical byte length and returns subtitle TrackNumbers
    static boolean[] patchMkvTracks(byte[] buf, int len) {
        boolean[] subTracks = null;
        for (int i = 0; i < len - 8; i++) {
            if ((buf[i] & 0xFF) == 0x16 && (buf[i + 1] & 0xFF) == 0x54
                    && (buf[i + 2] & 0xFF) == 0xAE && (buf[i + 3] & 0xFF) == 0x6B) {
                long[] sz = readVint(buf, i + 4, len, false);
                if (sz == null || sz[0] < 8 || i + 4 + sz[1] + sz[0] > len) continue;
                int p = i + 4 + (int) sz[1];
                int end = p + (int) sz[0];
                int first = buf[p] & 0xFF;
                if (first != 0xAE && first != 0xEC && first != 0xBF) continue;

                int crcPos = -1, crcDataStart = -1, crcEnd = -1;
                while (p < end) {
                    long[] id = readVint(buf, p, end, true);
                    if (id == null) break;
                    long[] esz = readVint(buf, p + (int) id[1], end, false);
                    if (esz == null) break;
                    int dataStart = p + (int) id[1] + (int) esz[1];
                    int next = dataStart + (int) esz[0];
                    if (next > end || next <= p) break;

                    if (id[0] == 0xBF) {
                        crcPos = p;
                        crcDataStart = dataStart;
                        crcEnd = next;
                    } else if (id[0] == 0xAE) {
                        int q = dataStart;
                        boolean isSub = false;
                        int trackNum = -1;
                        while (q < next) {
                            long[] cid = readVint(buf, q, next, true);
                            if (cid == null) break;
                            long[] csz = readVint(buf, q + (int) cid[1], next, false);
                            if (csz == null) break;
                            int cdata = q + (int) cid[1] + (int) csz[1];
                            int cnext = cdata + (int) csz[0];
                            if (cnext > next || cnext <= q) break;
                            if (cid[0] == 0xD7 && csz[0] >= 1 && csz[0] <= 4) {
                                int v = 0;
                                for (int k = cdata; k < cnext; k++) v = (v << 8) | (buf[k] & 0xFF);
                                trackNum = v;
                            } else if (cid[0] == 0x83 && csz[0] == 1 && (buf[cdata] & 0xFF) == 0x11) {
                                isSub = true;
                            }
                            q = cnext;
                        }
                        if (isSub) {
                            buf[p] = (byte) 0xEC; // Void of identical byte length
                            for (int k = dataStart; k < next; k++) buf[k] = 0;
                            if (trackNum >= 0 && trackNum < 256) {
                                if (subTracks == null) subTracks = new boolean[256];
                                subTracks[trackNum] = true;
                            }
                        }
                    }
                    p = next;
                }
                if (subTracks != null) {
                    if (crcPos >= 0) {
                        buf[crcPos] = (byte) 0xEC;
                        for (int k = crcDataStart; k < crcEnd; k++) buf[k] = 0;
                    }
                    break;
                }
            }
        }
        return subTracks;
    }

    private static final byte[] CLUSTER_ID = {0x1F, 0x43, (byte) 0xB6, 0x75};
    private static final byte[] ZERO_BUF = new byte[8192];

    // Streams MKV bytes in O(1) RAM, replacing subtitle SimpleBlock/BlockGroup and Cluster CRC-32 with equal-length Void (0xEC)
    static void streamWipeSubClusters(InputStream rawIn, OutputStream out, boolean[] subTracks) throws IOException {
        BufferedInputStream in = (rawIn instanceof BufferedInputStream)
                ? (BufferedInputStream) rawIn : new BufferedInputStream(rawIn, 65536);
        byte[] idRaw = new byte[8];
        byte[] szRaw = new byte[8];
        byte[] tRaw = new byte[8];
        byte[] peekBuf = new byte[128];
        byte[] copyBuf = new byte[32768];
        long[] vint = new long[2];
        int match = 0;

        while (true) {
            int b = in.read();
            if (b < 0) {
                if (match > 0) out.write(CLUSTER_ID, 0, match);
                return;
            }
            if (b == (CLUSTER_ID[match] & 0xFF)) {
                match++;
                if (match < 4) continue;
                match = 0;
                out.write(CLUSTER_ID, 0, 4);

                int szLen = readVintFromStream(in, szRaw, vint, false);
                if (szLen > 0) out.write(szRaw, 0, szLen);
                if (vint[0] == -2) return; // EOF
                if (vint[0] < 0) continue;
                long clusterRem = (vint[1] == 1) ? Long.MAX_VALUE : vint[0];

                in.mark(1);
                int first = in.read();
                if (first < 0) return;
                in.reset();
                if (!isClusterChildFirstByte(first)) continue;

                // Inside Cluster
                while (clusterRem > 0) {
                    int idLen = readVintFromStream(in, idRaw, vint, true);
                    if (vint[0] == -2) {
                        if (idLen > 0) out.write(idRaw, 0, idLen);
                        return;
                    }
                    if (vint[0] < 0) {
                        out.write(idRaw, 0, idLen);
                        break;
                    }
                    long elId = vint[0];

                    if (clusterRem == Long.MAX_VALUE) {
                        if (elId == 0x1F43B675L) {
                            out.write(idRaw, 0, idLen);
                            int nszLen = readVintFromStream(in, szRaw, vint, false);
                            if (nszLen > 0) out.write(szRaw, 0, nszLen);
                            if (vint[0] == -2) return;
                            if (vint[0] < 0) break;
                            clusterRem = (vint[1] == 1) ? Long.MAX_VALUE : vint[0];
                            continue;
                        }
                        if (idLen == 4 && (idRaw[0] & 0xF0) == 0x10) {
                            out.write(idRaw, 0, idLen);
                            break;
                        }
                    }

                    int elSzLen = readVintFromStream(in, szRaw, vint, false);
                    if (vint[0] == -2) {
                        out.write(idRaw, 0, idLen);
                        if (elSzLen > 0) out.write(szRaw, 0, elSzLen);
                        return;
                    }
                    if (vint[0] < 0 || vint[1] == 1) {
                        out.write(idRaw, 0, idLen);
                        if (elSzLen > 0) out.write(szRaw, 0, elSzLen);
                        break;
                    }
                    long elSize = vint[0];
                    if (clusterRem != Long.MAX_VALUE) {
                        if (idLen + elSzLen + elSize > clusterRem) {
                            out.write(idRaw, 0, idLen);
                            out.write(szRaw, 0, elSzLen);
                            break;
                        }
                        clusterRem -= (idLen + elSzLen + elSize);
                    }

                    if (elId == 0xBFL) {
                        // Replace Cluster CRC-32 with Void so wiping sub blocks never causes CRC mismatch
                        out.write(0xEC);
                        out.write(szRaw, 0, elSzLen);
                        long skipped = skipBytes(in, elSize);
                        writeZeros(out, skipped);
                        if (skipped < elSize) return;
                    } else if (elId == 0xA3L) {
                        int tLen = readVintFromStream(in, tRaw, vint, false);
                        if (vint[0] == -2) {
                            out.write(idRaw, 0, idLen);
                            out.write(szRaw, 0, elSzLen);
                            if (tLen > 0) out.write(tRaw, 0, tLen);
                            return;
                        }
                        long rem = elSize - tLen;
                        int tNum = (int) vint[0];
                        if (vint[0] >= 0 && rem >= 0 && tNum < subTracks.length && subTracks[tNum]) {
                            out.write(0xEC);
                            out.write(szRaw, 0, elSzLen);
                            long skipped = skipBytes(in, rem);
                            writeZeros(out, tLen + skipped);
                            if (skipped < rem) return;
                        } else {
                            out.write(idRaw, 0, idLen);
                            out.write(szRaw, 0, elSzLen);
                            out.write(tRaw, 0, tLen);
                            if (rem > 0 && copyBytes(in, out, rem, copyBuf) < rem) return;
                        }
                    } else if (elId == 0xA0L) {
                        int wantPeek = (int) Math.min(elSize, peekBuf.length);
                        int gotPeek = readUpTo(in, peekBuf, wantPeek);
                        boolean isSub = isSubBlockGroup(peekBuf, gotPeek, subTracks);
                        long rem = elSize - gotPeek;
                        if (isSub) {
                            out.write(0xEC);
                            out.write(szRaw, 0, elSzLen);
                            long skipped = skipBytes(in, rem);
                            writeZeros(out, gotPeek + skipped);
                            if (skipped < rem) return;
                        } else {
                            out.write(idRaw, 0, idLen);
                            out.write(szRaw, 0, elSzLen);
                            if (gotPeek > 0) out.write(peekBuf, 0, gotPeek);
                            if (rem > 0 && copyBytes(in, out, rem, copyBuf) < rem) return;
                        }
                    } else {
                        out.write(idRaw, 0, idLen);
                        out.write(szRaw, 0, elSzLen);
                        if (elSize > 0 && copyBytes(in, out, elSize, copyBuf) < elSize) return;
                    }
                }
            } else {
                if (match > 0) {
                    out.write(CLUSTER_ID, 0, match);
                    match = (b == 0x1F) ? 1 : 0;
                    if (match == 0) out.write(b);
                } else {
                    out.write(b);
                }
            }
        }
    }

    private static boolean isClusterChildFirstByte(int b) {
        return b == 0xBF || b == 0xE7 || b == 0xA7 || b == 0xAB
                || b == 0x58 || b == 0xA3 || b == 0xA0 || b == 0xEC;
    }

    private static boolean isSubBlockGroup(byte[] buf, int len, boolean[] subTracks) {
        int q = 0;
        while (q < len) {
            long[] cid = readVint(buf, q, len, true);
            if (cid == null) return false;
            long[] csz = readVint(buf, q + (int) cid[1], len, false);
            if (csz == null) return false;
            int cdata = q + (int) cid[1] + (int) csz[1];
            if (cid[0] == 0xA1L) {
                long[] tn = readVint(buf, cdata, len, false);
                if (tn == null) return false;
                int tNum = (int) tn[0];
                return tNum >= 0 && tNum < subTracks.length && subTracks[tNum];
            }
            long next = cdata + csz[0];
            if (next <= q || next > len) return false;
            q = (int) next;
        }
        return false;
    }

    // Returns raw byte count read; outVal[0] = value (-1 invalid, -2 EOF), outVal[1] = 1 if unknown-size VINT
    private static int readVintFromStream(InputStream in, byte[] raw, long[] outVal, boolean keepMarker) throws IOException {
        int first = in.read();
        if (first < 0) {
            outVal[0] = -2;
            outVal[1] = 0;
            return 0;
        }
        raw[0] = (byte) first;
        if (first == 0) {
            outVal[0] = -1;
            outVal[1] = 0;
            return 1;
        }
        int vlen = 1;
        int mask = 0x80;
        while ((first & mask) == 0 && vlen <= 8) {
            mask >>= 1;
            vlen++;
        }
        if (vlen > 8) {
            outVal[0] = -1;
            outVal[1] = 0;
            return 1;
        }
        long val = keepMarker ? first : (first & (mask - 1));
        for (int i = 1; i < vlen; i++) {
            int next = in.read();
            if (next < 0) {
                outVal[0] = -2;
                outVal[1] = 0;
                return i;
            }
            raw[i] = (byte) next;
            val = (val << 8) | next;
        }
        outVal[0] = val;
        outVal[1] = (!keepMarker && val == ((1L << (7 * vlen)) - 1)) ? 1 : 0;
        return vlen;
    }

    private static int readUpTo(InputStream in, byte[] buf, int len) throws IOException {
        int got = 0;
        while (got < len) {
            int n = in.read(buf, got, len - got);
            if (n < 0) break;
            got += n;
        }
        return got;
    }

    private static long copyBytes(InputStream in, OutputStream out, long len, byte[] buf) throws IOException {
        long copied = 0;
        while (copied < len) {
            int toRead = (int) Math.min(buf.length, len - copied);
            int n = in.read(buf, 0, toRead);
            if (n < 0) break;
            out.write(buf, 0, n);
            copied += n;
        }
        return copied;
    }

    private static long skipBytes(InputStream in, long len) throws IOException {
        long skipped = 0;
        byte[] tmp = null;
        while (skipped < len) {
            long n = in.skip(len - skipped);
            if (n > 0) {
                skipped += n;
            } else {
                if (tmp == null) tmp = new byte[4096];
                int r = in.read(tmp, 0, (int) Math.min(tmp.length, len - skipped));
                if (r < 0) break;
                skipped += r;
            }
        }
        return skipped;
    }

    private static void writeZeros(OutputStream out, long len) throws IOException {
        long rem = len;
        while (rem > 0) {
            int chunk = (int) Math.min(ZERO_BUF.length, rem);
            out.write(ZERO_BUF, 0, chunk);
            rem -= chunk;
        }
    }

    private static long[] readVint(byte[] buf, int pos, int limit, boolean keepMarker) {
        if (pos >= limit) return null;
        int first = buf[pos] & 0xFF;
        if (first == 0) return null;
        int vlen = 1;
        int mask = 0x80;
        while ((first & mask) == 0 && vlen <= 8) {
            mask >>= 1;
            vlen++;
        }
        if (vlen > 8 || pos + vlen > limit) return null;
        long val = keepMarker ? first : (first & (mask - 1));
        for (int i = 1; i < vlen; i++) {
            val = (val << 8) | (buf[pos + i] & 0xFF);
        }
        return new long[]{val, vlen};
    }

    // shortcut: piped remux has no HTTP Range seeking; used only for mp4 / mkv_ffmpeg fallback modes
    private void remuxStream(String method, String target, OutputStream clientOut) throws IOException {
        String contentType = "mp4".equals(format) ? "video/mp4" : "video/x-matroska";
        if ("HEAD".equalsIgnoreCase(method)) {
            String resp = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: " + contentType + "\r\n"
                    + "Access-Control-Allow-Origin: *\r\n"
                    + "Cache-Control: no-store\r\n"
                    + "Connection: close\r\n\r\n";
            clientOut.write(resp.getBytes(StandardCharsets.US_ASCII));
            clientOut.flush();
            return;
        }

        File ffmpeg = new File(nativeLibDir, "libffmpeg.so");
        String upstreamUrl = "http://127.0.0.1:" + torrPort + target;
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpeg.getAbsolutePath());
        cmd.add("-hide_banner");
        cmd.add("-loglevel");
        cmd.add("error");
        cmd.add("-i");
        cmd.add(upstreamUrl);
        cmd.add("-map");
        cmd.add("0:v:0");
        cmd.add("-map");
        cmd.add("0:a?");
        cmd.add("-sn");
        cmd.add("-dn");
        cmd.add("-map_chapters");
        cmd.add("-1");
        cmd.add("-c:v");
        cmd.add("copy");
        cmd.add("-c:a");
        cmd.add("copy");
        if ("mp4".equals(format)) {
            cmd.add("-strict");
            cmd.add("unofficial");
            cmd.add("-movflags");
            cmd.add("frag_keyframe+delay_moov+default_base_moof");
            cmd.add("-f");
            cmd.add("mp4");
        } else {
            cmd.add("-f");
            cmd.add("matroska");
        }
        cmd.add("pipe:1");

        logger.log("REMUX [" + format + "] " + target);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.environment().put("LD_LIBRARY_PATH", nativeLibDir.getAbsolutePath());
        Process proc = pb.start();

        ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
        Thread errReader = new Thread(() -> {
            try (InputStream es = proc.getErrorStream()) {
                byte[] b = new byte[1024];
                int r;
                while ((r = es.read(b)) >= 0) {
                    if (errBuf.size() < 2048) errBuf.write(b, 0, r);
                }
            } catch (IOException ignored) {
            }
        });
        errReader.start();

        boolean headerSent = false;
        long bytesSent = 0;
        try (InputStream ffOut = proc.getInputStream()) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = ffOut.read(buf)) >= 0) {
                if (n == 0) continue;
                if (!headerSent) {
                    headerSent = true;
                    String hdr = "HTTP/1.1 200 OK\r\n"
                            + "Content-Type: " + contentType + "\r\n"
                            + "Transfer-Encoding: chunked\r\n"
                            + "Access-Control-Allow-Origin: *\r\n"
                            + "Cache-Control: no-store\r\n"
                            + "Connection: close\r\n\r\n";
                    clientOut.write(hdr.getBytes(StandardCharsets.US_ASCII));
                }
                clientOut.write((Integer.toHexString(n) + "\r\n").getBytes(StandardCharsets.US_ASCII));
                clientOut.write(buf, 0, n);
                clientOut.write("\r\n".getBytes(StandardCharsets.US_ASCII));
                clientOut.flush();
                bytesSent += n;
            }
            if (headerSent) {
                clientOut.write("0\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                clientOut.flush();
            } else {
                String err = errBuf.toString("UTF-8").trim();
                logger.log("FFmpeg failed: " + err);
                String resp = "HTTP/1.1 502 Bad Gateway\r\nContent-Type: text/plain\r\nConnection: close\r\n\r\n" + err;
                clientOut.write(resp.getBytes(StandardCharsets.UTF_8));
                clientOut.flush();
            }
        } catch (IOException e) {
            logger.log("Stream closed (" + (bytesSent / 1048576) + " MB sent)");
        } finally {
            proc.destroyForcibly();
        }
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') break;
            if (b != '\r') baos.write(b);
            if (baos.size() > 8192) throw new IOException("Header line too long");
        }
        if (b == -1 && baos.size() == 0) return null;
        return baos.toString("ISO_8859_1");
    }
}
