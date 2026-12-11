(function () {
  if (window.__beamHook) return;
  window.__beamHook = 1;

  function abs(u) {
    try { return new URL(u, location.href).href; } catch (e) { return u; }
  }

  function call(fn, arg) {
    try {
      if (window.BeamNative && window.BeamNative[fn]) window.BeamNative[fn](arg);
    } catch (e) {}
  }

  function send(o) {
    try { call('media', JSON.stringify(o)); } catch (e) {}
  }

  // ---- network level: catch whatever the player actually requests -------------
  function net(u, how) {
    try {
      if (!u) return;
      u = String(u);
      if (/^(data|blob|about):/i.test(u)) return;
      if (/\.(srt|vtt|ass|ssa)(\?|$|&)/i.test(u)) {
        send({ u: abs(u), k: 'sub', label: 'from the page' });
        return;
      }
      if (/\.(png|jpe?g|gif|webp|svg|ico|css|js|json|woff2?|ttf|eot|map)(\?|$|&)/i.test(u)) return;
      if (/\.(ts|m4s|aac|key|init|cmfv|cmfa)(\?|$|&)/i.test(u)) return;
      send({ u: abs(u), k: 'video', how: how || 'net' });
    } catch (e) {}
  }

  try {
    var xo = XMLHttpRequest.prototype.open;
    XMLHttpRequest.prototype.open = function (m, u) {
      try { net(u, 'xhr'); } catch (e) {}
      return xo.apply(this, arguments);
    };
  } catch (e) {}

  try {
    if (window.fetch) {
      var f = window.fetch;
      window.fetch = function (i) {
        try { net(typeof i === 'string' ? i : (i && i.url), 'fetch'); } catch (e) {}
        return f.apply(this, arguments);
      };
    }
  } catch (e) {}

  try {
    var sa = HTMLMediaElement.prototype.setAttribute;
    HTMLMediaElement.prototype.setAttribute = function (k, v) {
      if (k === 'src') net(v, 'attr');
      return sa.apply(this, arguments);
    };
  } catch (e) {}

  try {
    var srcDesc = Object.getOwnPropertyDescriptor(HTMLMediaElement.prototype, 'src');
    if (srcDesc && srcDesc.set) {
      Object.defineProperty(HTMLMediaElement.prototype, 'src', {
        get: srcDesc.get,
        set: function (v) { net(v, 'prop'); return srcDesc.set.call(this, v); },
        configurable: true
      });
    }
  } catch (e) {}

  // ---- DOM level: read the real media element, with duration -----------------
  var lastTitle = '';

  function sweep() {
    try {
      var v = document.getElementsByTagName('video');
      for (var i = 0; i < v.length; i++) {
        var e = v[i];
        var s = e.currentSrc || e.src || '';
        if (!s) {
          var src = e.getElementsByTagName('source');
          for (var j = 0; j < src.length; j++) {
            if (src[j].src) { s = src[j].src; break; }
          }
        }
        if (!s) continue;
        var d = 0;
        try { if (isFinite(e.duration) && e.duration > 0) d = Math.round(e.duration * 1000); } catch (x) {}
        send({
          u: abs(s),
          k: 'video',
          d: d,
          w: e.videoWidth || 0,
          h: e.videoHeight || 0,
          p: (!e.paused && !e.ended && e.readyState > 2),
          v: 1,
          how: 'dom'
        });
        var tr = e.getElementsByTagName('track');
        for (var t = 0; t < tr.length; t++) {
          if (tr[t].src) {
            send({
              u: abs(tr[t].src),
              k: 'sub',
              label: tr[t].label || tr[t].srclang || 'track'
            });
          }
        }
      }

      var a = document.getElementsByTagName('a');
      for (var n = 0; n < a.length; n++) {
        var h = a[n].href || '';
        if (/\.(mp4|m4v|mkv|webm|m3u8|mpd)(\?|$|&)/i.test(h)) {
          send({ u: h, k: 'video', how: 'link', label: (a[n].textContent || '').trim().slice(0, 60) });
        }
        if (/\.(srt|vtt|ass|ssa)(\?|$|&)/i.test(h)) {
          send({
            u: h,
            k: 'sub',
            label: (a[n].textContent || '').trim().slice(0, 60)
          });
        }
      }

      var title = document.title || '';
      if (title && title !== lastTitle) {
        lastTitle = title;
        call('page', title);
      }
    } catch (e) {}
  }

  document.addEventListener('loadedmetadata', sweep, true);
  document.addEventListener('durationchange', sweep, true);
  document.addEventListener('play', sweep, true);
  document.addEventListener('DOMContentLoaded', sweep);
  window.addEventListener('load', sweep);
  try {
    new MutationObserver(sweep).observe(document.documentElement, { childList: true, subtree: true });
  } catch (e) {}
  setInterval(sweep, 1500);
  sweep();
})();
