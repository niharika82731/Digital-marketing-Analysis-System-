package com.dma.entity;

import com.dma.entity.Enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One marketing campaign owned by one user (user_id is a foreign key to users). */
@Entity @Table(name = "campaigns") @Getter @Setter
public class Campaign {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    private String name;
    private String product;
    @Enumerated(EnumType.STRING) private Platform platform;
    private String objective;
    @Column(name = "target_audience") private String targetAudience;
    @Column(name = "age_group") private String ageGroup;
    @Column(name = "target_location") private String targetLocation;
    private BigDecimal budget;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Enumerated(EnumType.STRING) private CampaignStatus status;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
}
