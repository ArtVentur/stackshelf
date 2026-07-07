package com.kw.zonestrobe;

import java.util.List;

public class Offer {
    public final String uuid;
    // Nullable if parsing failed to resolve them — always check isComplete() before using.
    public final Double payDollars;
    public final Double miles;
    public final String deliverByText;
    public final String category;
    public final String pickupName;
    public final List<String> rawTexts;

    public Offer(String uuid, Double payDollars, Double miles, String deliverByText,
                  String category, String pickupName, List<String> rawTexts) {
        this.uuid = uuid;
        this.payDollars = payDollars;
        this.miles = miles;
        this.deliverByText = deliverByText;
        this.category = category;
        this.pickupName = pickupName;
        this.rawTexts = rawTexts;
    }

    public boolean isComplete() {
        return uuid != null && payDollars != null && miles != null && pickupName != null;
    }
}
