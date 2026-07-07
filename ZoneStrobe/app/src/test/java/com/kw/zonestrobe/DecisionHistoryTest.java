package com.kw.zonestrobe;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.List;

import static org.junit.Assert.*;

public class DecisionHistoryTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void capsAtTenMostRecentEntries() throws Exception {
        File f = new File(tempFolder.getRoot(), "decisions.txt");
        DecisionHistory history = new DecisionHistory(f);
        for (int i = 0; i < 15; i++) {
            history.add(new Decision("Store " + i, 5.0, 1.0, Verdict.GREEN, 100));
        }
        List<Decision> recent = history.recent();
        assertEquals(10, recent.size());
        assertEquals("Store 5", recent.get(0).pickupName);
        assertEquals("Store 14", recent.get(9).pickupName);
    }

    @Test
    public void persistsAndReloadsFromFile() throws Exception {
        File f = new File(tempFolder.getRoot(), "decisions.txt");
        DecisionHistory history = new DecisionHistory(f);
        history.add(new Decision("7-Eleven", 5.0, 4.2, Verdict.YELLOW, 850));

        DecisionHistory reloaded = new DecisionHistory(f);
        List<Decision> recent = reloaded.recent();
        assertEquals(1, recent.size());
        assertEquals("7-Eleven", recent.get(0).pickupName);
        assertEquals(5.0, recent.get(0).payDollars, 0.001);
        assertEquals(4.2, recent.get(0).miles, 0.001);
        assertEquals(Verdict.YELLOW, recent.get(0).verdict);
        assertEquals(850, recent.get(0).latencyMs);
    }

    @Test
    public void pickupNameContainingPipeSurvivesRoundTrip() throws Exception {
        File f = new File(tempFolder.getRoot(), "decisions.txt");
        DecisionHistory history = new DecisionHistory(f);
        history.add(new Decision("Cafe | Bar", 5.0, 4.2, Verdict.GREEN, 200));

        DecisionHistory reloaded = new DecisionHistory(f);
        List<Decision> recent = reloaded.recent();
        assertEquals(1, recent.size());
        assertEquals("Cafe | Bar", recent.get(0).pickupName);
    }
}
