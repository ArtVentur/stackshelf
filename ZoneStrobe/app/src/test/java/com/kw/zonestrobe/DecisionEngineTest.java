package com.kw.zonestrobe;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class DecisionEngineTest {

    private static Zone squareZone() {
        Zone zone = new Zone("test");
        zone.vertices.addAll(Arrays.asList(
                new LatLng(28.03, -82.74),
                new LatLng(28.03, -82.72),
                new LatLng(28.04, -82.72),
                new LatLng(28.04, -82.74)));
        return zone;
    }

    private static Offer offerWithMiles(double miles) {
        return new Offer("uuid", 5.0, miles, "Deliver by 2:13 PM", "Retail pickup", "7-Eleven", new ArrayList<>());
    }

    @Test
    public void greenWhenOfferMilesWithinBoundaryDistance() {
        Verdict v = DecisionEngine.decide(offerWithMiles(0.2), squareZone(), new LatLng(28.0345, -82.7300));
        assertEquals(Verdict.GREEN, v);
    }

    @Test
    public void yellowWhenOfferMilesExceedsBoundaryDistance() {
        Verdict v = DecisionEngine.decide(offerWithMiles(0.5), squareZone(), new LatLng(28.0345, -82.7300));
        assertEquals(Verdict.YELLOW, v);
    }

    @Test
    public void redWhenPickupOutsideZone() {
        Verdict v = DecisionEngine.decide(offerWithMiles(0.1), squareZone(), new LatLng(28.10, -82.73));
        assertEquals(Verdict.RED, v);
    }

    @Test
    public void evaluateReturnsRedUncertainWhenGeocodeFails() {
        Geocoder fakeGeocoder = (name, refLat, refLng, callback) -> callback.onFailure();
        DecisionEngine engine = new DecisionEngine(fakeGeocoder);
        List<Verdict> captured = new ArrayList<>();
        engine.evaluate(offerWithMiles(0.2), squareZone(), 28.0345, -82.7300, captured::add);
        assertEquals(Verdict.RED_UNCERTAIN, captured.get(0));
    }

    @Test
    public void evaluateReturnsRedUncertainWhenZoneMissing() {
        Geocoder fakeGeocoder = (name, refLat, refLng, callback) -> callback.onResult(new LatLng(28.0345, -82.7300));
        DecisionEngine engine = new DecisionEngine(fakeGeocoder);
        List<Verdict> captured = new ArrayList<>();
        engine.evaluate(offerWithMiles(0.2), null, 28.0345, -82.7300, captured::add);
        assertEquals(Verdict.RED_UNCERTAIN, captured.get(0));
    }

    @Test
    public void evaluateReturnsRedUncertainWhenOfferIncomplete() {
        Offer incomplete = new Offer("uuid", 5.0, null, "Deliver by 2:13 PM", "Retail pickup", "7-Eleven", new ArrayList<>());
        Geocoder fakeGeocoder = (name, refLat, refLng, callback) -> callback.onResult(new LatLng(28.0345, -82.7300));
        DecisionEngine engine = new DecisionEngine(fakeGeocoder);
        List<Verdict> captured = new ArrayList<>();
        engine.evaluate(incomplete, squareZone(), 28.0345, -82.7300, captured::add);
        assertEquals(Verdict.RED_UNCERTAIN, captured.get(0));
    }

    @Test
    public void evaluateGreenPathThroughFakeGeocoder() {
        Geocoder fakeGeocoder = (name, refLat, refLng, callback) -> callback.onResult(new LatLng(28.0345, -82.7300));
        DecisionEngine engine = new DecisionEngine(fakeGeocoder);
        List<Verdict> captured = new ArrayList<>();
        engine.evaluate(offerWithMiles(0.2), squareZone(), 28.0345, -82.7300, captured::add);
        assertEquals(Verdict.GREEN, captured.get(0));
    }
}
