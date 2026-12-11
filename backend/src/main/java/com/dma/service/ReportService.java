package com.dma.service;

import com.dma.entity.*;
import com.dma.repository.*;
import com.dma.util.Metrics;
import com.dma.util.Recommender;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.util.*;

/** Combines campaign info, performance, creative analysis and predictions into one report. */
@Service
public class ReportService {
    private final CampaignService campaigns;
    private final CampaignRepository campaignRepo;
    private final PerformanceRecordRepository perfRepo;
    private final AdvertisementRepository adRepo;
    private final CreativeAnalysisRepository analysisRepo;
    private final PredictionRepository predRepo;
    private final ObjectMapper mapper = new ObjectMapper();

    public ReportService(CampaignService campaigns, CampaignRepository campaignRepo, PerformanceRecordRepository perfRepo,
                         AdvertisementRepository adRepo, CreativeAnalysisRepository analysisRepo, PredictionRepository predRepo) {
        this.campaigns = campaigns; this.campaignRepo = campaignRepo; this.perfRepo = perfRepo; this.adRepo = adRepo;
        this.analysisRepo = analysisRepo; this.predRepo = predRepo;
    }

    private static Metrics sum(Collection<PerformanceRecord> recs) {
        long i = 0, c = 0, v = 0; double s = 0, r = 0;
        for (PerformanceRecord p : recs) { i += p.getImpressions(); c += p.getClicks(); v += p.getConversions(); s += p.getAmountSpent().doubleValue(); r += p.getRevenue().doubleValue(); }
        return Metrics.of(i, c, v, s, r);
    }

    public Map<String, Object> campaignReport(long uid, long id) {
        Campaign c = campaigns.owned(uid, id);
        List<Long> allIds = campaignRepo.findByUserIdOrderByCreatedAtDesc(uid).stream().map(Campaign::getId).toList();
        List<PerformanceRecord> all = perfRepo.findByCampaignIdInOrderByRecordDateAsc(allIds);
        List<PerformanceRecord> mine = all.stream().filter(r -> r.getCampaignId().equals(id)).toList();
        Metrics m = sum(mine), others = sum(all.stream().filter(r -> !r.getCampaignId().equals(id)).toList());

        // Best platform by CTR across all of the user's data (needs at least 100 impressions to count).
        String best = null; double bestCtr = 0;
        Map<String, List<PerformanceRecord>> byPlatform = new TreeMap<>();
        for (PerformanceRecord r : all) byPlatform.computeIfAbsent(r.getPlatform().name(), k -> new ArrayList<>()).add(r);
        for (var e : byPlatform.entrySet()) { Metrics pm = sum(e.getValue()); if (pm.impressions() >= 100 && pm.ctr() > bestCtr) { bestCtr = pm.ctr(); best = e.getKey(); } }

        List<Advertisement> ads = adRepo.findByCampaignIdAndUserIdOrderByCreatedAtDesc(id, uid);
        List<Map<String, Object>> creative = new ArrayList<>(); List<String> tips = new ArrayList<>();
        for (Advertisement ad : ads) {
            Optional<CreativeAnalysis> a = analysisRepo.findTopByAdvertisementIdOrderByCreatedAtDesc(ad.getId());
            if (a.isEmpty()) continue;
            List<String> sugg = new ArrayList<>();
            try { sugg = mapper.readValue(a.get().getSuggestions(), new TypeReference<List<String>>() {}); } catch (Exception ignored) { }
            creative.add(Map.of("advertisementId", ad.getId(), "title", String.valueOf(ad.getTitle()), "type", String.valueOf(ad.getAdType()),
                    "keywords", a.get().getKeywords() == null ? "" : a.get().getKeywords(), "suggestions", sugg));
            for (String t : sugg) if (tips.size() < 3 && !tips.contains(t)) tips.add(t);
        }
        List<Prediction> preds = predRepo.findByUserIdOrderByCreatedAtDesc(uid).stream().filter(p -> id == (p.getCampaignId() == null ? -1 : p.getCampaignId())).toList();
        String cat = preds.isEmpty() ? null : preds.get(0).getCategory();

        List<Recommender.Item> items = Recommender.build(new Recommender.Facts(m, others, best, bestCtr, c.getPlatform().name(),
                ads.size(), creative.size(), cat, tips));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("campaign", c); out.put("metrics", m.toMap()); out.put("ads", ads.size()); out.put("creativeAnalyses", creative);
        out.put("predictions", preds.stream().limit(5).map(p -> Map.of("probability", p.getClickProbability(), "category", String.valueOf(p.getCategory()),
                "predictedClick", p.getPredictedClick(), "createdAt", String.valueOf(p.getCreatedAt()))).toList());
        out.put("measured", items.stream().filter(i -> i.kind().equals("MEASURED")).map(Recommender.Item::text).toList());
        out.put("recommendations", items.stream().filter(i -> i.kind().equals("GENERAL")).map(Recommender.Item::text).toList());
        out.put("note", "Measured findings come from your own data. Recommendations are general guidance, not guaranteed outcomes. Predicted click likelihood is not actual CTR.");
        return out;
    }

    @SuppressWarnings("unchecked")
    public String campaignCsv(long uid, long id) {
        Map<String, Object> r = campaignReport(uid, id);
        Campaign c = (Campaign) r.get("campaign");
        StringBuilder sb = new StringBuilder("section,key,value\n");
        row(sb, "campaign", "name", c.getName()); row(sb, "campaign", "product", c.getProduct()); row(sb, "campaign", "platform", c.getPlatform());
        row(sb, "campaign", "status", c.getStatus()); row(sb, "campaign", "budget", c.getBudget());
        ((Map<String, Object>) r.get("metrics")).forEach((k, v) -> row(sb, "metrics", k, v));
        for (Object o : (List<Object>) r.get("measured")) row(sb, "measured_finding", "", o);
        for (Object o : (List<Object>) r.get("recommendations")) row(sb, "general_recommendation", "", o);
        for (Object o : (List<Object>) r.get("predictions")) row(sb, "prediction", "", o);
        return sb.toString();
    }

    private static void row(StringBuilder sb, String section, String key, Object val) {
        sb.append(esc(section)).append(',').append(esc(key)).append(',').append(esc(String.valueOf(val))).append('\n');
    }
    private static String esc(String s) {
        String t = s.replace("\"", "\"\"");
        if (t.startsWith("=") || t.startsWith("+") || t.startsWith("-") || t.startsWith("@")) t = "'" + t;   // block spreadsheet formula injection
        return "\"" + t + "\"";
    }
}
