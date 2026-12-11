package com.dma.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

/** Result of analysing one advertisement. `observations` holds the full analysis as JSON text. */
@Entity @Table(name = "creative_analysis") @Getter @Setter
public class CreativeAnalysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "advertisement_id", nullable = false) private Long advertisementId;
    @Column(name = "extracted_text") private String extractedText;
    private Integer width;
    private Integer height;
    private Double brightness;
    @Column(name = "text_coverage") private Double textCoverage;
    private String keywords;
    private String observations;
    private String suggestions;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
}
