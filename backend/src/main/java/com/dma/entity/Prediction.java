package com.dma.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

/** One click-likelihood prediction from the ML service. */
@Entity @Table(name = "predictions") @Getter @Setter
public class Prediction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "campaign_id") private Long campaignId;
    @Column(name = "advertisement_id") private Long advertisementId;
    @Column(name = "input_features", nullable = false) private String inputFeatures;
    @Column(name = "click_probability", nullable = false) private Double clickProbability;
    @Column(name = "predicted_click", nullable = false) private Integer predictedClick;
    private String category;
    @Column(name = "model_version") private String modelVersion;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
}
