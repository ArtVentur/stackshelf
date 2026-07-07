package com.kw.zonestrobe;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.util.List;

public class MainActivity extends Activity {
    private static final int LOCATION_PERMISSION_REQUEST = 1;

    TextView status;
    LinearLayout historyContainer;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);

        TextView title = new TextView(this);
        title.setText("ZoneStrobe");
        title.setTextSize(24);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, 24, 0, 24);
        root.addView(status);

        TextView help = new TextView(this);
        help.setText("Android 13 note: if the accessibility toggle is greyed out, go to "
                + "Settings > Apps > ZoneStrobe > (menu) > Allow restricted settings, then try again.");
        help.setPadding(0, 0, 0, 24);
        root.addView(help);

        Button enable = new Button(this);
        enable.setText("1. Enable Accessibility Service");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(enable);

        Button zoneEditor = new Button(this);
        zoneEditor.setText("2. Open Zone Editor");
        zoneEditor.setOnClickListener(v -> startActivity(new Intent(this, ZoneEditorActivity.class)));
        root.addView(zoneEditor);

        Button fakeOffer = new Button(this);
        fakeOffer.setText("3. Fake offer test harness");
        fakeOffer.setOnClickListener(v -> startActivity(new Intent(this, FakeOfferActivity.class)));
        root.addView(fakeOffer);

        Button share = new Button(this);
        share.setText("Share unknown-offers log");
        share.setOnClickListener(v -> shareLog("unknown_offers.txt"));
        root.addView(share);

        TextView historyTitle = new TextView(this);
        historyTitle.setText("Last 10 decisions");
        historyTitle.setTextSize(18);
        historyTitle.setPadding(0, 32, 0, 8);
        root.addView(historyTitle);

        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(historyContainer);

        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    void refresh() {
        File unknown = new File(getExternalFilesDir(null), "unknown_offers.txt");
        long kb = unknown.exists() ? unknown.length() / 1024 : 0;
        status.setText("Unknown-offer log: " + kb + " KB\n"
                + "Enable the accessibility service, draw a zone, then dash normally.");

        historyContainer.removeAllViews();
        DecisionHistory history = new DecisionHistory(new File(getExternalFilesDir(null), "decisions.txt"));
        List<Decision> recent = history.recent();
        if (recent.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No decisions yet.");
            historyContainer.addView(empty);
        } else {
            for (int i = recent.size() - 1; i >= 0; i--) {
                Decision d = recent.get(i);
                TextView row = new TextView(this);
                row.setText(d.verdict + "  " + d.pickupName + "  $" + d.payDollars
                        + "  " + d.miles + "mi  " + d.latencyMs + "ms");
                historyContainer.addView(row);
            }
        }
    }

    void shareLog(String filename) {
        File f = new File(getExternalFilesDir(null), filename);
        if (!f.exists()) { Toast.makeText(this, "Nothing captured yet", Toast.LENGTH_SHORT).show(); return; }
        Uri uri = FileProvider.getUriForFile(this, "com.kw.zonestrobe.fp", f);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, "Share log"));
    }
}
