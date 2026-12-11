package com.dma.service;

import com.dma.dto.Dtos.CampaignRequest;
import com.dma.entity.*;
import com.dma.entity.Enums.*;
import com.dma.exception.ApiException;
import com.dma.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.util.*;

/** Campaign CRUD. Every method takes the owner's user id so users can never touch each other's data. */
@Service
public class CampaignService {
    private final CampaignRepository repo;
    private final AdvertisementRepository ads;
    private final PerformanceService perf;

    public CampaignService(CampaignRepository repo, AdvertisementRepository ads, PerformanceService perf) {
        this.repo = repo; this.ads = ads; this.perf = perf;
    }

    public Campaign owned(long uid, long id) {
        return repo.findByIdAndUserId(id, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Campaign not found"));
    }

    public List<Campaign> list(long uid, String q, Platform platform, CampaignStatus status) {
        String needle = q == null ? "" : q.trim().toLowerCase();
        return repo.findByUserIdOrderByCreatedAtDesc(uid).stream()
                .filter(c -> needle.isEmpty() || c.getName().toLowerCase().contains(needle) || c.getProduct().toLowerCase().contains(needle))
                .filter(c -> platform == null || c.getPlatform() == platform)
                .filter(c -> status == null || c.getStatus() == status).toList();
    }

    public Map<String, Object> detail(long uid, long id) {
        Campaign c = owned(uid, id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("campaign", c);
        m.put("ads", ads.findByCampaignIdAndUserIdOrderByCreatedAtDesc(id, uid));
        m.put("metrics", perf.totalsFor(List.of(id)).toMap());
        return m;
    }

    public Campaign create(long uid, CampaignRequest r) { Campaign c = new Campaign(); c.setUserId(uid); return repo.save(apply(c, r)); }
    public Campaign update(long uid, long id, CampaignRequest r) { return repo.save(apply(owned(uid, id), r)); }
    public void delete(long uid, long id) { repo.delete(owned(uid, id)); }

    private Campaign apply(Campaign c, CampaignRequest r) {
        if (r.startDate() != null && r.endDate() != null && r.endDate().isBefore(r.startDate()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "End date cannot be before start date");
        c.setName(r.name().trim()); c.setProduct(r.product().trim()); c.setPlatform(r.platform());
        c.setObjective(r.objective()); c.setTargetAudience(r.targetAudience()); c.setAgeGroup(r.ageGroup());
        c.setTargetLocation(r.targetLocation()); c.setBudget(r.budget() == null ? java.math.BigDecimal.ZERO : r.budget());
        c.setStartDate(r.startDate()); c.setEndDate(r.endDate()); c.setStatus(r.status() == null ? CampaignStatus.DRAFT : r.status());
        return c;
    }
}
