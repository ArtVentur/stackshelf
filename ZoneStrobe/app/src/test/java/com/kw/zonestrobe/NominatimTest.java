package com.kw.zonestrobe;

import org.junit.Test;
import static org.junit.Assert.*;

public class NominatimTest {

    private static final String SAMPLE_RESPONSE = "["
            + "{\"place_id\":1,\"lat\":\"28.0500\",\"lon\":\"-82.7500\",\"display_name\":\"Far 7-Eleven\"},"
            + "{\"place_id\":2,\"lat\":\"28.0350\",\"lon\":\"-82.7305\",\"display_name\":\"Near 7-Eleven\"}"
            + "]";

    @Test
    public void parseNearestPicksClosestResult() {
        LatLng result = Nominatim.parseNearest(SAMPLE_RESPONSE, 28.0345, -82.7300, Double.MAX_VALUE);
        assertNotNull(result);
        assertEquals(28.0350, result.lat, 0.0001);
        assertEquals(-82.7305, result.lng, 0.0001);
    }

    @Test
    public void parseNearestReturnsNullWhenOutsideMaxRadius() {
        LatLng result = Nominatim.parseNearest(SAMPLE_RESPONSE, 28.0345, -82.7300, 0.01);
        assertNull(result);
    }

    @Test
    public void parseNearestReturnsNullForEmptyResults() {
        assertNull(Nominatim.parseNearest("[]", 28.0345, -82.7300, Double.MAX_VALUE));
    }

    @Test
    public void buildUrlIncludesViewboxWhenBounded() {
        String url = Nominatim.buildUrl("7-Eleven", 28.0345, -82.7300, true);
        assertTrue(url.contains("q=7-Eleven"));
        assertTrue(url.contains("viewbox="));
        assertTrue(url.contains("bounded=1"));
    }

    @Test
    public void buildUrlOmitsViewboxWhenUnbounded() {
        String url = Nominatim.buildUrl("7-Eleven", 28.0345, -82.7300, false);
        assertFalse(url.contains("viewbox="));
        assertFalse(url.contains("bounded=1"));
    }
}
