#!/usr/bin/env node
'use strict';

const http = require('http');
const https = require('https');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { spawn, execFileSync } = require('child_process');
const { Transform } = require('stream');

const APP_VERSION = '1.6.1';
const DONATE_URL_RU = 'https://pay.cloudtips.ru/p/3871681d';
const DONATE_URL_INTL = 'https://boosty.to/alexch911/donate';
const APP_DIR = __dirname;
const DATA_DIR = process.platform === 'win32'
  ? path.join(process.env.LOCALAPPDATA || os.homedir(), 'VIDAA-DV-Server')
  : path.join(os.homedir(), '.local', 'share', 'vidaa-dv-server');
const BIN_DIR = path.join(DATA_DIR, 'bin');
const TORR_DATA_DIR = path.join(DATA_DIR, 'torrserver');
const CONFIG_PATH = path.join(DATA_DIR, 'config.json');

fs.mkdirSync(BIN_DIR, { recursive: true });
fs.mkdirSync(TORR_DATA_DIR, { recursive: true });

// --- Config ---
function loadConfig() {
  const def = { proxyPort: 8091, torrPort: 8090, stripSubs: true };
  try {
    return Object.assign(def, JSON.parse(fs.readFileSync(CONFIG_PATH, 'utf8')));
  } catch {
    return def;
  }
}

function saveConfig(cfg) {
  fs.writeFileSync(CONFIG_PATH, JSON.stringify({
    proxyPort: cfg.proxyPort,
    torrPort: cfg.torrPort,
    stripSubs: !!cfg.stripSubs,
  }, null, 2));
}

// --- OS Autostart & Shortcuts ---
function getWinStartupLnk() {
  return path.join(process.env.APPDATA || '', 'Microsoft', 'Windows', 'Start Menu', 'Programs', 'Startup', 'VIDAA DV Server.lnk');
}

function getLinuxDesktopAutostart() {
  return path.join(os.homedir(), '.config', 'autostart', 'vidaa-dv-server.desktop');
}

function getLinuxSystemdUnit() {
  return process.getuid && process.getuid() === 0
    ? '/etc/systemd/system/vidaa-dv-server.service'
    : path.join(os.homedir(), '.config', 'systemd', 'user', 'vidaa-dv-server.service');
}

function isHeadlessLinux() {
  return process.platform === 'linux' && !process.env.DISPLAY && !process.env.WAYLAND_DISPLAY;
}

function isAutostartEnabled() {
  if (process.platform === 'win32') return fs.existsSync(getWinStartupLnk());
  if (process.platform === 'linux') {
    if (fs.existsSync(getLinuxDesktopAutostart())) return true;
    return fs.existsSync(getLinuxSystemdUnit());
  }
  return false;
}

