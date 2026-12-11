import com.beam.cast.LocalServer;
import com.sun.net.httpserver.*;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;

/** Does the probe tell a whole film from a piece? */
public class ProbeTest {
    static int pass = 0, fail = 0;
    static void check(String name, boolean ok, String detail) {
        if (ok) { pass++; System.out.println("ok   " + name + "  -> " + detail); }
        else { fail++; System.out.println("FAIL " + name + "  -> " + detail); }
    }

    public static void main(String[] a) throws Exception {
        HttpServer srv = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // a whole film: honours ranges, tells the total
        srv.createContext("/whole.mp4", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                x.getResponseHeaders().add("Content-Type", "video/mp4");
                x.getResponseHeaders().add("Content-Range", "bytes 0-0/1468006400");
                x.sendResponseHeaders(206, 1);
                OutputStream os = x.getResponseBody(); os.write('X'); os.close();
            }
        });
        // a piece: ignores the range, four megabytes only
        srv.createContext("/piece", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                x.getResponseHeaders().add("Content-Type", "video/mp4");
                byte[] b = new byte[4194304];
                x.sendResponseHeaders(200, b.length);
                OutputStream os = x.getResponseBody(); os.write(b); os.close();
            }
        });
        // a refusal
        srv.createContext("/gone", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                byte[] b = "no".getBytes();
                x.sendResponseHeaders(403, b.length);
                OutputStream os = x.getResponseBody(); os.write(b); os.close();
            }
        });
        srv.start();
        int port = srv.getAddress().getPort();
        String base = "http://127.0.0.1:" + port;

        LocalServer s = LocalServer.I;
        Field ctx = LocalServer.class.getDeclaredField("ctx");
        ctx.setAccessible(true);
        ctx.set(s, null);

        String whole = s.probe(base + "/whole.mp4");
        check("whole film is reported as whole", whole.contains("1400 MB"), whole);
        check("whole film says it supports ranges", whole.contains("ranges yes"), whole);
        check("whole film reports its type", whole.contains("video/mp4"), whole);

        String piece = s.probe(base + "/piece");
        check("a piece is reported as small", piece.contains("4 MB"), piece);
        check("a piece says it ignored the range", piece.contains("ranges no"), piece);

        String gone = s.probe(base + "/gone");
        check("a refusal is reported plainly", gone.contains("status 403"), gone);

        srv.stop(0);
        System.out.println("\n" + pass + " passed, " + fail + " failed");
        System.exit(fail == 0 ? 0 : 1);
    }
}
