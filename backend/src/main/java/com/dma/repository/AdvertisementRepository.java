package com.dma.repository;

import com.dma.entity.Advertisement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface AdvertisementRepository extends JpaRepository<Advertisement, Long> {
    List<Advertisement> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Advertisement> findByCampaignIdAndUserIdOrderByCreatedAtDesc(Long campaignId, Long userId);
    Optional<Advertisement> findByIdAndUserId(Long id, Long userId);
}
