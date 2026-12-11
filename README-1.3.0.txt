BEAM 1.3.0  -  you pick the TV, the list is films only, and casting tells you why
================================================================================

INSTALL  (read this first)
  1. This build had to be signed with a new key, because the signing key from the
     1.2.0 session lived in a sandbox that no longer exists and your zip only had
     the APK. Android will refuse it over 1.2.0, so this ONE time: uninstall Beam,
     then install Beam-1.3.0.apk.
  2. beam.keystore is inside this zip. Keep it. Every future build signed with it
     installs straight over the top, no uninstalling, ever again.
  3. Uninstalling clears the saved site address and the subtitle look. Nothing else.

WHAT CHANGED  (the four things you reported)

1. You choose the TV, like a Bluetooth app.
   - Beam no longer connects to whatever it finds first.
   - On launch it reconnects only the TV you used last time, and the pill at the
     top shows its name.
   - The pill (or the "TV" button while browsing) opens the list: every TV found,
     the last one used is at the top marked "last used", tap one to connect.
   - First run with no TV picked: the pill says "Choose TV", and pressing Cast
     opens the list instead of doing nothing.
   - Bug fixed: every TV used to be listed twice. Now once.

2. The list is films, and the real film file is first.
   - Only real media gets listed: the page hook now checks the response type of
     every request. Videos and playlists pass, everything else (API calls, images,
     scripts, fragments) is dropped before it reaches the app.
   - Ranking: a plain film file (.mp4/.mkv/.webm/.mov) now beats an HLS playlist
     when both are on the page, and a token-looking manifest (long random name,
     no film name) is pushed below real files and never labelled FILM.
   - "On the page" no longer shows "get session playback token", "collect",
     numbers or any other string that is not a film.

3. The 502, and what Beam does about it.
   The relay used to fetch the film with a bare Java HTTP request and the wrong
   Referer (it sent the CDN's own address instead of the page you were on). That
   is why the site refused it. Now:
   - the real page address is used as Referer, plus Origin, the same user agent as
     the browser, and the site's cookies for that exact URL;
   - redirects are followed by hand, so cookies set along the way are kept;
   - if the site still refuses, Beam fetches the film inside the site's own
     browser session (the same session that plays it on your phone) and hands
     those bytes to the TV. That is the part that gets around a session-bound
     link;
   - if both fail, the Cast tab shows a card "Why it did not play" with the real
     reason in plain words (403 = the site only lets its own page read it,
     404 = the link expired, 5xx = the site's own server failed), instead of a
     bare 502.
   - HLS playlists and their keys/segments are rewritten through the phone, so a
     playlist works the same way as a single file.

4. No delay when you press Cast.
   The old build ran a blocking reachability test on the tap. It is gone: the tap
   sends the film to the TV immediately and the checks happen in the background.

NOT REMOVED, NOT ADDED
  Nothing was taken out and no feature was added. Tabs, subtitles, the subtitle
  look editor, the browser, the preview player and the transport controls are
  exactly as they were. Version 1.3.0, versionCode 4, same package com.beam.cast,
  same permissions.

WHAT WAS TESTED HERE
  - The project compiles: 111 classes, no errors.
  - The page hook, run in a fake page against 12 URLs: the junk endpoints
    ("get session playback token", "collect", api/session/..., .ts fragments,
    images, scripts) are all dropped; the .mp4, the extension-less stream served
    as video, both playlists and the .srt are kept. 12/12.
  - Film ranking on the JVM: token HLS first, real .mp4 second, intro, junk API
    string -> the .mp4 comes first. Pass.
  - The relay on the JVM: base address, proxy URLs (no double wrapping), HLS
    playlist rewriting (relative and absolute segments, key URI, tags kept),
    Range parsing, playlist detection, and the plain-words error text. 17/17.
  - The UI rendered in a real browser at 390x844 with a mocked state: the Cast tab
    with the "Why it did not play" card, the film card, and the TV picker with the
    last TV at the top. No JS errors.
  - The APK: signature verifies (v1+v2+v3), manifest package com.beam.cast
    versionCode 4 versionName 1.3.0, minSdk 21 targetSdk 34, permissions
    unchanged, resource IDs unchanged (0x7f010000 / 0x7f020000 / 0x7f030000 /
    0x7f040000), new methods present in the dex.

WHAT WAS NOT TESTED HERE
  Real playback on your TCL. There is no TV, no phone and no emulator in this
  sandbox, and the streaming site is not reachable from here. So the browser-
  session fallback and the TV's own reaction are untested on real hardware.
  If a film still does not start, the Cast tab now says why: tell me that
  sentence and I know which layer failed.
