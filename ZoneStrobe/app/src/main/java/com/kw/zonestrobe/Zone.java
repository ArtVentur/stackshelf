package com.kw.zonestrobe;

import java.util.ArrayList;
import java.util.List;

public class Zone {
    public String name;
    public boolean active;
    public List<LatLng> vertices = new ArrayList<>();

    public Zone(String name) {
        this.name = name;
    }
}
