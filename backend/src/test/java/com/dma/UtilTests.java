package com.dma;

import com.dma.util.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class UtilTests {
    @Test void metricsFormulas() {
        Metrics m = Metrics.of(1000, 50, 5, 200, 1000);
        assertEquals(5.0, m.ctr()); assertEquals(10.0, m.conversionRate()); assertEquals(4.0, m.cpc()); assertEquals(40.0, m.cpa()); assertEquals(5.0, m.roas());
    }
    @Test void zeroDenominatorsAreSafe() { Metrics z = Metrics.of(0, 0, 0, 0, 0); assertEquals(0, z.ctr()); assertEquals(0, z.cpa()); assertEquals(0, z.roas()); }
    @Test void csvValidAndInvalidRows() {
        var r = CsvImporter.parse("date,platform,impressions,clicks,conversions,amount_spent,revenue\n2026-01-01,Instagram,1000,50,5,200,1000\n2026-01-02,TikTok,10,1,0,1,1\n2026-01-03,YouTube,10,20,0,1,1\n");
        assertEquals(1, r.rows().size()); assertEquals(2, r.errors().size());
    }
    @Test void csvMissingColumns() { assertNotNull(CsvImporter.parse("a,b\n1,2").headerError()); }
    @Test void adTemplate() { var c = AdTemplates.generate("Eco Bottle", "Keeps drinks cold", "students", "Instagram", "Conversions", "20% off", "friendly", 0); assertEquals("Shop now", c.cta()); assertTrue(c.hashtags().contains("#EcoBottle")); }
    @Test void recommenderSeparatesKinds() {
        var items = Recommender.build(new Recommender.Facts(Metrics.of(1000, 10, 0, 100, 0), Metrics.of(1000, 50, 5, 100, 300), null, 0, "INSTAGRAM", 0, 0, null, List.of()));
        assertTrue(items.stream().anyMatch(i -> i.kind().equals("MEASURED"))); assertTrue(items.stream().anyMatch(i -> i.kind().equals("GENERAL")));
    }
}
