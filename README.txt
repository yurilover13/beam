BEAM 1.2.0  -  the casting is back, and the TV can actually fetch the film
===========================================================================

INSTALL  (read this line first)
  1. Uninstall Beam 1.1.0.  This build is signed with a fresh Beam key, so
     Android will refuse to install it over 1.1.0 ("App not installed").
     Uninstalling clears the saved site and subtitle look, nothing else.
  2. Copy Beam-1.2.0.apk to the phone, tap it, allow "install unknown apps".
  3. Open Beam, tap the "No TV" pill at the top right, pick your TCL.

WHAT WAS WRONG, AND WHAT CHANGED
--------------------------------

1. There was no way to pick the TV any more.
   1.1.0 dropped the Setup tab and left only a small "No TV" label, and the
   label's "device list" was a text toast. Now there is a real "Cast to" sheet:
     - the pill in the header opens it,
     - every TV it finds is listed with its name, type and IP,
     - tap one and it connects (the current one is marked "Connected"),
     - "Scan" looks again,
     - "Add a TV by IP" if discovery misses your TV.
   The now-playing card also shows a "Choose your TV" button while no TV is
   picked, and tapping a film with no TV selected opens the sheet instead of
   doing nothing.
   While you are browsing the site, the phone's top bar has a new "TV" button
   that opens the same picker (as a normal Android dialog), so you do not have
   to leave the site to connect.

2. "It connects, the icon appears on the TV, but nothing plays."
   The relay the TV reads from was being advertised on the wrong address. The
   phone picked the first private IPv4 address it found, and on a phone with
   mobile data on that is a 10.x address from the SIM, which the TV can never
   reach. So the TV got a URL it could not open and sat on "buffering".
   Now:
     - the relay address is taken from the Wi-Fi interface only,
     - the relay is bound properly and self-tested on that address,
     - the whole proxy was rewritten: real HTTP/1.1 responses, correct
       Content-Length (with a second probe when the host answers chunked),
       Range passed through and answered with 206 + Content-Range, Referer,
       User-Agent and the site's cookies forwarded, HLS playlists rewritten so
       every segment also goes through the phone, HEAD and OPTIONS answered,
       and a clear 502 instead of a hang when the site itself refuses.
     - the real runtime from the page is now sent to the TV, so it can start,
       seek and show a timeline instead of "unknown".
     - if the TV is already running something else (or a dead session), Beam
       now stops it and launches its player; before, the launch was refused
       and nothing happened.
     - if the TV has not started after 4 seconds, Beam pulls a couple of bytes
       through the relay itself: a dead or blocked stream is named in seconds
       ("The site refused the stream (403)") instead of hanging on buffering,
       and it retries the direct link automatically.
     - the 15 second watchdog is still there as the last resort.

3. Finding the film itself
   The page hook already ranked the real <video> by length and pushed intros,
   trailers, ads and samples down. It now also:
     - treats direct .mp4 / .mkv / .webm / .m3u8 / .mpd links on the page as
       candidates, not only the player's own requests,
     - ignores HLS fragments (.ts, .m4s, .aac, .key) so the list is the film,
       not 300 segments.
   The first card is tagged FILM and the button under it casts that one.

NOT REMOVED, NOT ADDED
  Nothing was taken out. The tabs are still Cast / Browse / Subs, subtitles,
  sync, the look editor and the site browser all work as before. The only new
  UI is the TV picker you asked for and the "TV" button while browsing.

HOW TO CAST
  Browse -> open the site -> open the film -> press play once on the page.
  Tap the "No TV" pill (or "Choose your TV"), pick the TCL.
  Back on Cast the film is at the top: tap "Cast <film>".
  If nothing is listed, the site is not serving a plain MP4/HLS the phone can
  see; try another source on the same page from the list.

WHAT I VERIFIED
  - it compiles from the recovered source of your 1.1.0 (not a remake),
  - dex builds, the APK is zipaligned and signed (v1 + v2 + v3, verified),
  - package com.beam.cast, versionName 1.2.0, versionCode 3, minSdk 21,
    targetSdk 34, same permissions as before,
  - resource IDs in the rebuilt APK match the compiled code,
  - the new UI rendered headless with no JS errors: the sheet lists both TVs,
    the selected one is marked, tapping one connects, "Choose your TV" appears
    when no TV is set, and tapping a film with no TV opens the sheet,
  - the page hook and the UI script both parse clean.
WHAT I COULD NOT VERIFY
  - real playback on your TCL: there is no TV and no emulator in this sandbox.
  If anything still fails, tell me exactly what the TV shows and which step
  the Cast tab is stuck on ("Opening the TV" / "Sending the film" / "Problem"),
  and that narrows it to one layer immediately.

BUILD
  javac -> d8 -> apktool (aapt2) -> zipalign -> apksigner, see build.sh.
