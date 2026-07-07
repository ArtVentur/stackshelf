package com.kw.zonestrobe;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class DecisionHistory {
    private static final int MAX_ENTRIES = 10;
    // Tab: a business/pickup-name string won't contain one, unlike '|' which it legitimately could.
    private static final String DELIM = "	";
    private final File file;
    private final LinkedList<Decision> entries = new LinkedList<>();

    public DecisionHistory(File file) {
        this.file = file;
        load();
    }

    public void add(Decision decision) {
        entries.addLast(decision);
        while (entries.size() > MAX_ENTRIES) entries.removeFirst();
        persist();
    }

    public List<Decision> recent() {
        return new ArrayList<>(entries);
    }

    private void load() {
        if (!file.exists()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(DELIM, -1);
                if (parts.length != 5) continue;
                entries.addLast(new Decision(parts[0], Double.parseDouble(parts[1]),
                        Double.parseDouble(parts[2]), Verdict.valueOf(parts[3]), Long.parseLong(parts[4])));
            }
            while (entries.size() > MAX_ENTRIES) entries.removeFirst();
        } catch (IOException | IllegalArgumentException ignored) {}
    }

    private void persist() {
        try (FileWriter w = new FileWriter(file, false)) {
            for (Decision d : entries) {
                w.write(d.pickupName + DELIM + d.payDollars + DELIM + d.miles + DELIM
                        + d.verdict.name() + DELIM + d.latencyMs + "\n");
            }
        } catch (IOException ignored) {}
    }
}
