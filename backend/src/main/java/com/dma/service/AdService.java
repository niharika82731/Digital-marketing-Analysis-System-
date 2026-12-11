package com.dma.service;

import com.dma.dto.Dtos.*;
import com.dma.entity.*;
import com.dma.entity.Enums.AdType;
import com.dma.exception.ApiException;
import com.dma.repository.*;
import com.dma.util.AdTemplates;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Template-based ad generation, saving and listing. */
@Service
public class AdService {
    private final GeneratedAdvertisementRepository generated;
    private final AdvertisementRepository ads;
    private final CampaignService campaigns;

    public AdService(GeneratedAdvertisementRepository generated, AdvertisementRepository ads, CampaignService campaigns) {
        this.generated = generated; this.ads = ads; this.campaigns = campaigns;
    }

    public AdTemplates.Content generate(GenerateRequest r) {
        return AdTemplates.generate(r.product(), r.description(), r.targetAudience(), r.platform(), r.objective(), r.offer(), r.tone(),
                r.variant() == null ? 0 : r.variant());
    }

    /** Saves the copy AND creates a matching Advertisement row, so dashboards and campaigns can count and list it. */
    @Transactional
    public GeneratedAdvertisement save(long uid, SaveGeneratedRequest r) {
        if (r.campaignId() != null) campaigns.owned(uid, r.campaignId());
        GeneratedAdvertisement g = new GeneratedAdvertisement();
        g.setUserId(uid); g.setCampaignId(r.campaignId()); g.setProduct(r.product()); g.setPlatform(r.platform()); g.setTone(r.tone());
        g.setHeadline(r.headline()); g.setDescription(r.description()); g.setCaption(r.caption()); g.setCta(r.cta()); g.setHashtags(r.hashtags());
        g = generated.save(g);
        Advertisement ad = new Advertisement();
        ad.setUserId(uid); ad.setCampaignId(r.campaignId()); ad.setTitle(r.product() + " ad"); ad.setAdType(AdType.TEXT);
        ad.setHeadline(r.headline()); ad.setDescription(r.description()); ad.setCta(r.cta());
        ads.save(ad);
        return g;
    }

    public List<GeneratedAdvertisement> list(long uid) { return generated.findByUserIdOrderByCreatedAtDesc(uid); }

    public void delete(long uid, long id) {
        generated.delete(generated.findByIdAndUserId(id, uid).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Saved ad not found")));
    }
}