function setAutostart(enable, mode) {
  if (process.platform === 'win32') {
    const lnk = getWinStartupLnk();
    if (!enable) {
      try { fs.unlinkSync(lnk); } catch {}
      return true;
    }
    const vbs = path.join(DATA_DIR, 'launch.vbs');
    const script = path.join(APP_DIR, 'vidaa-dv-server.js');
    fs.writeFileSync(vbs, `Set ws = CreateObject("WScript.Shell")\r\nws.Run """${process.execPath}"" ""${script}"" --bg", 0, False\r\n`, 'ascii');
    const ps = `$ws = New-Object -ComObject WScript.Shell; $s = $ws.CreateShortcut('${lnk.replace(/'/g, "''")}'); $s.TargetPath = 'wscript.exe'; $s.Arguments = '"${vbs}"'; $s.WorkingDirectory = '${APP_DIR.replace(/'/g, "''")}'; $s.Description = 'VIDAA DV Server'; $s.Save()`;
    execFileSync('powershell.exe', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', ps], { stdio: 'ignore' });
    return true;
  }

  if (process.platform === 'linux') {
    const useCli = mode === 'cli' || (mode !== 'gui' && isHeadlessLinux());
    if (useCli) {
      const unitPath = getLinuxSystemdUnit();
      const isRoot = process.getuid && process.getuid() === 0;
      const scArgs = isRoot ? [] : ['--user'];
      if (!enable) {
        try { execFileSync('systemctl', [...scArgs, 'disable', '--now', 'vidaa-dv-server.service'], { stdio: 'ignore' }); } catch {}
        try { fs.unlinkSync(unitPath); } catch {}
        return true;
      }
      fs.mkdirSync(path.dirname(unitPath), { recursive: true });
      const unit = [
        '[Unit]',
        'Description=VIDAA DV Server (TorrServer + Dolby Vision Proxy)',
        'After=network-online.target',
        '',
        '[Service]',
        `ExecStart=${process.execPath} ${path.join(APP_DIR, 'vidaa-dv-server.js')} --cli`,
        'Restart=always',
        'RestartSec=3',
        '',
        '[Install]',
        isRoot ? 'WantedBy=multi-user.target' : 'WantedBy=default.target',
        '',
      ].join('\n');
      fs.writeFileSync(unitPath, unit);
      try {
        execFileSync('systemctl', [...scArgs, 'daemon-reload'], { stdio: 'ignore' });
        execFileSync('systemctl', [...scArgs, 'enable', 'vidaa-dv-server.service'], { stdio: 'ignore' });
      } catch {}
      return true;
    } else {
      const autoFile = getLinuxDesktopAutostart();
      if (!enable) {
        try { fs.unlinkSync(autoFile); } catch {}
        return true;
      }
      fs.mkdirSync(path.dirname(autoFile), { recursive: true });
      const entry = [
        '[Desktop Entry]',
        'Type=Application',
        'Name=VIDAA DV Server',
        'Comment=TorrServer + Dolby Vision Proxy for Hisense VIDAA',
        `Exec=${process.execPath} ${path.join(APP_DIR, 'vidaa-dv-server.js')} --bg`,
        'Terminal=false',
        'X-GNOME-Autostart-enabled=true',
        '',
      ].join('\n');
      fs.writeFileSync(autoFile, entry);
      return true;
    }
  }
  return false;
}

// --- Network helper (prefers real LAN IP over VPN/TUN/WSL virtual adapters) ---
function getLocalIp() {
  const ifaces = os.networkInterfaces();
  const candidates = [];
  for (const [name, list] of Object.entries(ifaces)) {
    if (!list) continue;
    const low = name.toLowerCase();
    const isVirtual = /tun|tap|vpn|wsl|docker|vethernet|virtual|vmware|vbox|tailscale|zerotier|sing|clash|meta|wireguard|wg\d/.test(low);
    for (const info of list) {
      if (info.family !== 'IPv4' || info.internal) continue;
      const ip = info.address;
      if (ip.startsWith('169.254.') || ip.startsWith('198.18.') || ip.startsWith('198.19.')) continue;
      let score = isVirtual ? 10 : 0;
      if (ip.startsWith('192.168.')) score += 1;
      else if (ip.startsWith('10.')) score += 2;
      else if (/^172\.(1[6-9]|2\d|3[01])\./.test(ip)) score += 3;
      else score += 5;
      candidates.push({ ip, score });
    }
  }
  candidates.sort((a, b) => a.score - b.score);
  return candidates.length ? candidates[0].ip : '127.0.0.1';
}

// --- TorrServer binary management ---
function getTorrAssetName() {
  if (process.platform === 'win32') return 'TorrServer-windows-amd64.exe';
  if (process.platform === 'linux') {
    if (process.arch === 'arm64') return 'TorrServer-linux-arm64';
    if (process.arch === 'arm') return 'TorrServer-linux-arm7';
    return 'TorrServer-linux-amd64';
  }
  if (process.platform === 'darwin') {
    return process.arch === 'arm64' ? 'TorrServer-darwin-arm64' : 'TorrServer-darwin-amd64';
  }
  throw new Error('Unsupported platform: ' + process.platform + '/' + process.arch);
}

function getTorrBinPath() {
  return path.join(BIN_DIR, getTorrAssetName());
}

function downloadFile(url, dest) {
  return new Promise((resolve, reject) => {
    const req = https.get(url, { headers: { 'User-Agent': 'VIDAA-DV-Server' } }, (res) => {
      if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
        res.resume();
        return downloadFile(res.headers.location, dest).then(resolve, reject);
      }
      if (res.statusCode !== 200) {
        res.resume();
        return reject(new Error('HTTP ' + res.statusCode + ' downloading ' + url));
      }
      const tmp = dest + '.part';
      const out = fs.createWriteStream(tmp);
      res.pipe(out);
      out.on('finish', () => {
        out.close(() => {
          fs.renameSync(tmp, dest);
          resolve();
        });
      });
      out.on('error', (err) => { try { fs.unlinkSync(tmp); } catch {} reject(err); });
    });
    req.on('error', reject);
  });
}

async function ensureTorrServerBin() {
  const binPath = getTorrBinPath();
  if (fs.existsSync(binPath) && fs.statSync(binPath).size > 1000000) return binPath;
  const asset = getTorrAssetName();
  const url = `https://github.com/YouROK/TorrServer/releases/latest/download/${asset}`;
  console.log(`[TorrServer] Downloading ${asset}...`);
  await downloadFile(url, binPath);
  if (process.platform !== 'win32') fs.chmodSync(binPath, 0o755);
  console.log(`[TorrServer] Ready: ${binPath}`);
  return binPath;
}

// --- Zero-Copy MKV Header Patch + Streaming Cluster Subtitle Wiper ---
function readVintBuf(buf, pos, limit, keepMarker) {
  if (pos >= limit) return null;
  const first = buf[pos];
  if (first === 0) return null;
  let len = 1, mask = 0x80;
  while ((first & mask) === 0 && len <= 8) { mask >>= 1; len++; }
  if (len > 8 || pos + len > limit) return null;
  let val = keepMarker ? first : (first & (mask - 1));
  for (let i = 1; i < len; i++) val = val * 256 + buf[pos + i];
  return { val, len };
}

