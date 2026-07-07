package com.kw.zonestrobe;

public interface Geocoder {
    interface Callback {
        void onResult(LatLng coords);
        void onFailure();
    }

    void lookup(String name, double refLat, double refLng, Callback callback);
}
