package com.dma.util;

import java.util.*;

/** Template-based ad copy generator. No external AI is needed. `variant` picks a different template each time. */
public final class AdTemplates {
    public record Content(String headline, String description, String caption, String cta, String hashtags) {}
    private AdTemplates() {}

    private static final Map<String, String[]> HEADLINES = Map.of(
        "professional", new String[]{"{p}: Built for {a}", "Discover {p}", "Elevate your day with {p}"},
        "friendly", new String[]{"Meet {p}, made for {a}", "Say hello to {p}", "{p} is here for you"},
        "persuasive", new String[]{"Why settle? Choose {p}", "Don't miss out on {p}", "{p}: the upgrade {a} deserve"},
        "playful", new String[]{"{p} just made things fun", "Ready for {p}?", "Your new favourite: {p}"},
        "urgent", new String[]{"Last chance: {p}", "{p} is going fast", "Act now: {p}"});
    private static final Map<String, String[]> OPENERS = Map.of(
        "professional", new String[]{"Introducing", "Presenting", "Discover"},
        "friendly", new String[]{"We'd love you to meet", "Say hello to", "Have you tried"},
        "persuasive", new String[]{"Make the smart choice with", "Experience the difference with", "Join the many who choose"},
        "playful", new String[]{"Guess what? It's", "Get ready for", "Hello, fun! Meet"},
        "urgent", new String[]{"Don't wait on", "Time is short for", "Grab"});

    private static String pick(String[] arr, int v) { return arr[Math.floorMod(v, arr.length)]; }
    private static String or(String s, String d) { return s == null || s.isBlank() ? d : s.trim(); }

    public static String ctaFor(String objective) {
        String o = or(objective, "").toLowerCase();
        if (o.contains("conver") || o.contains("sale")) return "Shop now";
        if (o.contains("traffic")) return "Visit us today";
        if (o.contains("lead")) return "Sign up today";
        if (o.contains("engage")) return "Join the conversation";
        return "Learn more";
    }

    public static Content generate(String product, String description, String audience, String platform,
                                   String objective, String offer, String tone, int variant) {
        String p = or(product, "our product"), a = or(audience, "everyone"), d = or(description, "");
        String t = or(tone, "professional").toLowerCase(); if (!HEADLINES.containsKey(t)) t = "professional";
        String o = or(offer, "");
        String headline = pick(HEADLINES.get(t), variant).replace("{p}", p).replace("{a}", a);
        StringBuilder desc = new StringBuilder(pick(OPENERS.get(t), variant)).append(' ').append(p).append(". ");
        if (!d.isEmpty()) desc.append(d.endsWith(".") ? d : d + ".").append(' ');
        desc.append("Made for ").append(a).append('.');
        if (!o.isEmpty()) desc.append(" ").append(o.endsWith(".") ? o : o + ".");
        String cta = ctaFor(objective);

        Set<String> tags = new LinkedHashSet<>();
        tags.add("#" + p.replaceAll("[^A-Za-z0-9]", ""));
        for (String w : d.split("\\W+")) { if (w.length() > 4 && tags.size() < 4) tags.add("#" + w.toLowerCase()); }
        String plat = or(platform, "").replaceAll("[^A-Za-z]", "");
        if (!plat.isEmpty()) tags.add("#" + plat);
        String obj = or(objective, "").replaceAll("[^A-Za-z]", "");
        if (!obj.isEmpty()) tags.add("#" + obj);
        tags.remove("#");
        String hashtags = String.join(" ", tags);

        String caption = headline + "\n\n" + desc + (o.isEmpty() ? "" : "\n\nOffer: " + o) + "\n\n" + cta + " 👉\n\n" + hashtags;
        return new Content(headline, desc.toString(), caption, cta, hashtags);
    }
}
