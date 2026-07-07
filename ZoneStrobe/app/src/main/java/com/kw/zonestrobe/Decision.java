package com.kw.zonestrobe;

public class Decision {
    public final String pickupName;
    public final double payDollars;
    public final double miles;
    public final Verdict verdict;
    public final long latencyMs;

    public Decision(String pickupName, double payDollars, double miles, Verdict verdict, long latencyMs) {
        this.pickupName = pickupName;
        this.payDollars = payDollars;
        this.miles = miles;
        this.verdict = verdict;
        this.latencyMs = latencyMs;
    }
}
