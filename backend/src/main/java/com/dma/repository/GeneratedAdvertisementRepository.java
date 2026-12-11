package com.dma.repository;

import com.dma.entity.GeneratedAdvertisement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface GeneratedAdvertisementRepository extends JpaRepository<GeneratedAdvertisement, Long> {
    List<GeneratedAdvertisement> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<GeneratedAdvertisement> findByIdAndUserId(Long id, Long userId);
}