function patchMkvTracks(buf) {
  let subTracks = null;
  const len = buf.length;
  for (let i = 0; i < len - 8; i++) {
    if (buf[i] === 0x16 && buf[i + 1] === 0x54 && buf[i + 2] === 0xAE && buf[i + 3] === 0x6B) {
      const sz = readVintBuf(buf, i + 4, len, false);
      if (!sz || sz.val < 8 || i + 4 + sz.len + sz.val > len) continue;
      let p = i + 4 + sz.len;
      const end = p + sz.val;
      const first = buf[p];
      if (first !== 0xAE && first !== 0xEC && first !== 0xBF) continue;

      let crcPos = -1, crcDataStart = -1, crcEnd = -1;
      while (p < end) {
        const id = readVintBuf(buf, p, end, true);
        if (!id) break;
        const esz = readVintBuf(buf, p + id.len, end, false);
        if (!esz) break;
        const dataStart = p + id.len + esz.len;
        const next = dataStart + esz.val;
        if (next > end || next <= p) break;

        if (id.val === 0xBF) {
          crcPos = p; crcDataStart = dataStart; crcEnd = next;
        } else if (id.val === 0xAE) {
          let q = dataStart, isSub = false, trackNum = -1;
          while (q < next) {
            const cid = readVintBuf(buf, q, next, true);
            if (!cid) break;
            const csz = readVintBuf(buf, q + cid.len, next, false);
            if (!csz) break;
            const cdata = q + cid.len + csz.len;
            const cnext = cdata + csz.val;
            if (cnext > next || cnext <= q) break;
            if (cid.val === 0xD7 && csz.val >= 1 && csz.val <= 4) {
              let v = 0;
              for (let k = cdata; k < cnext; k++) v = v * 256 + buf[k];
              trackNum = v;
            } else if (cid.val === 0x83 && csz.val === 1 && buf[cdata] === 0x11) {
              isSub = true;
            }
            q = cnext;
          }
          if (isSub) {
            buf[p] = 0xEC; // Void of identical byte length
            buf.fill(0, dataStart, next);
            if (trackNum >= 0 && trackNum < 256) {
              if (!subTracks) subTracks = new Set();
              subTracks.add(trackNum);
            }
          }
        }
        p = next;
      }
      if (subTracks) {
        if (crcPos >= 0) {
          buf[crcPos] = 0xEC;
          buf.fill(0, crcDataStart, crcEnd);
        }
        break;
      }
    }
  }
  return subTracks;
}

const CLUSTER_SIG = Buffer.from([0x1F, 0x43, 0xB6, 0x75]);
const ZERO_CHUNK = Buffer.alloc(16384);

function isClusterChildFirstByte(b) {
  return b === 0xBF || b === 0xE7 || b === 0xA7 || b === 0xAB
    || b === 0x58 || b === 0xA3 || b === 0xA0 || b === 0xEC;
}

function isUnknownVint(val, len) {
  return val === (Math.pow(2, 7 * len) - 1);
}

function isSubBlockGroupBuf(buf, subTracks) {
  let q = 0;
  const len = buf.length;
  while (q < len) {
    const cid = readVintBuf(buf, q, len, true);
    if (!cid) return false;
    const csz = readVintBuf(buf, q + cid.len, len, false);
    if (!csz) return false;
    const cdata = q + cid.len + csz.len;
    if (cid.val === 0xA1) {
      const tn = readVintBuf(buf, cdata, len, false);
      return !!(tn && subTracks.has(tn.val));
    }
    const next = cdata + csz.val;
    if (next <= q || next > len) return false;
    q = next;
  }
  return false;
}

// Streaming O(1)-RAM MKV Cluster subtitle wiper; output length === input length byte-for-byte
class MkvClusterWiper extends Transform {
  constructor(subTracks) {
    super();
    this.subTracks = subTracks;
    this.state = 'SCAN'; // SCAN | CLUSTER_SZ | CLUSTER_PEEK | EL_HDR | PASS | WIPE | SB_TRACK | BG_PEEK
    this.buf = Buffer.alloc(0);
    this.clusterRem = 0; // -1 = unknown size
    this.curIdRaw = null;
    this.curSzRaw = null;
    this.curElSize = 0;
    this.rem = 0;
  }

  _pushZeros(n) {
    let left = n;
    while (left > 0) {
      const c = Math.min(ZERO_CHUNK.length, left);
      this.push(ZERO_CHUNK.subarray(0, c));
      left -= c;
    }
  }

