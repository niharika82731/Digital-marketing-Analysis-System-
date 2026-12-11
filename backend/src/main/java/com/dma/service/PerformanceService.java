package com.dma.service;

import com.dma.dto.Dtos.PerformanceRequest;
import com.dma.entity.*;
import com.dma.entity.Enums.Platform;
import com.dma.exception.ApiException;
import com.dma.repository.*;
import com.dma.util.CsvImporter;
import com.dma.util.Metrics;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Manual entry, CSV import and analytics for campaign results. */
@Service
public class PerformanceService {
    private final PerformanceRecordRepository repo;
    private final CampaignRepository campaigns;

    public PerformanceService(PerformanceRecordRepository repo, CampaignRepository campaigns) { this.repo = repo; this.campaigns = campaigns; }

    /** Sums of a group of records, turned into Metrics. */
    private static final class Agg {
        long imp, clk, conv; double spent, rev;
        void add(PerformanceRecord r) { imp += r.getImpressions(); clk += r.getClicks(); conv += r.getConversions(); spent += r.getAmountSpent().doubleValue(); rev += r.getRevenue().doubleValue(); }
        Metrics m() { return Metrics.of(imp, clk, conv, spent, rev); }
    }

    private Campaign owned(long uid, long id) {
        return campaigns.findByIdAndUserId(id, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Campaign not found"));
    }

    private static void checkFunnel(long imp, long clk, long conv) {
        if (clk > imp) throw new ApiException(HttpStatus.BAD_REQUEST, "Clicks cannot exceed impressions");
        if (conv > clk) throw new ApiException(HttpStatus.BAD_REQUEST, "Conversions cannot exceed clicks");
    }

    public PerformanceRecord add(long uid, PerformanceRequest r) {
        owned(uid, r.campaignId());
        checkFunnel(r.impressions(), r.clicks(), r.conversions());
        PerformanceRecord p = new PerformanceRecord();
        p.setCampaignId(r.campaignId()); p.setRecordDate(r.recordDate()); p.setPlatform(r.platform());
        p.setImpressions(r.impressions()); p.setClicks(r.clicks()); p.setConversions(r.conversions());
        p.setAmountSpent(r.amountSpent()); p.setRevenue(r.revenue());
        return repo.save(p);
    }

    public void delete(long uid, long id) {
        PerformanceRecord p = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Record not found"));
        owned(uid, p.getCampaignId());   // throws 404 if the campaign is not the user's
        repo.delete(p);
    }

    /** Records of the user's campaigns, optionally narrowed by campaign and date range. */
    List<PerformanceRecord> filtered(long uid, Long campaignId, LocalDate from, LocalDate to) {
        List<Long> ids = campaignId != null ? List.of(owned(uid, campaignId).getId())
                : campaigns.findByUserIdOrderByCreatedAtDesc(uid).stream().map(Campaign::getId).toList();
        if (ids.isEmpty()) return List.of();
        return repo.findByCampaignIdInOrderByRecordDateAsc(ids).stream()
                .filter(r -> from == null || !r.getRecordDate().isBefore(from))
                .filter(r -> to == null || !r.getRecordDate().isAfter(to)).toList();
    }

    public Metrics totalsFor(Collection<Long> campaignIds) {
        Agg a = new Agg();
        if (!campaignIds.isEmpty()) repo.findByCampaignIdInOrderByRecordDateAsc(campaignIds).forEach(a::add);
        return a.m();
    }

    public List<Map<String, Object>> list(long uid, Long campaignId, LocalDate from, LocalDate to) {
        Map<Long, String> names = campaigns.findByUserIdOrderByCreatedAtDesc(uid).stream().collect(Collectors.toMap(Campaign::getId, Campaign::getName));
        List<Map<String, Object>> out = new ArrayList<>();
        for (PerformanceRecord r : filtered(uid, campaignId, from, to)) {
            Agg a = new Agg(); a.add(r);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId()); m.put("campaignId", r.getCampaignId()); m.put("campaignName", names.get(r.getCampaignId()));
            m.put("date", r.getRecordDate()); m.put("platform", r.getPlatform()); m.putAll(a.m().toMap());
            out.add(m);
        }
        Collections.reverse(out);   // newest first
        return out;
    }

