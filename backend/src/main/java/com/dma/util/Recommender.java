package com.dma.util;

import java.util.*;

/**
 * Builds report findings. Each item is tagged MEASURED (comes from the user's data)
 * or GENERAL (standard marketing advice). The UI shows the two kinds separately.
 */
public final class Recommender {
    public record Item(String kind, String text) {}
    public record Facts(Metrics campaign, Metrics others, String bestPlatform, double bestPlatformCtr, String campaignPlatform,
                        int adCount, int analysedCount, String latestPredictionCategory, List<String> creativeTips) {}
    private Recommender() {}

    public static List<Item> build(Facts f) {
        List<Item> out = new ArrayList<>(); Metrics m = f.campaign();
        if (m.impressions() == 0) {
            out.add(new Item("MEASURED", "No performance records exist for this campaign yet."));
            out.add(new Item("GENERAL", "Enter results or import a CSV to get findings based on real numbers."));
        } else {
            out.add(new Item("MEASURED", String.format("CTR is %.2f%% (%d clicks from %d impressions).", m.ctr(), m.clicks(), m.impressions())));
            if (f.others() != null && f.others().impressions() > 0) {
                double o = f.others().ctr();
                if (m.ctr() < o * 0.8) {
                    out.add(new Item("MEASURED", String.format("CTR is lower than your other campaigns combined (%.2f%%).", o)));
                    out.add(new Item("GENERAL", "Consider testing a different headline or image, and review whether the target audience matches the product."));
                } else if (m.ctr() > o * 1.2) {
                    out.add(new Item("MEASURED", String.format("CTR is higher than your other campaigns combined (%.2f%%).", o)));
                    out.add(new Item("GENERAL", "Note which platform, audience and creative worked here and reuse them in other campaigns."));
                }
            }
            if (m.clicks() > 0 && m.conversions() == 0) {
                out.add(new Item("MEASURED", "The campaign received clicks but no conversions."));
                out.add(new Item("GENERAL", "Check that the landing page matches the ad and that the offer and CTA are clear."));
            } else if (m.clicks() > 0) {
                out.add(new Item("MEASURED", String.format("Conversion rate is %.2f%%, cost per click %.2f, cost per acquisition %.2f.", m.conversionRate(), m.cpc(), m.cpa())));
            }
            if (m.spent() > 0) {
                out.add(new Item("MEASURED", String.format("ROAS is %.2f (revenue %.2f for spend %.2f).", m.roas(), m.revenue(), m.spent())));
                if (m.roas() < 1) out.add(new Item("GENERAL", "Revenue is below spend. Review targeting, budget allocation and the offer before increasing spend."));
            }
            if (f.bestPlatform() != null && !f.bestPlatform().equals(f.campaignPlatform()) && f.bestPlatformCtr() > m.ctr())
                out.add(new Item("GENERAL", String.format("Your data shows a higher CTR on %s (%.2f%%). Consider comparing performance across platforms.", f.bestPlatform(), f.bestPlatformCtr())));
        }
        if (f.adCount() == 0) out.add(new Item("GENERAL", "No advertisements are linked to this campaign. Link ads to keep creatives and results together."));
        else if (f.analysedCount() == 0) out.add(new Item("GENERAL", "Run Creative analysis on this campaign's ads to check for weak headlines or CTAs."));
        if (f.latestPredictionCategory() != null) {
            out.add(new Item("MEASURED", "Latest model estimate: " + f.latestPredictionCategory() + " predicted click likelihood (an estimate, not actual CTR)."));
            if ("Lower".equals(f.latestPredictionCategory())) out.add(new Item("GENERAL", "Try a different placement, format or audience group and compare the prediction again."));
        }
        for (String tip : f.creativeTips()) out.add(new Item("GENERAL", "Creative analysis: " + tip));
        return out;
    }
}
