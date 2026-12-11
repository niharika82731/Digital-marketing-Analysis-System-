package com.dma.service;

import com.dma.dto.Dtos.PredictionRequest;
import com.dma.entity.Prediction;
import com.dma.exception.ApiException;
import com.dma.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.util.*;

/** Sends features to the Python Random Forest and stores the answer. */
@Service
public class PredictionService {
    private final MlClient ml;
    private final PredictionRepository repo;
    private final CampaignService campaigns;
    private final AdvertisementRepository ads;
    private final ObjectMapper mapper = new ObjectMapper();

    public PredictionService(MlClient ml, PredictionRepository repo, CampaignService campaigns, AdvertisementRepository ads) {
        this.ml = ml; this.repo = repo; this.campaigns = campaigns; this.ads = ads;
    }

    public Map<String, Object> modelInfo() { return ml.get("/model/info"); }
    public Map<String, Object> health() { return ml.get("/health"); }

    public Map<String, Object> predict(long uid, PredictionRequest r) {
        if (r.campaignId() != null) campaigns.owned(uid, r.campaignId());
        if (r.advertisementId() != null && ads.findByIdAndUserId(r.advertisementId(), uid).isEmpty())
            throw new ApiException(HttpStatus.NOT_FOUND, "Advertisement not found");
        Map<String, Object> res = ml.postJson("/predict", Map.of("features", r.features()));
        try {
            Prediction p = new Prediction();
            p.setUserId(uid); p.setCampaignId(r.campaignId()); p.setAdvertisementId(r.advertisementId());
            p.setInputFeatures(mapper.writeValueAsString(r.features()));
            p.setClickProbability(((Number) res.get("click_probability")).doubleValue());
            p.setPredictedClick(((Number) res.get("predicted_click")).intValue());
            p.setCategory((String) res.get("category")); p.setModelVersion((String) res.get("model_version"));
            p = repo.save(p);
            Map<String, Object> out = new LinkedHashMap<>(res); out.put("id", p.getId());
            return out;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the prediction"); }
    }

    public List<Prediction> history(long uid) { return repo.findByUserIdOrderByCreatedAtDesc(uid).stream().limit(50).toList(); }
}
