package com.dma.controller;

import com.dma.service.AuthService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * Dashboard numbers for the logged-in user, computed from MySQL.
 * A new user has no data yet, so everything is 0 / empty until Phase 2 adds campaigns and records.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final JdbcTemplate jdbc;
    private final AuthService auth;
    public DashboardController(JdbcTemplate jdbc, AuthService auth) { this.jdbc = jdbc; this.auth = auth; }

    @GetMapping("/summary")
    public Map<String, Object> summary(Authentication a) {
        long uid = auth.byEmail((String) a.getPrincipal()).getId();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalCampaigns", jdbc.queryForObject("SELECT COUNT(*) FROM campaigns WHERE user_id=?", Long.class, uid));
        out.put("totalAds", jdbc.queryForObject("SELECT COUNT(*) FROM advertisements WHERE user_id=?", Long.class, uid));

        Map<String, Object> t = jdbc.queryForMap(
            "SELECT COALESCE(SUM(p.impressions),0) i, COALESCE(SUM(p.clicks),0) c, COALESCE(SUM(p.conversions),0) v, " +
            "COALESCE(SUM(p.amount_spent),0) s FROM performance_records p JOIN campaigns c ON p.campaign_id=c.id WHERE c.user_id=?", uid);
        double imp = ((Number) t.get("i")).doubleValue(), clk = ((Number) t.get("c")).doubleValue(), cnv = ((Number) t.get("v")).doubleValue();
        out.put("totalImpressions", (long) imp);
        out.put("totalClicks", (long) clk);
        out.put("totalConversions", (long) cnv);
        out.put("totalSpend", ((Number) t.get("s")).doubleValue());
        // Safe division: zero denominators give 0 instead of an error.
        out.put("avgCtr", imp == 0 ? 0 : clk / imp * 100);
        out.put("avgConversionRate", clk == 0 ? 0 : cnv / clk * 100);

        out.put("timeline", jdbc.queryForList(
            "SELECT p.record_date AS date, SUM(p.impressions) impressions, SUM(p.clicks) clicks, SUM(p.conversions) conversions " +
            "FROM performance_records p JOIN campaigns c ON p.campaign_id=c.id WHERE c.user_id=? GROUP BY p.record_date ORDER BY p.record_date", uid));
        out.put("platforms", jdbc.queryForList(
            "SELECT p.platform AS platform, SUM(p.impressions) impressions, SUM(p.clicks) clicks, SUM(p.conversions) conversions " +
            "FROM performance_records p JOIN campaigns c ON p.campaign_id=c.id WHERE c.user_id=? GROUP BY p.platform", uid));
        out.put("recentCampaigns", jdbc.queryForList(
            "SELECT id, name, platform, status, created_at AS createdAt FROM campaigns WHERE user_id=? ORDER BY created_at DESC LIMIT 5", uid));
        out.put("recentAnalyses", jdbc.queryForList(
            "SELECT a.id, a.title, a.ad_type AS type, ca.created_at AS analysedAt FROM creative_analysis ca JOIN advertisements a ON ca.advertisement_id=a.id " +
            "WHERE a.user_id=? ORDER BY ca.created_at DESC LIMIT 5", uid));
        return out;
    }
}
