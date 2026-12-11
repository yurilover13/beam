# Beam: where we are, for the next session

State after 1.3.0 (2026-12-10, evening). Owner installed 1.2.0 and reported four
problems; 1.3.0 is the answer to those four. Nothing else was touched.

## Build facts (keep these, they are the whole reason 1.2.0 could not be updated)
- Source lives in this folder: `src/sources/com/beam/cast/*.java` (22 files now,
  PageFetch.java is new), `decoded/assets/ui.html`, `decoded/assets/sniffer.js`.
- `decoded/` is the apktool decode of 1.2.0: resources, manifest, apktool.yml.
  The build never compiles `decoded/smali`; classes come from javac + d8.
- `build.sh` is the whole pipeline: javac -> d8 -> apktool b -> inject classes.dex
  -> zipalign -> apksigner.
- **`beam.keystore` (alias `beam`, store and key password `beam123456`) must be
  used for every build.** It is also copied to `.agents/projects/beam/` so a
  future sandbox can find it. 1.3.0 is signed with it; anything signed with it
  installs over 1.3.0 without uninstalling.
- The 1.2.0 key is gone (previous sandbox). That is why 1.3.0 needed one last
  uninstall. Do not let this happen again: the keystore ships inside the zip.

## What 1.3.0 changed
1. Device chooser: `MainActivity.scan()` no longer auto-selects. `restoreLast()`
   reconnects only the remembered TV at launch. `Prefs` keys: `last_device`,
   `last_name`. `State` lists each TV once (it used to list every TV twice) and
   marks the last one.
2. Candidate filtering: `sniffer.js` now only reports a URL when the response
   content type is video/mpegurl/dash, or the path is a media file, or it came
   from the actual <video>. `Caster.reportMedia()` drops anything else as a
   second line of defence. `Media.score()` puts a progressive file above HLS and
   pushes token-looking manifests down.
3. The 502: `LocalServer` rewritten. Real page URL as Referer (1.2.0 sent the
   CDN's own origin because `Prefs.referer` was never written; it is now written
   on every page start/finish), Origin, cookies from `CookieManager` plus a
   Set-Cookie jar, manual redirects, Range/206, HLS rewriting including key URIs,
   and a fallback that fetches the bytes inside the site's own browser session
   (`PageFetch` + `__beamPull` in sniffer.js). Failure is reported in plain words
   in the Cast tab ("Why it did not play" card).
4. Cast is instant: the blocking `ensureReachable()` call in `Caster.play()` is
   gone; the self test runs in the background.


## 1.3.1 (same evening, after the owner said a film played but was not listed)
- Root cause of "film runs in the browser, list empty": 1.3.0 only looked inside
  the top document. A player in an iframe, or an MSE/blob player, is invisible to
  it. Also my own 1.3.0 content-type gate dropped media served as octet-stream or
  text/plain, and looksApi dropped /api/media/film.mp4.
- Fix: `WebViewClient.shouldInterceptRequest` on the site WebView feeds
  `Caster.noteRequest` -> `ReqLog` (new class). Media detection by address
  (`Media.looksMedia`), so it works for any site regardless of player.
- `ReqLog` also keeps the page's own Referer/Origin/Cookie/User-Agent/Accept per
  media address, and `LocalServer.open()` replays them. This is the real 502 fix.
- New Cast tab card "Copy what the app sees" -> `Bridge.copyLog()` ->
  `Caster.diagnostics()` + `ReqLog.dump()`. The owner taps once and pastes; that
  is how to diagnose a failing site without devtools. Do not remove it.
- sniffer.js: media addresses are accepted even with a wrong/missing content
  type; looksApi no longer vetoes a real media path.
- Version 1.3.1, versionCode 5, signed with the same beam.keystore, so it
  installs over 1.3.0.
- Still unverified on hardware: does shouldInterceptRequest see a direct
  `<video src=...>` inside an iframe? Playlists/segments always are seen.


## 1.3.2 (after the owner sent the first real log)
- The log proved: movy.sx serves the film as ~81 signed extension-less addresses
  under sun1.warmsquare.top/fine/s/<token>, one per part. Every part was listed as
  its own film (the "10 same-name mp4s" complaint).
- `Media.keyFor()` gives extension-less addresses an identity of host + 90 chars
  of path, so parts collapse into one film (`parts` count, name "Stream - host").
  `Caster.upsert()` is now the single add/bump path, used by both the page hook
  and the network watcher.
- `Media.forPage(all, seq)` + `Caster.pageSeq`/`setPageUrl`: the list only shows
  films from the page in front of the owner, so a film from the previous page can
  no longer be cast (the "random movie" complaint). Falls back to the whole list
  when the current page has produced nothing.
- `Caster.setPageUrl` is driven by main-frame requests in `noteRequest` and by the
  hook's new `pageUrl` callback (SPA route changes). Do not remove.
- 206 is no longer reported as a refusal in `LocalServer.lastStatusForLog()`.
- Hook reports `m` (muted); a muted clip under 10 minutes gets -30000.
- Still open, needs owner approval and real hardware: no audio (codec or separate
  audio stream, would need remux/convert on the phone) and the TV ignoring DLNA
  stop/pause while stuck buffering.


## 1.3.3 (owner pushed back: "a full movie played")
- The owner is right that the film plays in full in the browser on movy. That does
  not contradict the 81 pieces: the site's player glues them. What was never
  settled is whether ONE address returns the whole film.
- Added `LocalServer.probe(url)` (Range: bytes=0-0, reads Content-Range total) and
  `Caster.probeTop()` (top 3 films). `Bridge.copyLog()` now runs off the UI thread
  and appends "what the site itself says about each address".
- Report header was hardcoded "Beam 1.3.1" through 1.3.2; now 1.3.3.
- NEXT: read the probe line. "size ~1400 MB, ranges yes" = whole film, so the relay
  is at fault, fix the relay. "size a few MB, ranges no" = a piece, and casting
  needs the phone to rebuild the film from pieces (a new capability, needs
  approval). Do not speculate before that line arrives.

## Open points / what is still unverified
- **No real playback test.** No TV, no phone, no emulator here, and the site is
  not reachable from the sandbox. The browser-session channel is the one piece
  that has never run on real hardware.
- If the browser-session fetch is blocked by CORS (a cross-origin CDN that does
  not allow reads), the fallback will report "the film did not start loading
  inside the site either". If the owner sees that, the next step is to fetch the
  first bytes with the WebView's own cookies only (no fetch), or to ask the owner
  which site and inspect its player.
- Subtitles, look editor, tabs, browser: untouched. Do not touch them.
- Owner rules: no features added or removed without asking; ask before any other
  improvement; always deliver a signed installable APK; say what was tested and
  what was not.

## Test harness in this folder (reusable)
- `test/hook_test.js` - runs the real sniffer.js in a fake page against 12 URLs.
- `test/jvm/RankTest.java` - film ranking.
- `test/jvm/RelayTest.java` + `test/stub/` - the relay: proxy URLs, playlist
  rewriting, Range, error words.
- `test/ui_preview.html` - the app UI with a mocked state, for headless Chrome.
