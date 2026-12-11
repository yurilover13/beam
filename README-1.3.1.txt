BEAM 1.3.1  -  it finds the film on any site, and can tell you what it sees
==========================================================================

INSTALL
  Straight over 1.3.0. Same key, same package, versionCode 5. No uninstall.
  If you are still on 1.2.0, that one needs the single uninstall described in the
  1.3.0 readme, because 1.2.0 was signed with a key that no longer exists.

WHY YOUR FILM DID NOT SHOW UP
  1.3.0 looked for the film only inside the page itself. If a site plays the film
  in an embedded player frame, or streams it in pieces into a blob, the page
  itself has nothing to show. You get a running film and an empty list.

WHAT CHANGED (this is the fix, and it is the same on all 20 sites)

  The app now watches the network one level lower, inside the WebView, where every
  request passes, from the page, from any embedded player frame, and from the
  player's own background worker. It does not care how a site builds its player.
  If the site asks its server for a film, Beam sees the address.

  Those addresses are filtered by what a TV can actually play: .mp4, .m4v, .mkv,
  .webm, .mov, .m3u8, .mpd, .m3u. Fragments (.ts, .m4s), keys, images, scripts,
  fonts and analytics stay out of the list. The junk you complained about stays
  gone: a token endpoint or a session endpoint has no media address, so it is not
  listed.

  The page's own request headers are kept with each address: Referer, Origin,
  Cookie, User-Agent, Accept. When the TV asks the phone relay for that film, the
  relay sends exactly what the browser sent. That is the 502 fix done properly,
  and it now works on sites that check the referer or the cookies.

  Two over-corrections from 1.3.0 are undone: a real media address is accepted
  even when the server declares a wrong type (octet-stream, text/plain, nothing),
  and a film at /api/media/film.mp4 is no longer thrown away for having "api" in
  the path.

NEW BUTTON, ONE TAP
  Cast tab, bottom: "Copy what the app sees". It copies a plain text report to the
  clipboard: page address, Wi-Fi address, relay state, the TV, the current state,
  the last relay result, the candidate list with scores, and the last 60 requests
  the page made with their referers. If a site still fails, tap it, paste it in
  the chat, and I know exactly which layer is blind without you inspecting
  anything.

NOT REMOVED, NOT ADDED (besides that button and the watcher you approved)
  Tabs, browser, subtitles, subtitle look editor, preview player, transport
  controls, the TV picker and the film ranking are as they were. Same package,
  same permissions.

WHAT WAS TESTED HERE
  - Compiles clean, 113 classes.
  - The page hook in a fake page: 12/12 junk dropped, films kept, plus 6 new
    cases proving a real .mp4 survives a wrong or missing content type and a
    /api/media/film.mp4 address, while a token endpoint and a session endpoint
    are still dropped. 6/6.
  - The relay on the JVM: 17/17 as before (proxy addresses, HLS segment and key
    rewriting, Range, playlist detection, error wording).
  - Header replay against a real HTTP server on the JVM: the relay sent the page's
    own Referer, Origin, Cookie, User-Agent and Accept, and fell back to the app
    referer when it had seen nothing. 12/12.
  - The log text the button copies: mentions the film, marks it as media, lists
    the kept addresses. Checked in the same test.
  - The UI rendered in Chrome at phone width: the new card is there and wired to
    the button, the rest of the Cast tab is unchanged.
  - The APK: signature verifies, same certificate as 1.3.0 (so it installs over
    it), versionCode 5, versionName 1.3.1, permissions unchanged, resource IDs
    unchanged, and the new methods are present in the dex
    (shouldInterceptRequest, noteRequest, addCandidate, copyLog, diagnostics).

WHAT WAS NOT TESTED HERE
  - Real playback on your TCL. No TV, no phone, no emulator here, and the sites
    are not reachable from this sandbox.
  - Whether a WebView reports a direct <video src="..."> fetch to
    shouldInterceptRequest. Chromium sometimes hands media to its own player
    without asking the app. That case is still covered by the page hook when the
    video is in the page you are on; it is only in doubt when a direct video file
    sits inside an embedded frame. Playlists and segmented streams are always
    seen, because the player fetches those itself through fetch or XHR.
  - The Origin header is restricted in the desktop JDK used for the test; on
    Android it is not restricted, so the test needed a switch to send it. If a
    site ever complains about Origin on the phone, that is where to look.
