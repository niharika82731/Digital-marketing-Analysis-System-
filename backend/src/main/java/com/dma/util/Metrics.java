package com.dma.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Campaign metrics. Formulas:
 *  CTR = clicks/impressions*100, ConversionRate = conversions/clicks*100,
 *  CPC = spent/clicks, CPA = spent/conversions, ROAS = revenue/spent.
 * A zero denominator gives 0 (never an exception).
 */
public record Metrics(long impressions, long clicks, long conversions, double spent, double revenue,
                      double ctr, double conversionRate, double cpc, double cpa, double roas) {

    public static Metrics of(long impressions, long clicks, long conversions, double spent, double revenue) {
        return new Metrics(impressions, clicks, conversions, round(spent), round(revenue),
                round(div(clicks * 100.0, impressions)), round(div(conversions * 100.0, clicks)),
                round(div(spent, clicks)), round(div(spent, conversions)), round(div(revenue, spent)));
    }

    static double div(double a, double b) { return b == 0 ? 0 : a / b; }
    static double round(double v) { return Math.round(v * 100.0) / 100.0; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("impressions", impressions); m.put("clicks", clicks); m.put("conversions", conversions);
        m.put("spent", spent); m.put("revenue", revenue); m.put("ctr", ctr);
        m.put("conversionRate", conversionRate); m.put("cpc", cpc); m.put("cpa", cpa); m.put("roas", roas);
        return m;
    }
}
