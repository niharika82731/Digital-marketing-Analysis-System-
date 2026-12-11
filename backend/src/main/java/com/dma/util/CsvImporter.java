
package com.dma.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class CsvImporter {

    public record Row(int line, LocalDate date, String platform, long impressions,
                      long clicks, long conversions, BigDecimal amountSpent,
                      BigDecimal revenue, String campaign) {}

    public record Result(List<Row> rows, List<String> errors,
                         String headerError, int totalLines) {}

    public static final List<String> REQUIRED = List.of(
            "date", "platform", "impressions", "clicks",
            "conversions", "amount_spent", "revenue"
    );

    private static final String[] DATE_FORMATS = {
            "yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy"
    };

    private static final Map<String, String> PLATFORMS = Map.of(
            "INSTAGRAM", "INSTAGRAM",
            "FACEBOOK", "FACEBOOK",
            "GOOGLEADS", "GOOGLE_ADS",
            "GOOGLE", "GOOGLE_ADS",
            "YOUTUBE", "YOUTUBE"
    );

    private CsvImporter() {}

    public static Result parse(String text) {
        List<Row> rows = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return new Result(rows, errors, "The file is empty", 0);
        }

        text = text.replace("\uFEFF", "");
        String[] lines = text.split("\\r?\\n");

        List<String> header = new ArrayList<>();
        for (String h : splitLine(lines[0])) {
            String normalized = h.trim()
                    .replace("\"", "")
                    .toLowerCase(Locale.ROOT)
                    .replace(' ', '_');
            header.add(normalized);
        }

        List<String> missing = new ArrayList<>(REQUIRED);
        missing.removeAll(header);

        if (!missing.isEmpty()) {
            return new Result(rows, errors,
                    "Missing required column(s): " + String.join(", ", missing)
                    + ". Expected: " + String.join(", ", REQUIRED), 0);
        }

        int total = 0;

        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;

            total++;
            int ln = i + 1;
            List<String> c = splitLine(lines[i]);

            if (c.size() < header.size()) {
                errors.add("Line " + ln + ": expected " + header.size()
                        + " columns but found " + c.size());
                continue;
            }

            try {
                Map<String, String> v = new HashMap<>();

                for (int k = 0; k < header.size(); k++) {
                    v.put(header.get(k), c.get(k).trim());
                }

                LocalDate date = parseDate(v.get("date"));

                String platform = PLATFORMS.get(
                        v.get("platform").toUpperCase(Locale.ROOT)
                                .replaceAll("[^A-Z]", "")
                );

                if (platform == null) {
                    throw new IllegalArgumentException(
                            "unknown platform '" + v.get("platform")
                            + "' (use Instagram, Facebook, Google Ads or YouTube)"
                    );
                }

                long imp = num(v, "impressions");
                long clk = num(v, "clicks");
                long cnv = num(v, "conversions");

                BigDecimal spent = dec(v, "amount_spent");
                BigDecimal rev = dec(v, "revenue");

                if (clk > imp) {
                    throw new IllegalArgumentException("clicks cannot exceed impressions");
                }

                if (cnv > clk) {
                    throw new IllegalArgumentException("conversions cannot exceed clicks");
                }

                rows.add(new Row(ln, date, platform, imp, clk, cnv,
                        spent, rev, v.get("campaign")));

            } catch (IllegalArgumentException e) {
                errors.add("Line " + ln + ": " + e.getMessage());
            }
        }

        return new Result(rows, errors, null, total);
    }

    static LocalDate parseDate(String s) {
        for (String f : DATE_FORMATS) {
            try {
                return LocalDate.parse(s.trim(), DateTimeFormatter.ofPattern(f));
            } catch (Exception ignored) {}
        }

        throw new IllegalArgumentException(
                "invalid date '" + s + "' (use yyyy-MM-dd)"
        );
    }

    static long num(Map<String, String> v, String k) {
        try {
            long n = Long.parseLong(v.get(k).trim());

            if (n < 0) {
                throw new IllegalArgumentException(k + " cannot be negative");
            }

            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    k + " must be a whole number, got '" + v.get(k) + "'"
            );
        }
    }

    static BigDecimal dec(Map<String, String> v, String k) {
        try {
            BigDecimal n = new BigDecimal(v.get(k).trim());

            if (n.signum() < 0) {
                throw new IllegalArgumentException(k + " cannot be negative");
            }

            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    k + " must be a number, got '" + v.get(k) + "'"
            );
        }
    }

    static List<String> splitLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean q = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);

            if (ch == '"') {
                if (q && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    q = !q;
                }
            } else if (ch == ',' && !q) {
                out.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }

        out.add(sb.toString().trim());
        return out;
    }
}
