package com.kw.zonestrobe;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ZoneEditorActivity extends Activity {

    private MapView mapView;
    private Polygon polygonOverlay;
    private final List<Marker> vertexMarkers = new ArrayList<>();
    private ZoneStore zoneStore;
    private List<Zone> zones;
    private Zone editingZone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(getExternalFilesDir(null));

        zoneStore = new ZoneStore(getExternalFilesDir(null));
        zones = zoneStore.load();
        if (zones.isEmpty()) {
            editingZone = new Zone("Zone 1");
            zones.add(editingZone);
        } else {
            editingZone = zones.get(0);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        mapView = new MapView(this);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(14.0);
        mapView.getController().setCenter(new GeoPoint(28.0345, -82.7300));
        LinearLayout.LayoutParams mapParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(mapView, mapParams);

        LinearLayout buttonRow = new LinearLayout(this);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);

        Button saveBtn = new Button(this);
        saveBtn.setText("Save");
        saveBtn.setOnClickListener(v -> saveZones());
        buttonRow.addView(saveBtn);

        Button newBtn = new Button(this);
        newBtn.setText("New zone");
        newBtn.setOnClickListener(v -> promptNewZone());
        buttonRow.addView(newBtn);

        Button loadBtn = new Button(this);
        loadBtn.setText("Load zone");
        loadBtn.setOnClickListener(v -> promptLoadZone());
        buttonRow.addView(loadBtn);

        Button activateBtn = new Button(this);
        activateBtn.setText("Set active");
        activateBtn.setOnClickListener(v -> setActive());
        buttonRow.addView(activateBtn);

        root.addView(buttonRow);
        setContentView(root);

        setupMapEvents();
        redrawVertexMarkers();
        redrawPolygon();
    }

    private void setupMapEvents() {
        MapEventsReceiver receiver = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                editingZone.vertices.add(new LatLng(p.getLatitude(), p.getLongitude()));
                redrawVertexMarkers();
                redrawPolygon();
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        };
        mapView.getOverlays().add(new MapEventsOverlay(receiver));
    }

    private class VertexMarker extends Marker {
        final int index;

        VertexMarker(MapView mv, int index) {
            super(mv);
            this.index = index;
        }

        @Override
        public boolean onLongPress(MotionEvent event, MapView mapView) {
            android.graphics.Point pt = mapView.getProjection().toPixels(getPosition(), null);
            double dx = event.getX() - pt.x;
            double dy = event.getY() - pt.y;
            if (Math.sqrt(dx * dx + dy * dy) < 60 && index < editingZone.vertices.size()) {
                editingZone.vertices.remove(index);
                redrawVertexMarkers();
                redrawPolygon();
                return true;
            }
            return false;
        }
    }

    private void redrawVertexMarkers() {
        for (Marker m : vertexMarkers) mapView.getOverlays().remove(m);
        vertexMarkers.clear();

        for (int i = 0; i < editingZone.vertices.size(); i++) {
            LatLng v = editingZone.vertices.get(i);
            final int index = i;
            VertexMarker marker = new VertexMarker(mapView, index);
            marker.setPosition(new GeoPoint(v.lat, v.lng));
            marker.setDraggable(true);
            marker.setOnMarkerDragListener(new Marker.OnMarkerDragListener() {
                @Override
                public void onMarkerDrag(Marker m) {}

                @Override
                public void onMarkerDragEnd(Marker m) {
                    editingZone.vertices.set(index, new LatLng(
                            m.getPosition().getLatitude(), m.getPosition().getLongitude()));
                    redrawPolygon();
                }

                @Override
                public void onMarkerDragStart(Marker m) {}
            });
            mapView.getOverlays().add(marker);
            vertexMarkers.add(marker);
        }
        mapView.invalidate();
    }

    private void redrawPolygon() {
        if (polygonOverlay != null) mapView.getOverlays().remove(polygonOverlay);
        polygonOverlay = new Polygon();
        List<GeoPoint> points = new ArrayList<>();
        for (LatLng v : editingZone.vertices) points.add(new GeoPoint(v.lat, v.lng));
        polygonOverlay.setPoints(points);
        mapView.getOverlays().add(0, polygonOverlay);
        mapView.invalidate();
    }

    private void saveZones() {
        try {
            zoneStore.save(zones);
            Toast.makeText(this, "Zones saved", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void promptNewZone() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("New zone name")
                .setView(input)
                .setPositiveButton("Create", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Zone name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Zone zone = new Zone(name);
                    zones.add(zone);
                    editingZone = zone;
                    redrawVertexMarkers();
                    redrawPolygon();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptLoadZone() {
        String[] names = new String[zones.size()];
        for (int i = 0; i < zones.size(); i++) names[i] = zones.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("Load zone")
                .setItems(names, (dialog, which) -> {
                    editingZone = zones.get(which);
                    redrawVertexMarkers();
                    redrawPolygon();
                })
                .show();
    }

    private void setActive() {
        for (Zone z : zones) z.active = (z == editingZone);
        Toast.makeText(this, editingZone.name + " set active", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }
}
