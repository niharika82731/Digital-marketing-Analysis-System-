package com.dma.repository;

import com.dma.entity.CreativeAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CreativeAnalysisRepository extends JpaRepository<CreativeAnalysis, Long> {
    Optional<CreativeAnalysis> findTopByAdvertisementIdOrderByCreatedAtDesc(Long advertisementId);
}
