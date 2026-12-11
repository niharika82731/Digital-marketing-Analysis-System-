package com.dma.repository;

import com.dma.entity.PerformanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PerformanceRecordRepository extends JpaRepository<PerformanceRecord, Long> {
    List<PerformanceRecord> findByCampaignIdInOrderByRecordDateAsc(Collection<Long> campaignIds);
}
