'use strict';

const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { patchMkvTracks, MkvClusterWiper, isVideoStream } = require('./vidaa-dv-server');

function assert(cond, msg) {
  if (!cond) throw new Error('ASSERT FAILED: ' + msg);
}

// 1. URL detection
assert(isVideoStream('/stream/movie.mkv?link=abc&index=1&play'), 'stream play');
assert(isVideoStream('/play/abc/1'), 'play path');
assert(!isVideoStream('/stream/movie.mkv?link=abc&stat'), 'stat is not video');
assert(!isVideoStream('/echo'), 'echo is not video');

// 2. MKV Tracks + streaming Cluster subtitle wiping (fragmented 17-byte chunks + truncated range)
const tmp = process.env.TEMP || '/tmp';
const sample = path.join(tmp, 'orig.mkv');
if (!fs.existsSync(sample)) {
  console.log('SKIP MKV sample test (orig.mkv not in TEMP)');
  process.exit(0);
}

const orig = fs.readFileSync(sample);
const head = Buffer.from(orig);
const subs = patchMkvTracks(head);
assert(subs && subs.size > 0, 'detected subtitle track(s)');

function runWiper(inputBuf, chunkSize) {
  return new Promise((resolve, reject) => {
    const wiper = new MkvClusterWiper(subs);
    const out = [];
    wiper.on('data', (c) => out.push(c));
    wiper.on('end', () => resolve(Buffer.concat(out)));
    wiper.on('error', reject);
    for (let i = 0; i < inputBuf.length; i += chunkSize) {
      wiper.write(inputBuf.subarray(i, Math.min(i + chunkSize, inputBuf.length)));
    }
    wiper.end();
  });
}

(async () => {
  // Test fragmented 17-byte chunks (worst-case boundary splits!)
  const patched = await runWiper(head, 17);
  assert(patched.length === orig.length, `full size mismatch: ${patched.length} vs ${orig.length}`);

  // Test truncated mid-cluster range
  const truncIn = head.subarray(0, Math.min(head.length, 32768));
  const truncOut = await runWiper(truncIn, 113);
  assert(truncOut.length === truncIn.length, `trunc size mismatch: ${truncOut.length} vs ${truncIn.length}`);

  const outPath = path.join(tmp, 'desktop_patched.mkv');
  fs.writeFileSync(outPath, patched);

  const ffprobe = 'C:\\Users\\user\\.gemini\\antigravity\\scratch\\torrserver-dv-proxy\\bin\\ffprobe.exe';
  const ffmpeg = 'C:\\Users\\user\\.gemini\\antigravity\\scratch\\torrserver-dv-proxy\\bin\\ffmpeg.exe';
  if (fs.existsSync(ffprobe) && fs.existsSync(ffmpeg)) {
    const probe = execFileSync(ffprobe, ['-v', 'error', '-show_entries', 'stream=index,codec_type,codec_name', '-of', 'compact', outPath], { encoding: 'utf8' });
    assert(!probe.includes('subtitle'), 'subtitle stream still present: ' + probe);
    execFileSync(ffmpeg, ['-v', 'error', '-i', outPath, '-f', 'null', '-'], { stdio: 'inherit' });
    console.log('FFPROBE_OK:\n' + probe.trim());
  }
  try { fs.unlinkSync(outPath); } catch {}
  console.log(`DESKTOP_SELF_TEST_OK subTracks=${subs.size} size=${patched.length}`);
})();
