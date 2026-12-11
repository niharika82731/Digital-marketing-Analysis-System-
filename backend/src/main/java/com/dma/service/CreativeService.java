package com.dma.service;

import com.dma.dto.Dtos.TextAdRequest;
import com.dma.entity.*;
import com.dma.entity.Enums.AdType;
import com.dma.exception.ApiException;
import com.dma.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;
import java.util.*;

/** Creative analysis: stores the upload locally, asks the Python service to analyse it, saves the result. */
@Service
public class CreativeService {
    private static final Map<AdType, Set<String>> EXT = Map.of(AdType.IMAGE, Set.of("jpg", "jpeg", "png", "webp"), AdType.VIDEO, Set.of("mp4"));
    private final MlClient ml;
    private final AdvertisementRepository ads;
    private final CreativeAnalysisRepository analyses;
    private final CampaignService campaigns;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String uploadDir;

    public CreativeService(MlClient ml, AdvertisementRepository ads, CreativeAnalysisRepository analyses, CampaignService campaigns,
                           @Value("${app.upload-dir}") String uploadDir) {
        this.ml = ml; this.ads = ads; this.analyses = analyses; this.campaigns = campaigns; this.uploadDir = uploadDir;
    }

    public Map<String, Object> analyzeFile(long uid, MultipartFile file, AdType type, Long campaignId, String title) {
        if (file == null || file.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Please choose a file");
        String original = file.getOriginalFilename() == null ? "file" : Paths.get(file.getOriginalFilename()).getFileName().toString();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!EXT.get(type).contains(ext)) throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type. Allowed: " + String.join(", ", EXT.get(type)));
        if (campaignId != null) campaigns.owned(uid, campaignId);
        try {
            byte[] bytes = file.getBytes();
            // Analyse first; if the ML service is down nothing is stored.
            Map<String, Object> result = ml.postFile(type == AdType.IMAGE ? "/analyze/image" : "/analyze/video", original, bytes);
            Path dir = Paths.get(uploadDir, String.valueOf(uid)); Files.createDirectories(dir);
            Path path = dir.resolve(UUID.randomUUID() + "." + ext); Files.write(path, bytes);
            Advertisement ad = new Advertisement();
            ad.setUserId(uid); ad.setCampaignId(campaignId); ad.setAdType(type);
            ad.setTitle(title == null || title.isBlank() ? original : title.trim());
            ad.setFilePath(path.toString()); ad.setFileName(original); ad.setFileSize(file.getSize());
            ad = ads.save(ad);
            return saveAnalysis(ad, result);
        } catch (java.io.IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the uploaded file");
        }
    }

    public Map<String, Object> analyzeText(long uid, TextAdRequest r) {
        boolean empty = allBlank(r.headline(), r.description(), r.promoText(), r.cta());
        if (empty) throw new ApiException(HttpStatus.BAD_REQUEST, "Enter at least a headline, description or promotional text");
        if (r.campaignId() != null) campaigns.owned(uid, r.campaignId());
        Map<String, Object> body = new HashMap<>();
        body.put("headline", nz(r.headline())); body.put("description", nz(r.description()));
        body.put("promo_text", nz(r.promoText())); body.put("cta", nz(r.cta()));
        Map<String, Object> result = ml.postJson("/analyze/text", body);
        Advertisement ad = new Advertisement();
        ad.setUserId(uid); ad.setCampaignId(r.campaignId()); ad.setAdType(AdType.TEXT);
        ad.setTitle(r.title() == null || r.title().isBlank() ? (nz(r.headline()).isBlank() ? "Text ad" : r.headline().trim()) : r.title().trim());
        ad.setHeadline(r.headline()); ad.setDescription(r.description()); ad.setCta(r.cta());
        return saveAnalysis(ads.save(ad), result);
    }

    private static boolean allBlank(String... v) { for (String s : v) if (s != null && !s.isBlank()) return false; return true; }
    private static String nz(String s) { return s == null ? "" : s; }

    @SuppressWarnings("unchecked")
    private Map<String, Object> saveAnalysis(Advertisement ad, Map<String, Object> result) {
        try {
            Map<String, Object> stored = new LinkedHashMap<>(result);
            if (result.get("frames") instanceof List<?> frames) {           // do not store big base64 thumbnails in MySQL
                List<Map<String, Object>> slim = new ArrayList<>();
                for (Object f : frames) { Map<String, Object> c = new LinkedHashMap<>((Map<String, Object>) f); c.remove("image_base64"); slim.add(c); }
                stored.put("frames", slim);
            }
            CreativeAnalysis a = new CreativeAnalysis();
            a.setAdvertisementId(ad.getId());
            a.setExtractedText((String) result.getOrDefault("extracted_text", ""));
            a.setWidth(result.get("width") instanceof Number n ? n.intValue() : null);
            a.setHeight(result.get("height") instanceof Number n ? n.intValue() : null);
            a.setBrightness(result.get("brightness") instanceof Number n ? n.doubleValue() : null);
            a.setTextCoverage(result.get("text_coverage_percent") instanceof Number n ? n.doubleValue() : null);
            a.setKeywords(result.get("keywords") instanceof List<?> k ? String.join(", ", k.stream().map(String::valueOf).toList()) : "");
            a.setObservations(mapper.writeValueAsString(stored));
            a.setSuggestions(mapper.writeValueAsString(result.getOrDefault("suggestions", List.of())));
            a = analyses.save(a);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("advertisementId", ad.getId()); out.put("analysisId", a.getId()); out.put("analysis", result);
            return out;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the analysis");
        }
    }

    public List<Map<String, Object>> history(long uid) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Advertisement ad : ads.findByUserIdOrderByCreatedAtDesc(uid)) {
            Optional<CreativeAnalysis> a = analyses.findTopByAdvertisementIdOrderByCreatedAtDesc(ad.getId());
            if (a.isEmpty()) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("advertisementId", ad.getId()); m.put("title", ad.getTitle()); m.put("type", ad.getAdType());
            m.put("campaignId", ad.getCampaignId()); m.put("analysedAt", a.get().getCreatedAt()); m.put("keywords", a.get().getKeywords());
            out.add(m);
            if (out.size() >= 30) break;
        }
        return out;
    }

    public Map<String, Object> get(long uid, long adId) {
        Advertisement ad = ads.findByIdAndUserId(adId, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Advertisement not found"));
        CreativeAnalysis a = analyses.findTopByAdvertisementIdOrderByCreatedAtDesc(adId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No analysis for this ad"));
        try {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("advertisementId", ad.getId()); out.put("analysisId", a.getId());
            out.put("analysis", mapper.readValue(a.getObservations(), new TypeReference<Map<String, Object>>() {}));
            return out;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Stored analysis is unreadable"); }
    }
}
