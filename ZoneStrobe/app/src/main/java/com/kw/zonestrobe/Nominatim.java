package com.kw.zonestrobe;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Nominatim implements Geocoder {

    private static final String USER_AGENT = "ZoneStrobe/1.0 (personal use)";
    private static final int TIMEOUT_MS = 5000;
    private static final double VIEWBOX_MILES = 10.0;
    private static final double FALLBACK_RADIUS_MILES = 25.0;

    // ConcurrentHashMap: read from the caller's thread, written from the executor thread.
    private final Map<String, LatLng> cache = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void lookup(String name, double refLat, double refLng, Callback callback) {
        LatLng cached = cache.get(name);
        if (cached != null) {
            callback.onResult(cached);
            return;
        }
        executor.submit(() -> {
            try {
                LatLng result = fetchBounded(name, refLat, refLng);
                if (result == null) result = fetchUnbounded(name, refLat, refLng);
                if (result != null) {
                    cache.put(name, result);
                    callback.onResult(result);
                } else {
                    callback.onFailure();
                }
            } catch (Exception e) {
                callback.onFailure();
            }
        });
    }

    // Call from StrobeService.onDestroy() so the background thread doesn't outlive the service.
    public void shutdown() {
        executor.shutdownNow();
    }

    static String buildUrl(String name, double refLat, double refLng, boolean bounded) {
        try {
            String q = URLEncoder.encode(name, StandardCharsets.UTF_8.name());
            double milesPerDegLat = 69.0;
            double milesPerDegLng = 69.0 * Math.cos(Math.toRadians(refLat));
            double dLat = VIEWBOX_MILES / milesPerDegLat;
            double dLng = VIEWBOX_MILES / milesPerDegLng;
            double lon1 = refLng - dLng, lon2 = refLng + dLng;
            double lat1 = refLat + dLat, lat2 = refLat - dLat;
            StringBuilder sb = new StringBuilder("https://nominatim.openstreetmap.org/search?q=")
                    .append(q).append("&format=json&limit=5");
            if (bounded) {
                sb.append("&viewbox=").append(lon1).append(',').append(lat1)
                        .append(',').append(lon2).append(',').append(lat2)
                        .append("&bounded=1");
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private LatLng fetchBounded(String name, double refLat, double refLng) throws Exception {
        String body = httpGet(buildUrl(name, refLat, refLng, true));
        return parseNearest(body, refLat, refLng, Double.MAX_VALUE);
    }

    private LatLng fetchUnbounded(String name, double refLat, double refLng) throws Exception {
        String body = httpGet(buildUrl(name, refLat, refLng, false));
        return parseNearest(body, refLat, refLng, FALLBACK_RADIUS_MILES);
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        } finally {
            conn.disconnect();
        }
        return sb.toString();
    }

    // Pure parsing — no network, no Android — safe to unit test directly.
    static LatLng parseNearest(String jsonArrayText, double refLat, double refLng, double maxMiles) {
        LatLng best = null;
        double bestDist = Double.MAX_VALUE;
        try {
            JSONArray arr = new JSONArray(jsonArrayText);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                double lat = Double.parseDouble(obj.getString("lat"));
                double lon = Double.parseDouble(obj.getString("lon"));
                double d = Geo.haversineMiles(refLat, refLng, lat, lon);
                if (d < bestDist) { bestDist = d; best = new LatLng(lat, lon); }
            }
        } catch (Exception e) {
            return null;
        }
        if (best != null && bestDist <= maxMiles) return best;
        return null;
    }
}
