import com.beam.cast.LocalServer;
import com.beam.cast.ReqLog;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.lang.reflect.*;
import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Does the relay replay the headers the page itself used? */
public class HeaderTest {
    static int pass = 0, fail = 0;

    static void check(String name, boolean ok, String detail) {
        if (ok) { pass++; System.out.println("ok   " + name + (detail.isEmpty() ? "" : "  -> " + detail)); }
        else { fail++; System.out.println("FAIL " + name + "  -> " + detail); }
    }

    public static void main(String[] a) throws Exception {
        final AtomicReference<Map<String, List<String>>> seen = new AtomicReference<Map<String, List<String>>>();
        HttpServer srv = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        srv.createContext("/film.mp4", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                seen.set(new HashMap<String, List<String>>(x.getRequestHeaders()));
                byte[] b = "ok".getBytes();
                x.sendResponseHeaders(200, b.length);
                OutputStream os = x.getResponseBody();
                os.write(b);
                os.close();
            }
        });
        srv.start();
        int port = srv.getAddress().getPort();
        String url = "http://127.0.0.1:" + port + "/film.mp4";

        LocalServer s = LocalServer.I;
        Field ctx = LocalServer.class.getDeclaredField("ctx");
        ctx.setAccessible(true);
        ctx.set(s, null);

        Method open = LocalServer.class.getDeclaredMethod("open", String.class, String.class, String.class, int.class);
        open.setAccessible(true);

        // 1. no capture: falls back to the app's own referer
        open.invoke(s, url, "", "", 0);
        Map<String, List<String>> h1 = seen.get();
        check("fallback referer used", str(h1, "Referer").contains("movy.site"), str(h1, "Referer"));
        check("user agent sent", str(h1, "User-Agent").length() > 0, str(h1, "User-Agent"));

        // 2. captured headers win
        Map<String, String> pageHeaders = new HashMap<String, String>();
        pageHeaders.put("Referer", "https://player.example/embed/abc");
        pageHeaders.put("Origin", "https://player.example");
        pageHeaders.put("Cookie", "sid=SECRET123; pref=hu");
        pageHeaders.put("User-Agent", "Mozilla/5.0 (Linux; Android 13) PlayerUA");
        pageHeaders.put("Accept", "video/webm,video/mp4,*/*");
        ReqLog.note(url, "GET", pageHeaders, true);

        ReqLog.Req got = ReqLog.forUrl(url);
        check("capture stored", got != null && got.cookie.contains("SECRET123"), got == null ? "null" : got.cookie);
        check("header lookup is case insensitive", ReqLog.forUrl(url).referer.contains("player.example"), ReqLog.forUrl(url).referer);

        open.invoke(s, url, "", "", 0);
        Map<String, List<String>> h2 = seen.get();
        check("referer from the page", str(h2, "Referer").equals("https://player.example/embed/abc"), str(h2, "Referer"));
        check("origin from the page", str(h2, "Origin").equals("https://player.example"), str(h2, "Origin"));
        check("cookie from the page", str(h2, "Cookie").contains("SECRET123"), str(h2, "Cookie"));
        check("user agent from the page", str(h2, "User-Agent").contains("PlayerUA"), str(h2, "User-Agent"));
        check("accept from the page", str(h2, "Accept").contains("video/webm"), str(h2, "Accept"));

        // 3. the log text the copy button hands over
        String dump = ReqLog.dump(50);
        check("log mentions the film", dump.contains("film.mp4"), "");
        check("log marks media", dump.contains("[MEDIA]"), "");
        check("log lists media kept", dump.contains("media addresses kept"), "");

        srv.stop(0);
        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }

    static String str(Map<String, List<String>> h, String k) {
        if (h == null) return "";
        for (Map.Entry<String, List<String>> e : h.entrySet()) {
            if (e.getKey().equalsIgnoreCase(k) && e.getValue() != null && !e.getValue().isEmpty()) {
                return e.getValue().get(0);
            }
        }
        return "";
    }
}
