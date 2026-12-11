package com.dma.dto;

import com.dma.entity.Enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Request bodies for the feature APIs (validated automatically by @Valid). */
public final class Dtos {
    private Dtos() {}

    public record CampaignRequest(
        @NotBlank(message = "Campaign name is required") @Size(max = 150) String name,
        @NotBlank(message = "Product or service is required") @Size(max = 150) String product,
        @NotNull(message = "Platform is required") Platform platform,
        @Size(max = 100) String objective, @Size(max = 255) String targetAudience, @Size(max = 30) String ageGroup,
        @Size(max = 150) String targetLocation,
        @DecimalMin(value = "0.0", message = "Budget cannot be negative") BigDecimal budget,
        LocalDate startDate, LocalDate endDate, CampaignStatus status) {}

    public record PerformanceRequest(
        @NotNull(message = "Choose a campaign") Long campaignId,
        @NotNull(message = "Date is required") LocalDate recordDate,
        @NotNull(message = "Platform is required") Platform platform,
        @NotNull @Min(value = 0, message = "Impressions cannot be negative") Long impressions,
        @NotNull @Min(value = 0, message = "Clicks cannot be negative") Long clicks,
        @NotNull @Min(value = 0, message = "Conversions cannot be negative") Long conversions,
        @NotNull @DecimalMin(value = "0.0", message = "Amount spent cannot be negative") BigDecimal amountSpent,
        @NotNull @DecimalMin(value = "0.0", message = "Revenue cannot be negative") BigDecimal revenue) {}

    public record GenerateRequest(@NotBlank(message = "Product or service name is required") String product, String description,
                                  String targetAudience, String platform, String objective, String offer, String tone, Integer variant) {}

    public record SaveGeneratedRequest(@NotBlank String product, String platform, String tone,
                                       @NotBlank(message = "Headline is required") String headline,
                                       String description, String caption, String cta, String hashtags, Long campaignId) {}

    public record TextAdRequest(String title, String headline, String description, String promoText, String cta, Long campaignId) {}

    public record PredictionRequest(Long campaignId, Long advertisementId, @NotNull Map<String, Object> features) {}
}
