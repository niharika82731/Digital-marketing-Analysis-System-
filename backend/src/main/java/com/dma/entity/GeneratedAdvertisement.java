package com.dma.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

/** Ad copy produced by the template generator and saved by the user. */
@Entity @Table(name = "generated_advertisements") @Getter @Setter
public class GeneratedAdvertisement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "campaign_id") private Long campaignId;
    private String product;
    private String platform;
    private String tone;
    private String headline;
    private String description;
    private String caption;
    private String cta;
    private String hashtags;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
}
