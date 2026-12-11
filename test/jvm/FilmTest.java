import com.beam.cast.Media;
import java.util.*;

/** One film, not thirty; and the right film for the page you are on. */
public class FilmTest {
    static int pass = 0, fail = 0;
    static void check(String name, boolean ok, String detail) {
        if (ok) { pass++; System.out.println("ok   " + name + (detail.isEmpty() ? "" : "  -> " + detail)); }
        else { fail++; System.out.println("FAIL " + name + "  -> " + detail); }
    }

    static Media m(String url, int pageSeq, long durMs, int w, int h, boolean playing, boolean muted) {
        Media x = new Media();
        x.url = url;
        x.key = Media.keyFor(url);
        x.pageSeq = pageSeq;
        x.durMs = durMs;
        x.w = w;
        x.h = h;
        x.playing = playing;
        x.muted = muted;
        return x;
    }

    public static void main(String[] a) {
        String base = "https://sun1.warmsquare.top/fine/s/ma9yIsUHLd1oEUKmveBRD1-EY3o6Tou6NuvgGgwt4PR_Jw1sDXCcDZ_hwQfEalYQrMQ2Vh0jP9rT2Rft3h88HDT8ZFrkx-O9KpB8K4ZH5-YwCzD4_eADalk_f_wpPxrd";
        String[] parts = {"HoD_YW3yr0GA_XJrfU4NIiBXK3ecsACISbjw_", "QcZwgDfpsqLUYg2nyDa8P9ksOSmCD40hyAbV4",
                "Ud1Kal6oYER9Z9K1ENnDGCnChzuCRTPlH6qV0", "WR2aGcyBmDD8WZQ-q23FwtWP0bImKrMyax-c4"};

        // 1. many signed parts are one film
        Set<String> keys = new HashSet<String>();
        for (String p : parts) keys.add(Media.keyFor(base + p));
        check("four parts share one identity", keys.size() == 1, keys.size() + " key(s)");

        // 2. two films on the same host stay two films
        String other = "https://sun1.warmsquare.top/fine/s/ZZZZdifferentfilmAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
        check("a different film stays separate", !Media.keyFor(base + parts[0]).equals(Media.keyFor(other)), "");

        // 3. real files are never merged with anything
        String f1 = "https://cdn.x/One.Missed.Call.2003.1080p.mp4";
        String f2 = "https://cdn.x/One.Missed.Call.2003.720p.mp4";
        check("two mp4s keep their own identity", !Media.keyFor(f1).equals(Media.keyFor(f2)), "");
        check("an mp4 keeps its whole address", Media.keyFor(f1).equals(f1), Media.keyFor(f1));

        // 4. a stream part is shown as a stream, not a 46 character token
        Media stream = m(base + parts[0], 2, 0, 0, 0, false, false);
        stream.parts = 30;
        check("readable name for a stream", stream.shortName().startsWith("Stream"), stream.shortName());
        check("meta says how many parts", stream.meta().contains("30 parts"), stream.meta());
        check("an mp4 keeps its file name", m(f1, 1, 6300000, 1920, 1080, true, false).shortName().equals("One.Missed.Call.2003.1080p.mp4"), m(f1,1,1,1,1,true,false).shortName());

        // 5. the list follows the page: the film of the page you are on wins
        Media oldFilm = m(f1, 1, 6300000, 1920, 1080, true, false);
        List<Media> all = new ArrayList<Media>(Arrays.asList(oldFilm, stream));
        List<Media> now = Media.forPage(all, 2);
        check("only the current page is listed", now.size() == 1 && now.get(0) == stream, now.size() + " item(s)");
        check("an older film cannot be picked", now.get(0).url.startsWith("https://sun1.warmsquare.top"), now.get(0).shortName());

        // 6. never empty: before the new page produces anything, the old list shows
        List<Media> before = Media.forPage(new ArrayList<Media>(Arrays.asList(oldFilm)), 2);
        check("the list is not empty on a fresh page", before.size() == 1, before.size() + " item(s)");

        // 7. a muted two minute clip is a preview, not the film
        Media film = m(f1, 3, 6300000, 1920, 1080, true, false);
        Media preview = m("https://cdn.x/trailer-of-other-film.mp4", 3, 120000, 1920, 1080, true, true);
        check("the film outranks a muted preview", film.score() > preview.score(),
                "film " + (long) film.score() + " vs preview " + (long) preview.score());

        // 8. a real film still beats a token stream on the same page
        Media s2 = m(base + parts[1], 3, 0, 0, 0, false, false);
        check("a real file beats a stream", film.score() > s2.score(), "film " + (long) film.score() + " vs stream " + (long) s2.score());

        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }
}