  _transform(chunk, _enc, cb) {
    this.buf = this.buf.length ? Buffer.concat([this.buf, chunk]) : chunk;
    let off = 0;
    const len = this.buf.length;

    loop: while (off < len) {
      if (this.state === 'PASS') {
        const take = Math.min(this.rem, len - off);
        this.push(this.buf.subarray(off, off + take));
        off += take;
        this.rem -= take;
        if (this.rem === 0) this.state = this.clusterRem === 0 ? 'SCAN' : 'EL_HDR';
        continue;
      }

      if (this.state === 'WIPE') {
        const take = Math.min(this.rem, len - off);
        this._pushZeros(take);
        off += take;
        this.rem -= take;
        if (this.rem === 0) this.state = this.clusterRem === 0 ? 'SCAN' : 'EL_HDR';
        continue;
      }

      if (this.state === 'SCAN') {
        const idx = this.buf.indexOf(CLUSTER_SIG, off);
        if (idx >= 0) {
          if (idx > off) this.push(this.buf.subarray(off, idx));
          this.push(CLUSTER_SIG);
          off = idx + 4;
          this.state = 'CLUSTER_SZ';
          continue;
        }
        // Keep last 3 bytes in case Cluster signature spans chunk boundary
        const safeEnd = len - 3;
        if (safeEnd > off) {
          this.push(this.buf.subarray(off, safeEnd));
          off = safeEnd;
        }
        break loop;
      }

      if (this.state === 'CLUSTER_SZ') {
        const sz = readVintBuf(this.buf, off, len, false);
        if (!sz) {
          if (this.buf[off] === 0) {
            this.push(this.buf.subarray(off, off + 1));
            off += 1;
            this.state = 'SCAN';
            continue;
          }
          break loop;
        }
        this.push(this.buf.subarray(off, off + sz.len));
        off += sz.len;
        this.clusterRem = isUnknownVint(sz.val, sz.len) ? -1 : sz.val;
        this.state = 'CLUSTER_PEEK';
        continue;
      }

      if (this.state === 'CLUSTER_PEEK') {
        const first = this.buf[off];
        this.state = isClusterChildFirstByte(first) ? 'EL_HDR' : 'SCAN';
        continue;
      }

      if (this.state === 'EL_HDR') {
        if (this.clusterRem === 0) { this.state = 'SCAN'; continue; }
        const id = readVintBuf(this.buf, off, len, true);
        if (!id) {
          if (this.buf[off] === 0) {
            this.push(this.buf.subarray(off, off + 1));
            off += 1;
            this.state = 'SCAN';
            continue;
          }
          break loop;
        }
        if (this.clusterRem === -1) {
          if (id.val === 0x1F43B675) {
            this.push(this.buf.subarray(off, off + id.len));
            off += id.len;
            this.state = 'CLUSTER_SZ';
            continue;
          }
          if (id.len === 4 && (this.buf[off] & 0xF0) === 0x10) {
            this.push(this.buf.subarray(off, off + id.len));
            off += id.len;
            this.state = 'SCAN';
            continue;
          }
        }
        if (off + id.len >= len) break loop;
        const esz = readVintBuf(this.buf, off + id.len, len, false);
        if (!esz) {
          if (this.buf[off + id.len] === 0) {
            this.push(this.buf.subarray(off, off + id.len + 1));
            off += id.len + 1;
            this.state = 'SCAN';
            continue;
          }
          break loop;
        }
        const hdrLen = id.len + esz.len;
        if (isUnknownVint(esz.val, esz.len) || (this.clusterRem !== -1 && hdrLen + esz.val > this.clusterRem)) {
          this.push(this.buf.subarray(off, off + hdrLen));
          off += hdrLen;
          this.state = 'SCAN';
          continue;
        }
        const idRaw = Buffer.from(this.buf.subarray(off, off + id.len));
        const szRaw = Buffer.from(this.buf.subarray(off + id.len, off + hdrLen));
        off += hdrLen;
        if (this.clusterRem !== -1) this.clusterRem -= (hdrLen + esz.val);

        if (id.val === 0xBF) {
          this.push(Buffer.from([0xEC]));
          this.push(szRaw);
          this.rem = esz.val;
          this.state = this.rem > 0 ? 'WIPE' : (this.clusterRem === 0 ? 'SCAN' : 'EL_HDR');
        } else if (id.val === 0xA3) {
          this.curIdRaw = idRaw;
          this.curSzRaw = szRaw;
          this.curElSize = esz.val;
          this.state = 'SB_TRACK';
        } else if (id.val === 0xA0) {
          this.curIdRaw = idRaw;
          this.curSzRaw = szRaw;
          this.curElSize = esz.val;
          this.state = 'BG_PEEK';
        } else {
          this.push(idRaw);
          this.push(szRaw);
          this.rem = esz.val;
          this.state = this.rem > 0 ? 'PASS' : (this.clusterRem === 0 ? 'SCAN' : 'EL_HDR');
        }
        continue;
      }

      if (this.state === 'SB_TRACK') {
        const tn = readVintBuf(this.buf, off, len, false);
        if (!tn) {
          if (this.buf[off] === 0) {
            this.push(this.curIdRaw);
            this.push(this.curSzRaw);
            this.rem = this.curElSize;
            this.state = this.rem > 0 ? 'PASS' : 'EL_HDR';
            continue;
          }
          break loop;
        }
        if (tn.len <= this.curElSize && this.subTracks.has(tn.val)) {
          this.push(Buffer.from([0xEC]));
          this.push(this.curSzRaw);
          this._pushZeros(tn.len);
          off += tn.len;
          this.rem = this.curElSize - tn.len;
          this.state = this.rem > 0 ? 'WIPE' : (this.clusterRem === 0 ? 'SCAN' : 'EL_HDR');
        } else {
          this.push(this.curIdRaw);
          this.push(this.curSzRaw);
          this.rem = this.curElSize;
          this.state = this.rem > 0 ? 'PASS' : (this.clusterRem === 0 ? 'SCAN' : 'EL_HDR');
        }
        continue;
      }

      if (this.state === 'BG_PEEK') {
        const want = Math.min(this.curElSize, 128);
        if (len - off < want) break loop;
        const peek = this.buf.subarray(off, off + want);
        if (isSubBlockGroupBuf(peek, this.subTracks)) {
          this.push(Buffer.from([0xEC]));
          this.push(this.curSzRaw);
          this._pushZeros(want);
          off += want;
          this.rem = this.curElSize - want;
          this.state = this.rem > 0 ? 'WIPE' : (this.clusterRem === 0 ? 'SCAN' : 'EL_HDR');
        } else {
          this.push(this.curIdRaw);
          this.push(this.curSzRaw);
          this.push(peek);
          off += want;
          this.rem = this.curElSize - want;
          this.state = this.rem > 0 ? 'PASS' : (this.clusterRem === 0 ? 'SCAN' : 'EL_HDR');
        }
        continue;
      }
    }

    this.buf = off < len ? Buffer.from(this.buf.subarray(off)) : Buffer.alloc(0);
    cb();
  }

