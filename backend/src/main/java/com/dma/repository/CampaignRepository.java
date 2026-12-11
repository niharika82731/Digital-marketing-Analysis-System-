package com.dma.repository;

import com.dma.entity.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Campaign> findByIdAndUserId(Long id, Long userId);
}
