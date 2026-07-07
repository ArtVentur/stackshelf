package com.kw.zonestrobe;

import android.accessibilityservice.AccessibilityService;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class StrobeService extends AccessibilityService implements LocationListener {

    private long lastCheck = 0;
    private String currentDisplayedUuid = null;
    private final Set<String> seenUuids = new LinkedHashSet<>();
    private OverlayManager overlayManager;
    private Nominatim nominatim; // ADDED: keep a reference so onDestroy() can shut it down
    private DecisionEngine decisionEngine;
    private ZoneStore zoneStore;
    private DecisionHistory decisionHistory;
    private LocationManager locationManager;
    private volatile Location lastLocation;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onServiceConnected() {
        overlayManager = new OverlayManager(this);
        nominatim = new Nominatim();
        decisionEngine = new DecisionEngine(nominatim);
        zoneStore = new ZoneStore(getExternalFilesDir(null));
        decisionHistory = new DecisionHistory(new File(getExternalFilesDir(null), "decisions.txt"));
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 30_000, 100, this);
            lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        } catch (SecurityException ignored) {}
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        CharSequence pkg = root.getPackageName();
        if (pkg == null || !pkg.toString().contains("doordash")) return;

        List<String> texts = NodeUtils.collectTexts(root);
        boolean isOfferScreen = OfferParser.looksLikeOffer(texts);

        // Unthrottled removal check: offer left the screen (declined/expired/scrolled away).
        if (!isOfferScreen) {
            if (currentDisplayedUuid != null) {
                overlayManager.remove();
                currentDisplayedUuid = null;
            }
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastCheck < 1200) return;
        lastCheck = now;

        Offer offer = OfferParser.parse(texts);
        if (!offer.isComplete()) {
            dumpUnknown(NodeUtils.dumpTree(root));
            overlayManager.show(Verdict.RED_UNCERTAIN);
            currentDisplayedUuid = null;
            return;
        }
        if (offer.uuid.equals(currentDisplayedUuid) || seenUuids.contains(offer.uuid)) return;
        seenUuids.add(offer.uuid);
        currentDisplayedUuid = offer.uuid;

        long start = System.currentTimeMillis();
        Location loc = lastLocation;
        if (loc == null) {
            overlayManager.show(Verdict.RED_UNCERTAIN);
            recordDecision(offer, Verdict.RED_UNCERTAIN, start);
            return;
        }

        List<Zone> zones = zoneStore.load();
        Zone active = null;
        for (Zone z : zones) if (z.active) { active = z; break; }
        final Zone activeZone = active;

        decisionEngine.evaluate(offer, activeZone, loc.getLatitude(), loc.getLongitude(), verdict ->
                mainHandler.post(() -> {
                    overlayManager.show(verdict);
                    recordDecision(offer, verdict, start);
                }));
    }

    private void recordDecision(Offer offer, Verdict verdict, long startMillis) {
        long latency = System.currentTimeMillis() - startMillis;
        decisionHistory.add(new Decision(offer.pickupName, offer.payDollars, offer.miles, verdict, latency));
    }

    private void dumpUnknown(String tree) {
        String ts = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date());
        File f = new File(getExternalFilesDir(null), "unknown_offers.txt");
        try (FileWriter w = new FileWriter(f, true)) {
            w.write("\n===== " + ts + " =====\n");
            w.write(tree);
        } catch (Exception ignored) {}
    }

    @Override
    public void onLocationChanged(Location location) {
        lastLocation = location;
    }

    @Override
    public void onInterrupt() {}

    // ADDED: prevent Nominatim's background executor thread from outliving the service.
    @Override
    public void onDestroy() {
        super.onDestroy();
        if (nominatim != null) nominatim.shutdown();
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (SecurityException ignored) {}
        }
    }
}