  _flush(cb) {
    if (this.state === 'SB_TRACK' || this.state === 'BG_PEEK') {
      if (this.curIdRaw) this.push(this.curIdRaw);
      if (this.curSzRaw) this.push(this.curSzRaw);
    }
    if (this.buf.length > 0) this.push(this.buf);
    this.buf = Buffer.alloc(0);
    cb();
  }
}

function isVideoStream(rawUrl) {
  const qIdx = rawUrl.indexOf('?');
  const p = qIdx >= 0 ? rawUrl.slice(0, qIdx) : rawUrl;
  const q = qIdx >= 0 ? rawUrl.slice(qIdx + 1) : '';
  if (p.startsWith('/play/')) return true;
  if (p === '/stream' || p.startsWith('/stream/')) {
    const params = new URLSearchParams(q);
    if (params.has('stat') || params.has('m3u')) return false;
    return params.has('play') || params.has('index');
  }
  return false;
}

// --- TorrServer process + HTTP Proxy ---
let cfg = loadConfig();
let torrProc = null;
let torrRunning = false;
let httpServer = null;
const subTracksCache = new Map();

function stopTorrServer() {
  torrRunning = false;
  if (torrProc) {
    try { torrProc.kill(); } catch {}
    torrProc = null;
  }
}

async function startTorrServer() {
  stopTorrServer();
  const binPath = await ensureTorrServerBin();
  torrRunning = true;
  torrProc = spawn(binPath, ['-p', String(cfg.torrPort), '-d', TORR_DATA_DIR], {
    stdio: 'ignore',
    windowsHide: true,
  });
  torrProc.on('exit', () => {
    torrProc = null;
    if (torrRunning) setTimeout(() => { if (torrRunning) startTorrServer().catch(() => {}); }, 2000);
  });
}

function localTorrRequest(method, reqPath, body) {
  return new Promise((resolve) => {
    const req = http.request({
      hostname: '127.0.0.1',
      port: cfg.torrPort,
      path: reqPath,
      method,
      timeout: 2000,
      headers: body ? { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body) } : {},
    }, (res) => {
      const chunks = [];
      res.on('data', (c) => chunks.push(c));
      res.on('end', () => resolve(res.statusCode === 200 ? Buffer.concat(chunks).toString('utf8') : null));
    });
    req.on('error', () => resolve(null));
    req.on('timeout', () => { req.destroy(); resolve(null); });
    if (body) req.write(body);
    req.end();
  });
}

function readReqBody(req) {
  return new Promise((resolve) => {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
  });
}

