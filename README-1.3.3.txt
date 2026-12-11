BEAM 1.3.3  -  the report now asks the site itself
==================================================

INSTALL
  Straight over 1.3.2. Same key, versionCode 7. No uninstall.

WHY THIS BUILD EXISTS
  You are right: the film does play in full in the browser on movy, so the film is
  there and the site does serve it. Nothing I said denies that. What is still open
  is a narrower question, and I am not going to guess at it again:

    Does one of those addresses return the whole film, or only a piece?

  The browser plays the film because the site's own player fetches all 81 pieces
  and glues them together. The TV cannot do that. If one address is the whole
  film, casting should work and the fault is in my relay. If each address is only
  a piece, no app can point a TV at it.

  So the app now asks the site directly and prints the answer.

WHAT CHANGED (one thing only)
  "Copy what the app sees" now also asks the site about the first three addresses
  it found, one byte each, and adds a section to the report:

    --- what the site itself says about each address ---
    1) Stream - sun1.warmsquare.top  81 parts
       status 206, type video/mp4, size 1400 MB (1468006400 bytes), ranges yes

  "size 1400 MB, ranges yes" means it is the whole film and my relay is at fault.
  "size 4 MB, ranges no" means it is one piece of 81, and the film only exists
  inside the site's player.

  The button now says "Checking the film addresses..." while it works, because it
  has to talk to the site first, then it copies.

NOT CHANGED
  No new screens, no new buttons, no permissions, no change to casting, tabs,
  subtitles, look editor, browser, TV picker or relay. The report header now says
  1.3.3 instead of 1.3.1, which was wrong in 1.3.2.

WHAT WAS TESTED HERE
  - Compiles clean.
  - New probe: 6/6 against a real HTTP server. A server that honours ranges and
    reports a 1400 MB total is reported as "size 1400 MB, ranges yes". A server
    that ignores ranges and sends 4 MB is reported as "size 4 MB, ranges no". A
    refusal is reported as "status 403 (refused)".
  - Existing: page hook 12/12, relay 17/17, header replay 12/12, film identity and
    page scoping 12/12.
  - APK: signature verifies, same certificate as before, versionCode 7,
    versionName 1.3.3, probe and probeTop present in the dex.

WHAT WAS NOT TESTED HERE
  - Anything on your phone or TV, and nothing against movy or warmsquare, which do
    not resolve from this sandbox.
  - Whether the probe line will say "whole film" or "a piece" for your site. That
    is exactly what the next report tells us, and it is the last unknown.
