package com.kw.zonestrobe;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class ZoneStoreTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void savesAndReloadsZoneRoundTrip() throws Exception {
        ZoneStore store = new ZoneStore(tempFolder.getRoot());

        Zone zone = new Zone("Home turf");
        zone.active = true;
        zone.vertices.add(new LatLng(28.03, -82.74));
        zone.vertices.add(new LatLng(28.03, -82.72));
        zone.vertices.add(new LatLng(28.04, -82.72));
        zone.vertices.add(new LatLng(28.04, -82.74));

        List<Zone> zones = new ArrayList<>();
        zones.add(zone);
        store.save(zones);

        List<Zone> loaded = store.load();
        assertEquals(1, loaded.size());
        Zone reloaded = loaded.get(0);
        assertEquals("Home turf", reloaded.name);
        assertTrue(reloaded.active);
        assertEquals(4, reloaded.vertices.size());
        assertEquals(28.03, reloaded.vertices.get(0).lat, 0.0001);
        assertEquals(-82.74, reloaded.vertices.get(0).lng, 0.0001);
    }

    @Test
    public void loadReturnsEmptyListWhenNoFileExists() {
        ZoneStore store = new ZoneStore(tempFolder.getRoot());
        assertTrue(store.load().isEmpty());
    }
}