function proxyRequest(req, res) {
  const target = req.url;
  const headers = Object.assign({}, req.headers, { host: `127.0.0.1:${cfg.torrPort}` });
  const rangeHdr = String(req.headers.range || '').toLowerCase();
  const wantPatch = cfg.stripSubs && req.method === 'GET' && isVideoStream(target);
  const fromZero = wantPatch && (!rangeHdr || rangeHdr.startsWith('bytes=0-'));
  const cachedSubs = wantPatch && !fromZero ? subTracksCache.get(target) : null;

  const upReq = http.request({
    hostname: '127.0.0.1',
    port: cfg.torrPort,
    path: target,
    method: req.method,
    headers,
  }, (upRes) => {
    const isChunked = String(upRes.headers['transfer-encoding'] || '').toLowerCase().includes('chunked');
    const respLen = upRes.headers['content-length'] ? parseInt(upRes.headers['content-length'], 10) : -1;

    if (fromZero && !isChunked) {
      res.writeHead(upRes.statusCode, upRes.headers);
      const maxHead = respLen >= 0 && respLen < 262144 ? respLen : 262144;
      const headChunks = [];
      let headBytes = 0;
      let headerDone = false;
      let wiper = null;

      const finishHeader = () => {
        if (headerDone) return;
        headerDone = true;
        const headBuf = Buffer.concat(headChunks);
        const subs = patchMkvTracks(headBuf);
        if (subs) {
          if (subTracksCache.size > 64) subTracksCache.clear();
          subTracksCache.set(target, subs);
          wiper = new MkvClusterWiper(subs);
          wiper.pipe(res);
          wiper.write(headBuf);
        } else {
          res.write(headBuf);
        }
      };

      upRes.on('data', (chunk) => {
        if (!headerDone) {
          headChunks.push(chunk);
          headBytes += chunk.length;
          if (headBytes >= maxHead) finishHeader();
        } else if (wiper) {
          if (!wiper.write(chunk)) { upRes.pause(); wiper.once('drain', () => upRes.resume()); }
        } else {
          if (!res.write(chunk)) { upRes.pause(); res.once('drain', () => upRes.resume()); }
        }
      });
      upRes.on('end', () => {
        if (!headerDone) finishHeader();
        if (wiper) wiper.end(); else res.end();
      });
      upRes.on('error', () => res.destroy());
      return;
    }

    if (cachedSubs && !isChunked) {
      res.writeHead(upRes.statusCode, upRes.headers);
      const wiper = new MkvClusterWiper(cachedSubs);
      upRes.pipe(wiper).pipe(res);
      return;
    }

    res.writeHead(upRes.statusCode, upRes.headers);
    upRes.pipe(res);
  });

  upReq.on('error', () => {
    if (!res.headersSent) res.writeHead(502, { 'Content-Type': 'text/plain' });
    res.end('TorrServer starting...');
  });
  req.on('close', () => upReq.destroy());
  req.pipe(upReq);
}

function createServer() {
  return http.createServer(async (req, res) => {
    if (req.method === 'OPTIONS') {
      res.writeHead(204, {
        'Access-Control-Allow-Origin': '*',
        'Access-Control-Allow-Methods': 'GET, POST, HEAD, OPTIONS',
        'Access-Control-Allow-Headers': '*',
      });
      return res.end();
    }

    if (req.url === '/vidaa' || req.url === '/vidaa/') {
      const html = fs.readFileSync(path.join(APP_DIR, 'ui.html'));
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      return res.end(html);
    }

    if (req.url === '/vidaa/qr.png') {
      const png = fs.readFileSync(path.join(APP_DIR, 'qr_donate.png'));
      res.writeHead(200, { 'Content-Type': 'image/png', 'Cache-Control': 'max-age=86400' });
      return res.end(png);
    }

    if (req.url === '/vidaa/qr_intl.png') {
      const png = fs.readFileSync(path.join(APP_DIR, 'qr_donate_intl.png'));
      res.writeHead(200, { 'Content-Type': 'image/png', 'Cache-Control': 'max-age=86400' });
      return res.end(png);
    }

    if (req.url === '/vidaa/logo.png') {
      const png = fs.readFileSync(path.join(APP_DIR, 'logo.png'));
      res.writeHead(200, { 'Content-Type': 'image/png', 'Cache-Control': 'max-age=86400' });
      return res.end(png);
    }

    if (req.url === '/vidaa/api/status') {
      const [ver, listRaw] = await Promise.all([
        localTorrRequest('GET', '/echo'),
        localTorrRequest('POST', '/torrents', '{"action":"list"}'),
      ]);
      let torrents = [];
      try { if (listRaw) torrents = JSON.parse(listRaw); } catch {}
      const payload = {
        version: APP_VERSION,
        running: torrRunning && !!ver,
        lanIp: getLocalIp(),
        proxyPort: cfg.proxyPort,
        torrPort: cfg.torrPort,
        stripSubs: cfg.stripSubs,
        autostart: isAutostartEnabled(),
        platform: process.platform,
        torrVersion: ver ? ver.trim() : null,
        ramFreeMb: Math.round(os.freemem() / 1048576),
        donateUrl: DONATE_URL_RU,
        donateUrlIntl: DONATE_URL_INTL,
        torrents: torrents.slice(0, 8).map((t) => ({
          title: t.title || t.name || 'Без названия',
          peers: t.active_peers || 0,
          speedMb: +(Number(t.download_speed || 0) / 1048576).toFixed(1),
          sizeGb: +(Number(t.torrent_size || 0) / 1073741824).toFixed(1),
          stat: t.stat_string || '',
        })),
      };
      res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
      return res.end(JSON.stringify(payload));
    }

    if (req.url === '/vidaa/api/toggle' && req.method === 'POST') {
      if (torrRunning) stopTorrServer(); else await startTorrServer();
      res.writeHead(200, { 'Content-Type': 'application/json' });
      return res.end(JSON.stringify({ ok: true, running: torrRunning }));
    }

    if (req.url === '/vidaa/api/config' && req.method === 'POST') {
      try {
        const body = JSON.parse(await readReqBody(req));
        const newTorrPort = Number(body.torrPort) || cfg.torrPort;
        const newProxyPort = Number(body.proxyPort) || cfg.proxyPort;
        const torrChanged = newTorrPort !== cfg.torrPort;
        cfg.proxyPort = newProxyPort;
        cfg.torrPort = newTorrPort;
        cfg.stripSubs = !!body.stripSubs;
        saveConfig(cfg);
        if (typeof body.autostart === 'boolean') {
          setAutostart(body.autostart, isHeadlessLinux() ? 'cli' : 'gui');
        }
        if (torrChanged && torrRunning) await startTorrServer();
        res.writeHead(200, { 'Content-Type': 'application/json' });
        return res.end(JSON.stringify({ ok: true, restartProxy: newProxyPort !== httpServer.address().port }));
      } catch (e) {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        return res.end(JSON.stringify({ ok: false, error: e.message }));
      }
    }

    proxyRequest(req, res);
  });
}

