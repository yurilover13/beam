package com.beam.cast;
public class Net {
    public static String wifiIp(android.content.Context c) { return "192.168.1.50"; }
    public static String localIp() { return "192.168.1.50"; }
    public static String urlEncode(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }
}
