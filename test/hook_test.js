// Runs the real sniffer.js in a fake page and checks what it reports.
const fs = require('fs');
const vm = require('vm');
const src = fs.readFileSync('decoded/assets/sniffer.js', 'utf8');

const sent = [];
const CT = {};   // url -> content-type, set per case

const native = {
  media: (j) => { sent.push(JSON.parse(j)); },
  page: () => {},
  pullHead: () => {}, pullChunk: () => {}, pullEnd: () => {}, pullFail: () => {},
  need: () => '1'
};

function FakeXHR() {}
FakeXHR.prototype = { open: function(){}, addEventListener: function(){} };

const win = {
  BeamNative: native,
  location: { href: 'https://movy.site/film/one-missed-call' },
  addEventListener: () => {},
  fetch: (u) => Promise.resolve({
    url: String(u),
    headers: { get: (k) => (k.toLowerCase() === 'content-type' ? (CT[String(u)] || '') : '') }
  }),
  MutationObserver: function(){ this.observe = () => {}; },
  setInterval: () => {},
  setTimeout: () => {},
  XMLHttpRequest: FakeXHR,
  HTMLMediaElement: { prototype: { setAttribute: () => {} } },
  AbortController: function(){ this.abort = () => {}; }
};

const sandbox = {
  window: win,
  document: {
    title: 'One Missed Call (2003) watch online',
    documentElement: {},
    getElementsByTagName: () => [],
    addEventListener: () => {}
  },
  location: win.location,
  URL, Promise, String, JSON, Array, Math, Object,
  XMLHttpRequest: FakeXHR,
  HTMLMediaElement: win.HTMLMediaElement,
  MutationObserver: win.MutationObserver,
  setInterval: win.setInterval,
  setTimeout: win.setTimeout,
  fetch: win.fetch,
  AbortController: win.AbortController,
  btoa: (s) => Buffer.from(s, 'binary').toString('base64'),
  console
};
vm.createContext(sandbox);
vm.runInContext(src, sandbox);

const cases = [
  ['https://movy.site/api/get-session-playback-token', 'application/json', false],
  ['https://movy.site/collect?v=1&tid=UA-1', 'text/plain', false],
  ['https://movy.site/api/session/9f8a7b6c5d4e3f2a1b0c', 'application/json', false],
  ['https://movy.site/watch/one-missed-call', 'text/html', false],
  ['https://cdn.example.com/film/One.Missed.Call.2003.1080p.mp4', 'video/mp4', true],
  ['https://cdn.example.com/stream/9f8a7b6c5d4e3f2a1b0c', 'video/mp4', true],
  ['https://cdn.example.com/hls/8f3a9c2b7d1e6f5a4b3c2d1e0f9a8b7c/master.m3u8', 'application/vnd.apple.mpegurl', true],
  ['https://cdn.example.com/hls/8f3a9c2b/master.m3u8?token=abc', 'application/x-mpegURL', true],
  ['https://cdn.example.com/seg/1.ts', 'video/mp2t', false],
  ['https://cdn.example.com/img/poster.jpg', 'image/jpeg', false],
  ['https://cdn.example.com/app.js', 'application/javascript', false],
  ['https://movy.site/sub/one-missed-call.srt', 'text/plain', true]
];

let pass = 0, fail = 0;
(async () => {
  for (const [u, ct, want] of cases) {
    CT[u] = ct;
    sent.length = 0;
    await win.fetch(u);
    await new Promise(r => setImmediate(r));
    const got = sent.length > 0;
    const ok = got === want;
    if (ok) pass++; else fail++;
    console.log((ok ? 'ok   ' : 'FAIL ') + (want ? 'kept    ' : 'dropped ') + u.replace('https://', '') + '  [' + ct + ']');
  }
  console.log('\n' + pass + ' passed, ' + fail + ' failed');
  process.exit(fail ? 1 : 0);
})();