function openGuiWindow(url) {
  if (process.platform === 'win32') {
    const browsers = [
      path.join(process.env['ProgramFiles(x86)'] || '', 'Microsoft', 'Edge', 'Application', 'msedge.exe'),
      path.join(process.env.ProgramFiles || '', 'Google', 'Chrome', 'Application', 'chrome.exe'),
      path.join(process.env.LOCALAPPDATA || '', 'Google', 'Chrome', 'Application', 'chrome.exe'),
    ];
    for (const b of browsers) {
      if (fs.existsSync(b)) {
        spawn(b, [`--app=${url}`, '--window-size=1180,680'], { detached: true, stdio: 'ignore' }).unref();
        return;
      }
    }
    spawn('cmd.exe', ['/c', 'start', '', url], { detached: true, stdio: 'ignore', windowsHide: true }).unref();
    return;
  }
  if (process.platform === 'linux') {
    for (const bin of ['google-chrome', 'chromium', 'chromium-browser', 'brave-browser', 'microsoft-edge']) {
      try {
        execFileSync('which', [bin], { stdio: 'ignore' });
        spawn(bin, [`--app=${url}`, '--window-size=1180,680'], { detached: true, stdio: 'ignore' }).unref();
        return;
      } catch {}
    }
    spawn('xdg-open', [url], { detached: true, stdio: 'ignore' }).unref();
  }
}

const CLI_I18N = {
  ru: ['● ОНЛАЙН', '○ ЗАПУСК...', 'Адрес для Lampa на ТВ', 'Веб-интерфейс сервера', 'Веб-панель TorrServer', 'Автозапуск системы   ', 'ВКЛ', 'ВЫКЛ', 'Поддержать проект  ', 'Нажмите Ctrl+C для остановки.'],
  en: ['● ONLINE', '○ STARTING...', 'Lampa URL for TV     ', 'Server Web Dashboard ', 'TorrServer Web UI    ', 'System Autostart     ', 'ON', 'OFF', 'Support project    ', 'Press Ctrl+C to stop.'],
  zh: ['● 在线', '○ 启动中...', '电视 Lampa 地址', '网页管理界面', 'TorrServer 面板', '开机自启', '开', '关', '支持项目', '按 Ctrl+C 停止。'],
  es: ['● EN LÍNEA', '○ INICIANDO...', 'URL Lampa para TV    ', 'Panel web servidor   ', 'Panel TorrServer     ', 'Autoinicio           ', 'SÍ', 'NO', 'Apoyar proyecto    ', 'Pulsa Ctrl+C para detener.'],
  hi: ['● ऑनलाइन', '○ शुरू हो रहा है...', 'टीवी के लिए Lampa URL', 'सर्वर वेब डैशबोर्ड', 'TorrServer वेब UI', 'ऑटो-स्टार्ट', 'चालू', 'बंद', 'प्रोजेक्ट का समर्थन', 'रोकने के लिए Ctrl+C दबाएँ।'],
  ar: ['● متصل', '○ جارٍ التشغيل...', 'عنوان Lampa للتلفاز', 'واجهة الخادم', 'لوحة TorrServer', 'التشغيل التلقائي', 'نعم', 'لا', 'ادعم المشروع', 'اضغط Ctrl+C للإيقاف.'],
  pt: ['● ONLINE', '○ INICIANDO...', 'URL Lampa para TV    ', 'Painel web servidor  ', 'Painel TorrServer    ', 'Início automático    ', 'SIM', 'NÃO', 'Apoiar projeto     ', 'Pressione Ctrl+C para parar.'],
  fr: ['● EN LIGNE', '○ DÉMARRAGE...', 'URL Lampa pour TV    ', 'Interface web serveur', 'Interface TorrServer ', 'Démarrage auto       ', 'OUI', 'NON', 'Soutenir le projet ', 'Appuyez sur Ctrl+C pour arrêter.'],
  de: ['● ONLINE', '○ STARTET...', 'Lampa-URL für TV     ', 'Server Web-Dashboard ', 'TorrServer Web-UI    ', 'Autostart            ', 'AN', 'AUS', 'Projekt unterstützen', 'Drücke Strg+C zum Beenden.'],
  ja: ['● オンライン', '○ 起動中...', 'TV用 Lampa URL', 'サーバー Web UI', 'TorrServer Web', '自動起動', 'ON', 'OFF', 'プロジェクトを支援', 'Ctrl+C で停止します。'],
};

