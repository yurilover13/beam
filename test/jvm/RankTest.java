import com.beam.cast.Media;
import java.util.*;

public class RankTest {
    static Media m(String url, long durMs, int h, boolean playing, boolean inTag, int hits) {
        Media x = new Media();
        x.url = url;
        x.durMs = durMs;
        x.h = h;
        x.playing = playing;
        x.inVideoTag = inTag;
        x.hits = hits;
        return x;
    }

    public static void main(String[] a) {
        // what the owner saw: a token HLS first, the real film also present
        List<Media> list = new ArrayList<Media>();
        list.add(m("https://cdn.x/hls/8f3a9c2b7d1e6f5a4b3c2d1e0f9a8b7c/master.m3u8", 0, 0, false, false, 1));
        list.add(m("https://cdn.x/film/One.Missed.Call.2003.1080p.mp4", 6300000, 1080, false, true, 1));
        list.add(m("https://cdn.x/intro.mp4", 12000, 720, false, false, 3));
        list.add(m("https://site/api/get-session-playback-token", 0, 0, false, false, 2));

        Collections.sort(list, new Comparator<Media>() {
            public int compare(Media x, Media y) { return Double.compare(y.score(), x.score()); }
        });
        System.out.println("rank  score      dur        name");
        for (Media x : list) {
            System.out.printf("%-5s %9.0f  %-9s %s%n",
                x.isProgressive() ? "mp4" : x.isHls() ? "hls" : "?",
                x.score(), x.durText(), x.shortName());
        }
        Media first = list.get(0);
        boolean ok = first.isProgressive() && first.url.contains("One.Missed.Call");
        System.out.println(ok ? "\nPASS: the real film file comes first" : "\nFAIL: wrong first card");
        System.exit(ok ? 0 : 1);
    }
}