    public Map<String, Object> importCsv(long uid, MultipartFile file, Long campaignId) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".csv")) throw new ApiException(HttpStatus.BAD_REQUEST, "Please upload a .csv file");
        if (file.getSize() > 5 * 1024 * 1024) throw new ApiException(HttpStatus.BAD_REQUEST, "CSV is larger than 5 MB");
        String text;
        try { text = new String(file.getBytes(), StandardCharsets.UTF_8); } catch (Exception e) { throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the file"); }
        CsvImporter.Result res = CsvImporter.parse(text);
        if (res.headerError() != null) throw new ApiException(HttpStatus.BAD_REQUEST, res.headerError());

        Long defaultId = campaignId == null ? null : owned(uid, campaignId).getId();
        Map<String, Long> byName = new HashMap<>();
        campaigns.findByUserIdOrderByCreatedAtDesc(uid).forEach(c -> byName.putIfAbsent(c.getName().trim().toLowerCase(), c.getId()));
        List<String> errors = new ArrayList<>(res.errors());
        List<PerformanceRecord> toSave = new ArrayList<>();
        for (CsvImporter.Row row : res.rows()) {
            Long cid = (row.campaign() != null && !row.campaign().isBlank()) ? byName.get(row.campaign().trim().toLowerCase()) : defaultId;
            if (cid == null) { errors.add("Line " + row.line() + ": " + (row.campaign() == null || row.campaign().isBlank() ? "no campaign selected" : "campaign '" + row.campaign() + "' not found")); continue; }
            PerformanceRecord p = new PerformanceRecord();
            p.setCampaignId(cid); p.setRecordDate(row.date()); p.setPlatform(Platform.valueOf(row.platform()));
            p.setImpressions(row.impressions()); p.setClicks(row.clicks()); p.setConversions(row.conversions());
            p.setAmountSpent(row.amountSpent()); p.setRevenue(row.revenue());
            toSave.add(p);
        }
        repo.saveAll(toSave);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalRows", res.totalLines()); out.put("imported", toSave.size()); out.put("skipped", res.totalLines() - toSave.size());
        out.put("errors", errors.size() > 50 ? errors.subList(0, 50) : errors);
        return out;
    }

    public Map<String, Object> analytics(long uid, Long campaignId, LocalDate from, LocalDate to) {
        List<PerformanceRecord> recs = filtered(uid, campaignId, from, to);
        Map<String, String> names = new HashMap<>();
        campaigns.findByUserIdOrderByCreatedAtDesc(uid).forEach(c -> names.put(String.valueOf(c.getId()), c.getName()));
        Agg total = new Agg();
        Map<String, Agg> byDate = new TreeMap<>(), byPlatform = new TreeMap<>(), byCampaign = new TreeMap<>();
        for (PerformanceRecord r : recs) {
            total.add(r);
            byDate.computeIfAbsent(r.getRecordDate().toString(), k -> new Agg()).add(r);
            byPlatform.computeIfAbsent(r.getPlatform().name(), k -> new Agg()).add(r);
            byCampaign.computeIfAbsent(String.valueOf(r.getCampaignId()), k -> new Agg()).add(r);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totals", total.m().toMap());
        out.put("byDate", rows(byDate, "date", null));
        out.put("byPlatform", rows(byPlatform, "platform", null));
        out.put("byCampaign", rows(byCampaign, "campaignId", names));
        return out;
    }

    private static List<Map<String, Object>> rows(Map<String, Agg> groups, String keyName, Map<String, String> names) {
        List<Map<String, Object>> out = new ArrayList<>();
        groups.forEach((k, a) -> {
            Map<String, Object> m = new LinkedHashMap<>(); m.put(keyName, k);
            if (names != null) m.put("name", names.getOrDefault(k, k));
            m.putAll(a.m().toMap()); out.add(m);
        });
        return out;
    }
}
