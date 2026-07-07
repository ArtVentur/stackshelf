package com.kw.zonestrobe;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class OfferParserTest {

    private static final List<String> REAL_SAMPLE = Arrays.asList(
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

    @Test
    public void looksLikeOfferDetectsRealSample() {
        assertTrue(OfferParser.looksLikeOffer(REAL_SAMPLE));
    }

    @Test
    public void looksLikeOfferFalseWithoutAccept() {
        List<String> texts = Arrays.asList("Decline", "$5.00  Guaranteed (incl. tips)");
        assertFalse(OfferParser.looksLikeOffer(texts));
    }

    @Test
    public void parsesRealSampleCompletely() {
        Offer offer = OfferParser.parse(REAL_SAMPLE);
        assertEquals("4cd13481-f807-4762-bd2d-a9c6213a795a", offer.uuid);
        assertEquals(5.00, offer.payDollars, 0.001);
        assertEquals(4.2, offer.miles, 0.001);
        assertEquals("Deliver by 2:13 PM", offer.deliverByText);
        assertEquals("Retail pickup", offer.category);
        assertEquals("7-Eleven", offer.pickupName);
        assertTrue(offer.isComplete());
    }

    @Test
    public void missingDropoffNodeLeavesIncomplete() {
        List<String> texts = Arrays.asList(
                "Decline",
                "4cd13481-f807-4762-bd2d-a9c6213a795a",
                "$5.00  Guaranteed (incl. tips)",
                "4.2 mi",
                "Deliver by 2:13 PM",
                "Retail pickup",
                "7-Eleven",
                "Accept",
                "46");
        Offer offer = OfferParser.parse(texts);
        assertNull(offer.pickupName);
        assertFalse(offer.isComplete());
    }

    @Test
    public void pickupNameImmediatelyPrecedingLabelIsUnresolved() {
        // Unseen variant: category label sits directly before "Customer dropoff" with no
        // name node in between. Per spec, never guess — leave incomplete for defensive log.
        List<String> texts = Arrays.asList(
                "Decline",
                "4cd13481-f807-4762-bd2d-a9c6213a795a",
                "$5.00  Guaranteed (incl. tips)",
                "4.2 mi",
                "Deliver by 2:13 PM",
                "Retail pickup",
                "Customer dropoff",
                "Accept",
                "46");
        Offer offer = OfferParser.parse(texts);
        assertNull(offer.pickupName);
        assertFalse(offer.isComplete());
    }
}
