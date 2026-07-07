package com.kw.zonestrobe;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class ZoneStore {
    private final File file;

    public ZoneStore(File appFilesDir) {
        this.file = new File(appFilesDir, "zones.geojson");
    }

    public List<Zone> load() {
        List<Zone> zones = new ArrayList<>();
        if (!file.exists()) return zones;
        try {
            String json = new String(Files.readAllBytes(file.toPath()));
            JSONObject root = new JSONObject(json);
            JSONArray features = root.getJSONArray("features");
            for (int i = 0; i < features.length(); i++) {
                JSONObject feature = features.getJSONObject(i);
                JSONObject props = feature.getJSONObject("properties");
                Zone zone = new Zone(props.getString("name"));
                zone.active = props.optBoolean("active", false);
                JSONArray ring = feature.getJSONObject("geometry")
                        .getJSONArray("coordinates").getJSONArray(0);
                for (int j = 0; j < ring.length(); j++) {
                    JSONArray coord = ring.getJSONArray(j);
                    zone.vertices.add(new LatLng(coord.getDouble(1), coord.getDouble(0)));
                }
                int n = zone.vertices.size();
                if (n > 1 && zone.vertices.get(0).lat == zone.vertices.get(n - 1).lat
                        && zone.vertices.get(0).lng == zone.vertices.get(n - 1).lng) {
                    zone.vertices.remove(n - 1);
                }
                zones.add(zone);
            }
        } catch (Exception e) {
            // corrupt or missing file: treat as no zones saved yet
        }
        return zones;
    }

    public void save(List<Zone> zones) throws IOException {
        JSONObject root = new JSONObject();
        try {
            JSONArray features = new JSONArray();
            for (Zone zone : zones) {
                JSONObject feature = new JSONObject();
                feature.put("type", "Feature");
                JSONObject props = new JSONObject();
                props.put("name", zone.name);
                props.put("active", zone.active);
                feature.put("properties", props);
                JSONArray ring = new JSONArray();
                for (LatLng v : zone.vertices) {
                    ring.put(new JSONArray().put(v.lng).put(v.lat));
                }
                if (!zone.vertices.isEmpty()) {
                    LatLng first = zone.vertices.get(0);
                    ring.put(new JSONArray().put(first.lng).put(first.lat));
                }
                JSONObject geometry = new JSONObject();
                geometry.put("type", "Polygon");
                geometry.put("coordinates", new JSONArray().put(ring));
                feature.put("geometry", geometry);
                features.put(feature);
            }
            root.put("type", "FeatureCollection");
            root.put("features", features);
        } catch (Exception e) {
            throw new IOException(e);
        }
        try (FileWriter w = new FileWriter(file)) {
            w.write(root.toString());
        }
    }
}
