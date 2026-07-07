package com.kw.zonestrobe;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OfferParser {
    private static final Pattern UUID_PATTERN = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern PAY_PATTERN = Pattern.compile("\\$([0-9]+\\.[0-9]{2})\\s+Guaranteed");
    private static final Pattern MILES_PATTERN = Pattern.compile("^([0-9]+(?:\\.[0-9]+)?) mi$");
    private static final Set<String> KNOWN_LABELS = new HashSet<>(Arrays.asList(
            "Retail pickup", "Restaurant pickup", "Pickup", "Shop & Deliver"));

    public static boolean looksLikeOffer(List<String> texts) {
        boolean hasGuaranteed = false;
        boolean hasAccept = false;
        for (String t : texts) {
            if (t.contains("Guaranteed")) hasGuaranteed = true;
            if (t.equals("Accept")) hasAccept = true;
        }
        return hasGuaranteed && hasAccept;
    }

    public static Offer parse(List<String> texts) {
        String uuid = null;
        Double pay = null;
        Double miles = null;
        String deliverBy = null;
        int dropoffIndex = -1;

        for (int i = 0; i < texts.size(); i++) {
            String t = texts.get(i);
            if (uuid == null && UUID_PATTERN.matcher(t).matches()) uuid = t;
            Matcher payM = PAY_PATTERN.matcher(t);
            if (pay == null && payM.find()) pay = Double.parseDouble(payM.group(1));
            Matcher milesM = MILES_PATTERN.matcher(t);
            if (miles == null && milesM.matches()) miles = Double.parseDouble(milesM.group(1));
            if (deliverBy == null && t.startsWith("Deliver by")) deliverBy = t;
            if (t.equals("Customer dropoff")) dropoffIndex = i;
        }

        String pickupName = null;
        String category = null;
        if (dropoffIndex > 0) {
            String candidate = texts.get(dropoffIndex - 1);
            if (!KNOWN_LABELS.contains(candidate)) {
                pickupName = candidate;
                if (dropoffIndex - 2 >= 0 && KNOWN_LABELS.contains(texts.get(dropoffIndex - 2))) {
                    category = texts.get(dropoffIndex - 2);
                }
            }
        }

        return new Offer(uuid, pay, miles, deliverBy, category, pickupName, texts);
    }
}
