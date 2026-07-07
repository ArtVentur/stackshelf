package com.kw.zonestrobe;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class GeoTest {

    private static final List<LatLng> COUNTRYSIDE_SQUARE = Arrays.asList(
            new LatLng(28.03, -82.74),
            new LatLng(28.03, -82.72),
            new LatLng(28.04, -82.72),
            new LatLng(28.04, -82.74));

    @Test
    public void pointInsidePolygon() {
        assertTrue(Geo.pointInPolygon(28.0345, -82.7300, COUNTRYSIDE_SQUARE));
    }

    @Test
    public void pointOutsidePolygon() {
        assertFalse(Geo.pointInPolygon(28.10, -82.73, COUNTRYSIDE_SQUARE));
    }

    @Test
    public void pointWestOfPolygonIsOutside() {
        assertFalse(Geo.pointInPolygon(28.035, -82.80, COUNTRYSIDE_SQUARE));
    }

    @Test
    public void boundaryDistanceFromCenter() {
        double d = Geo.distanceToPolygonBoundaryMiles(28.0345, -82.7300, COUNTRYSIDE_SQUARE);
        assertEquals(0.3109, d, 0.001);
    }

    @Test
    public void boundaryDistanceOnEdgeIsZero() {
        double d = Geo.distanceToPolygonBoundaryMiles(28.03, -82.73, COUNTRYSIDE_SQUARE);
        assertEquals(0.0, d, 0.0001);
    }

    @Test
    public void boundaryDistanceFarOutside() {
        double d = Geo.distanceToPolygonBoundaryMiles(28.10, -82.73, COUNTRYSIDE_SQUARE);
        assertEquals(4.1456, d, 0.001);
    }

    @Test
    public void haversineKnownDistance() {
        double d = Geo.haversineMiles(28.0345, -82.73, 28.03, -82.73);
        assertEquals(0.3109, d, 0.001);
    }
}
