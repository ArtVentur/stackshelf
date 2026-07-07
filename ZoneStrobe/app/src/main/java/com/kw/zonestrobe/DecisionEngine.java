package com.kw.zonestrobe;

public class DecisionEngine {

    public interface ResultCallback {
        void onDecision(Verdict verdict);
    }

    private final Geocoder geocoder;

    public DecisionEngine(Geocoder geocoder) {
        this.geocoder = geocoder;
    }

    public void evaluate(Offer offer, Zone activeZone, double phoneLat, double phoneLng, ResultCallback callback) {
        if (!offer.isComplete() || activeZone == null || activeZone.vertices.size() < 3) {
            callback.onDecision(Verdict.RED_UNCERTAIN);
            return;
        }
        geocoder.lookup(offer.pickupName, phoneLat, phoneLng, new Geocoder.Callback() {
            @Override
            public void onResult(LatLng coords) {
                callback.onDecision(decide(offer, activeZone, coords));
            }

            @Override
            public void onFailure() {
                callback.onDecision(Verdict.RED_UNCERTAIN);
            }
        });
    }

    // Conservative-by-design (spec): offer_miles <= straight-line distance to the zone
    // boundary means driving distance cannot land the drop-off outside the polygon.
    static Verdict decide(Offer offer, Zone zone, LatLng pickup) {
        boolean inside = Geo.pointInPolygon(pickup.lat, pickup.lng, zone.vertices);
        if (!inside) return Verdict.RED;
        double boundaryMiles = Geo.distanceToPolygonBoundaryMiles(pickup.lat, pickup.lng, zone.vertices);
        if (offer.miles <= boundaryMiles) return Verdict.GREEN;
        return Verdict.YELLOW;
    }
}
