package com.dma.entity;

import com.dma.entity.Enums.AdType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

/** An advertisement (generated text ad, uploaded image, text ad or video). */
@Entity @Table(name = "advertisements") @Getter @Setter
public class Advertisement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "campaign_id") private Long campaignId;
    private String title;
    @Enumerated(EnumType.STRING) @Column(name = "ad_type") private AdType adType;
    private String headline;
    private String description;
    private String cta;
    @Column(name = "file_path") private String filePath;
    @Column(name = "file_name") private String fileName;
    @Column(name = "file_size") private Long fileSize;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
}
