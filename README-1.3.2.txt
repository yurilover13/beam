BEAM 1.3.2  -  one film, the right film
=======================================

INSTALL
  Straight over 1.3.1. Same key, versionCode 6. No uninstall.

WHAT YOUR LOG SHOWED (movy.sx, One Missed Call)
  - The site never asks for one film address. It asked for the film 81 times from
    sun1.warmsquare.top/fine/s/<very long signed token>, a different token each
    time, no file extension anywhere. Those are pieces of one film, and Beam
    listed every piece as a separate film. That is the "10 mp4s with the same
    name, so long I cannot see the end".
  - The 206 you saw is not a refusal. 206 is the normal answer when the TV asks
    for a byte range. The wording in the report was wrong. Fixed.
  - On 7movies the film that started was another film. Beam kept the films it
    found on the page you were on before, so the highest scoring one from the
    previous film page could be cast while you were looking at the new one.

WHAT CHANGED

  1. Pieces of one film are one film. An address with no file extension is
     identified by its host plus a long prefix of its path, so the 81 signed
     pieces on movy collapse into a single entry called
     "Stream - sun1.warmsquare.top" with "81 parts" in the meta line. Real files
     (.mp4, .mkv, .m3u8 ...) are never merged with anything.

  2. The list belongs to the page in front of you. Every film carries the page it
     was found on, and only films from the current page are listed and picked.
     The film from the previous page can no longer win. If the new page has not
     produced anything yet, the old list stays visible so the screen is never
     empty for no reason.

  3. A muted clip under ten minutes is treated as a preview and pushed down, so a
     trailer cannot beat the film.

  4. The report now says which page you were on, how many parts a stream has, the
     byte range of each request, and which requests were the page itself. A 206
     is reported as a normal answer, not a refusal.

NOT CHANGED
  Tabs, browser, subtitles, subtitle look editor, preview player, transport
  controls, TV picker, relay, header replay, the copy button. No new screens.
  No permissions added.

WHAT WAS TESTED HERE
  - Compiles clean.
  - New: 12/12 on film identity and page scoping. Four signed parts of one film
    share one identity; a different film on the same host stays separate; two
    .mp4 files stay separate; an .mp4 keeps its whole address; a stream is named
    "Stream - sun1.warmsquare.top" with "30 parts"; the film of the page you are
    on is the only one listed and the only one pickable; a fresh page never shows
    an empty list; a real film outranks a muted preview; a real film outranks a
    stream.
  - Existing: page hook 12/12, relay 17/17, header replay 12/12 against a real
    HTTP server.
  - UI rendered at phone width with a single merged stream entry: name and meta
    read correctly, nothing else moved.
  - APK: signature verifies, same certificate as 1.3.0 and 1.3.1, versionCode 6,
    versionName 1.3.2, new methods present in the dex.

WHAT WAS NOT TESTED HERE
  - Anything on the TV. No TV, no phone, no emulator, and the sites do not
    resolve from this sandbox.
  - Whether one of those signed pieces is the whole film. If it is only a piece,
    the TV gets a piece and will stall, and no app change can fix that without
    fetching every piece and rebuilding the film on the phone first.

THE TWO THINGS I CANNOT FIX FROM HERE, HONESTLY
  - No audio. Beam hands the TV the file exactly as the site serves it. A TCL
    player shows picture and no sound when the audio track is AC3, E-AC3, DTS or
    5.1, which is common in these releases, and also when the site sends picture
    and sound as two separate streams and only the picture stream has an address
    a TV can open. Fixing that needs the phone to convert or remux the film
    before sending it, which is a new capability, not a bug fix. Your call.
  - The TV ignoring stop and pause. Those are DLNA commands sent to the TV. When
    the TV is stuck buffering a piece it cannot use, it stops answering, and then
    nothing lands. It is the same underlying problem as the missing audio: the
    file the TV got is not a file it can play properly.
