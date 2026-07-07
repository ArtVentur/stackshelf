package com.kw.zonestrobe;

import java.util.List;

public class Geo {
    private static final double EARTH_RADIUS_MI = 3958.8;

    public static double haversineMiles(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_MI * c;
    }

    public static boolean pointInPolygon(double lat, double lng, List<LatLng> polygon) {
        boolean inside = false;
        int n = polygon.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            LatLng pi = polygon.get(i);
            LatLng pj = polygon.get(j);
            boolean intersects = ((pi.lat > lat) != (pj.lat > lat))
                    && (lng < (pj.lng - pi.lng) * (lat - pi.lat) / (pj.lat - pi.lat) + pi.lng);
            if (intersects) inside = !inside;
        }
        return inside;
    }

    // Equirectangular local projection centered near the query point, accurate at <50mi
    // scale (documented approximation per spec).
    private static double[] toLocalMiles(double lat, double lng, double refLat) {
        double x = Math.toRadians(lng) * Math.cos(Math.toRadians(refLat)) * EARTH_RADIUS_MI;
        double y = Math.toRadians(lat) * EARTH_RADIUS_MI;
        return new double[]{x, y};
    }

    public static double distanceToSegmentMiles(double lat, double lng, LatLng a, LatLng b) {
        double refLat = (lat + a.lat + b.lat) / 3.0;
        double[] p = toLocalMiles(lat, lng, refLat);
        double[] pa = toLocalMiles(a.lat, a.lng, refLat);
        double[] pb = toLocalMiles(b.lat, b.lng, refLat);
        double dx = pb[0] - pa[0];
        double dy = pb[1] - pa[1];
        double lenSq = dx * dx + dy * dy;
        double t = lenSq == 0 ? 0 : ((p[0] - pa[0]) * dx + (p[1] - pa[1]) * dy) / lenSq;
        t = Math.max(0, Math.min(1, t));
        double projX = pa[0] + t * dx;
        double projY = pa[1] + t * dy;
        double ddx = p[0] - projX;
        double ddy = p[1] - projY;
        return Math.sqrt(ddx * ddx + ddy * ddy);
    }

    public static double distanceToPolygonBoundaryMiles(double lat, double lng, List<LatLng> polygon) {
        double min = Double.MAX_VALUE;
        int n = polygon.size();
        for (int i = 0; i < n; i++) {
            LatLng a = polygon.get(i);
            LatLng b = polygon.get((i + 1) % n);
            double d = distanceToSegmentMiles(lat, lng, a, b);
            if (d < min) min = d;
        }
        return min;
    }
}