function startCliMonitor() {
  const argLang = (process.argv.find((a) => a.startsWith('--lang=')) || '').slice(7).toLowerCase();
  const envLang = String(process.env.LC_ALL || process.env.LANG || 'en').slice(0, 2).toLowerCase();
  const code = CLI_I18N[argLang] ? argLang : (CLI_I18N[envLang] ? envLang : 'en');
  const L = CLI_I18N[code];
  const donateUrl = code === 'ru' ? DONATE_URL_RU : DONATE_URL_INTL;
  const printStatus = async () => {
    const ver = await localTorrRequest('GET', '/echo');
    const ip = getLocalIp();
    console.clear();
    console.log('╔══════════════════════════════════════════════════════════════╗');
    console.log(`║  VidaaTorrServ v${APP_VERSION}  ·  ${ver ? L[0] + ' (' + ver.trim() + ')' : L[1]}`);
    console.log('╠══════════════════════════════════════════════════════════════╣');
    console.log(`║  ${L[2]}:  http://${ip}:${cfg.proxyPort}`);
    console.log(`║  ${L[3]}:  http://${ip}:${cfg.proxyPort}/vidaa`);
    console.log(`║  ${L[4]}:  http://${ip}:${cfg.torrPort}`);
    console.log(`║  ${L[5]}:  ${isAutostartEnabled() ? L[6] : L[7]}`);
    console.log('╠══════════════════════════════════════════════════════════════╣');
    console.log(`║  ♥ ${L[8]}:  ${donateUrl}`);
    console.log('╚══════════════════════════════════════════════════════════════╝');
    console.log(L[9]);
  };
  printStatus();
  setInterval(printStatus, 5000);
}

function checkAlreadyRunning(port) {
  return new Promise((resolve) => {
    const req = http.get({ hostname: '127.0.0.1', port, path: '/vidaa/api/status', timeout: 500 }, (res) => {
      res.resume();
      resolve(res.statusCode === 200);
    });
    req.on('error', () => resolve(false));
    req.on('timeout', () => { req.destroy(); resolve(false); });
  });
}

async function main() {
  const args = process.argv.slice(2);
  const autoIdx = args.indexOf('--autostart');
  if (autoIdx >= 0 && args[autoIdx + 1]) {
    const on = args[autoIdx + 1] === 'on' || args[autoIdx + 1] === 'true';
    const mode = args.includes('--cli') ? 'cli' : (args.includes('--gui') ? 'gui' : undefined);
    setAutostart(on, mode);
    console.log(`Autostart: ${on ? 'ON' : 'OFF'}`);
    return;
  }

  const isCli = args.includes('--cli') || args.includes('--console') || (!args.includes('--gui') && isHeadlessLinux());
  const isBg = args.includes('--bg');
  const uiUrl = `http://127.0.0.1:${cfg.proxyPort}/vidaa`;

  // If already running in background, just open the GUI window (or attach CLI) instead of crashing with EADDRINUSE
  if (await checkAlreadyRunning(cfg.proxyPort)) {
    if (isCli && !isBg) {
      startCliMonitor();
    } else if (!isBg) {
      openGuiWindow(uiUrl);
    }
    return;
  }

  await startTorrServer();
  httpServer = createServer();
  await new Promise((resolve) => httpServer.listen(cfg.proxyPort, '0.0.0.0', resolve));

  if (isCli && !isBg) {
    startCliMonitor();
  } else if (!isBg) {
    console.log(`VidaaTorrServ running at http://${getLocalIp()}:${cfg.proxyPort} (UI: ${uiUrl})`);
    openGuiWindow(uiUrl);
  }

  const shutdown = () => { stopTorrServer(); if (httpServer) httpServer.close(); process.exit(0); };
  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}

if (require.main === module) {
  main().catch((err) => { console.error(err); process.exit(1); });
}

module.exports = { patchMkvTracks, MkvClusterWiper, isVideoStream };
