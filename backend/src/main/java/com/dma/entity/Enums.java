package com.dma.entity;

/** Shared enums. Values are stored as text in MySQL. */
public final class Enums {
    private Enums() {}
    public enum Platform { INSTAGRAM, FACEBOOK, GOOGLE_ADS, YOUTUBE }
    public enum CampaignStatus { DRAFT, ACTIVE, PAUSED, COMPLETED }
    public enum AdType { IMAGE, TEXT, VIDEO }
}
