package com.dma.entity;

import com.dma.entity.Enums.Platform;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Actual results of a campaign on one date and platform. */
@Entity @Table(name = "performance_records") @Getter @Setter
public class PerformanceRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "campaign_id", nullable = false) private Long campaignId;
    @Column(name = "record_date", nullable = false) private LocalDate recordDate;
    @Enumerated(EnumType.STRING) private Platform platform;
    private Long impressions;
    private Long clicks;
    private Long conversions;
    @Column(name = "amount_spent") private BigDecimal amountSpent;
    private BigDecimal revenue;
}
