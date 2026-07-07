package com.kw.zonestrobe;

import android.app.Activity;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.List;

public class FakeOfferActivity extends Activity {

    private static final List<String> SAMPLE_OFFER_TEXTS = Arrays.asList(
            "Decline",
            "4cd13481-f807-4762-bd2d-a9c6213a795a",
            "$5.00  Guaranteed (incl. tips)",
            "4.2 mi",
            "Deliver by 2:13 PM",
            "Retail pickup",
            "7-Eleven",
            "Customer dropoff",
            "Accept",
            "46");

    private OverlayManager overlayManager;
    private ZoneStore zoneStore;
    private DecisionEngine decisionEngine;
    private TextView resultView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overlayManager = new OverlayManager(this);
        zoneStore = new ZoneStore(getExternalFilesDir(null));
        decisionEngine = new DecisionEngine(new Nominatim());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);

        TextView title = new TextView(this);
        title.setText("Fake Offer — schema preview");
        title.setTextSize(20);
        root.addView(title);

        for (String t : SAMPLE_OFFER_TEXTS) {
            TextView tv = new TextView(this);
            tv.setText(t);
            root.addView(tv);
        }

        Button run = new Button(this);
        run.setText("Run pipeline on this data");
        run.setOnClickListener(v -> runPipeline());
        root.addView(run);

        resultView = new TextView(this);
        root.addView(resultView);

        setContentView(root);
    }

    private void runPipeline() {
        Offer offer = OfferParser.parse(SAMPLE_OFFER_TEXTS);
        if (!offer.isComplete()) {
            resultView.setText("Parse incomplete");
            return;
        }

        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location loc = null;
        try {
            loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        } catch (SecurityException ignored) {}
        if (loc == null) {
            Toast.makeText(this, "No location fix yet", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Zone> zones = zoneStore.load();
        Zone active = null;
        for (Zone z : zones) if (z.active) { active = z; break; }
        if (active == null) {
            Toast.makeText(this, "No active zone set — open Zone Editor first", Toast.LENGTH_LONG).show();
            return;
        }

        long start = System.currentTimeMillis();
        Handler main = new Handler(Looper.getMainLooper());
        decisionEngine.evaluate(offer, active, loc.getLatitude(), loc.getLongitude(), verdict ->
                main.post(() -> {
                    overlayManager.show(verdict);
                    resultView.setText("Verdict: " + verdict + "  (" + (System.currentTimeMillis() - start) + "ms)");
                }));
    }
}
