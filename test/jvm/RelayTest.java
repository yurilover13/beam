import com.beam.cast.LocalServer;
import java.lang.reflect.*;

public class RelayTest {
    static int pass = 0, fail = 0;

    static void check(String name, boolean ok, String detail) {
        if (ok) { pass++; System.out.println("ok   " + name + (detail.isEmpty() ? "" : "  -> " + detail)); }
        else { fail++; System.out.println("FAIL " + name + "  -> " + detail); }
    }

    public static void main(String[] a) throws Exception {
        LocalServer s = LocalServer.I;
        Field port = LocalServer.class.getDeclaredField("port");
        port.setAccessible(true);
        port.setInt(s, 8777);

        // base + proxy url
        String base = s.base();
        check("relay base address", "http://192.168.1.50:8777".equals(base), String.valueOf(base));

        String p = s.proxyUrl("https://cdn.x/film/a.mp4?t=1", "https://movy.site/film/x");
        check("proxy url wraps the film", p.startsWith("http://192.168.1.50:8777/p?u=") && p.contains("r=https"), p);

        // already-proxied urls must not be wrapped twice
        check("no double wrapping", s.proxyUrl(p, "r").equals(p), s.proxyUrl(p, "r"));

        // playlist rewriting
        Method rw = LocalServer.class.getDeclaredMethod("rewritePlaylist", String.class, String.class, String.class);
        rw.setAccessible(true);
        String playlist = "#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-KEY:METHOD=AES-128,URI=\"key.bin\"\n"
                + "#EXTINF:6.0,\nseg0.ts\n#EXTINF:6.0,\n/sub/seg1.ts\n#EXT-X-ENDLIST\n";
        String out = (String) rw.invoke(s, playlist, "https://cdn.x/hls/master.m3u8", "https://movy.site/film/x");
        check("segments go through the phone",
                out.contains("8777/p?u=https%3A%2F%2Fcdn.x%2Fhls%2Fseg0.ts"), firstLineWith(out, "seg0"));
        check("absolute segment resolved",
                out.contains("8777/p?u=https%3A%2F%2Fcdn.x%2Fsub%2Fseg1.ts"), firstLineWith(out, "seg1"));
        check("key URI rewritten",
                out.contains("#EXT-X-KEY") && out.contains("8777/p?u=https%3A%2F%2Fcdn.x%2Fhls%2Fkey.bin"), firstLineWith(out, "KEY"));
        check("tags preserved", out.contains("#EXT-X-ENDLIST") && out.contains("#EXTINF:6.0,"), "");

        // range parsing
        Method pr = LocalServer.class.getDeclaredMethod("parseRange", String.class);
        pr.setAccessible(true);
        long[] r1 = (long[]) pr.invoke(null, "bytes=0-1");
        check("range bytes=0-1", r1 != null && r1[0] == 0 && r1[1] == 1, r1 == null ? "null" : r1[0] + "-" + r1[1]);
        long[] r2 = (long[]) pr.invoke(null, "bytes=1048576-");
        check("range open ended", r2 != null && r2[0] == 1048576L && r2[1] == -1L, r2 == null ? "null" : r2[0] + "-" + r2[1]);
        check("no range", pr.invoke(null, (Object) null) == null, "");

        // plain words for the owner
        check("403 in words", LocalServer.words(403, "u").contains("only lets its own page"), LocalServer.words(403, "u"));
        check("404 in words", LocalServer.words(404, "u").contains("expired"), LocalServer.words(404, "u"));
        check("502 in words", LocalServer.words(502, "u").contains("server answered with an error"), LocalServer.words(502, "u"));
        check("no status in words", LocalServer.words(0, "u").contains("could not reach"), LocalServer.words(0, "u"));

        // playlist detection
        Method ip = LocalServer.class.getDeclaredMethod("isPlaylist", String.class, String.class);
        ip.setAccessible(true);
        check("m3u8 by extension", (Boolean) ip.invoke(s, "https://x/a.m3u8?t=1", null), "");
        check("m3u8 by content type", (Boolean) ip.invoke(s, "https://x/stream", "application/vnd.apple.mpegurl"), "");
        check("mp4 is not a playlist", !(Boolean) ip.invoke(s, "https://x/a.mp4", "video/mp4"), "");

        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }

    static String firstLineWith(String text, String needle) {
        for (String l : text.split("\n")) if (l.contains(needle)) return l.length() > 150 ? l.substring(0, 150) + "..." : l;
        return "not found";
    }
}
