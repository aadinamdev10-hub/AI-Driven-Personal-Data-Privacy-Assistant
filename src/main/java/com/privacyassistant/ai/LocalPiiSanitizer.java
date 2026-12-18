package com.privacyassistant.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic local PII detector & output leakage filter.
 * Used both as a zero-leakage pre-masking layer in Strict DP Mode and as an offline fallback.
 */
@Component
public class LocalPiiSanitizer {

    public record DetectedEntity(
            String type,
            String placeholder,
            String text,
            String reason,
            int start,
            int end
    ) {}

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(?:\\+?\\d{1,3}[-.\\s]?)?(?:\\(?\\d{3,5}\\)?[-.\\s]?)\\d{3,5}[-.\\s]?\\d{4}\\b");
    private static final Pattern ID_PATTERN =
            Pattern.compile("\\b(?:\\d{4}[\\s-]\\d{4}[\\s-]\\d{4}|\\d{3}-\\d{2}-\\d{4}|[A-Z]{5}\\d{4}[A-Z]|\\d{4}[A-Z]{2}\\d{6})\\b");
    private static final Pattern NAME_INTRO_PATTERN =
            Pattern.compile("\\b(?i:my name is|i am|i'm|name:)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+){0,2})");
    private static final Pattern INSTITUTE_PATTERN =
            Pattern.compile("\\b(?i:studying (?:in|at)|student (?:of|at)|graduated from|from)\\s+([A-Z][A-Za-z&.,'\\-\\s]{3,50}?(?:College|University|Institute|School|Academy)(?:\\s+of\\s+[A-Z][A-Za-z]+)*)");
    private static final Pattern LOCATION_PATTERN =
            Pattern.compile("\\b(?i:living (?:currently )?in|live in|residing in|located in|address is|from city)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)");

    public List<DetectedEntity> detect(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<DetectedEntity> entities = new ArrayList<>();

        addMatches(entities, EMAIL_PATTERN.matcher(text), 0, "email", "[REDACTED_EMAIL]",
                "This is a personal email address.");
        addMatches(entities, PHONE_PATTERN.matcher(text), 0, "phone", "[REDACTED_PHONE]",
                "This is a personal phone number.");
        addMatches(entities, ID_PATTERN.matcher(text), 0, "identifier", "[REDACTED_ID]",
                "This is a government or institutional identification number.");
        addMatches(entities, NAME_INTRO_PATTERN.matcher(text), 1, "name", "[REDACTED_NAME]",
                "This is a person's full name.");
        addMatches(entities, INSTITUTE_PATTERN.matcher(text), 1, "institute/college/university", "[REDACTED_INSTITUTE]",
                "This is the name of an educational institution.");
        addMatches(entities, LOCATION_PATTERN.matcher(text), 1, "address/location", "[REDACTED_LOCATION]",
                "This is a city or geographic location.");

        entities.sort(Comparator.comparingInt(DetectedEntity::start));
        return deduplicateOverlaps(entities);
    }

    public String redact(String rawText, List<DetectedEntity> entities) {
        if (rawText == null || entities.isEmpty()) {
            return rawText;
        }
        StringBuilder sb = new StringBuilder();
        int cursor = 0;
        for (DetectedEntity entity : entities) {
            if (entity.start() < cursor || entity.end() > rawText.length()) {
                continue;
            }
            sb.append(rawText, cursor, entity.start());
            sb.append(entity.placeholder());
            cursor = entity.end();
        }
        sb.append(rawText, cursor, rawText.length());
        return sb.toString();
    }

    /**
     * Post-generation safety filter verifying no raw emails, phone numbers, or sensitive IDs
     * leaked in the LLM response.
     */
    public String filterOutputLeaks(String responseText) {
        if (responseText == null || responseText.isBlank()) {
            return responseText;
        }
        String filtered = EMAIL_PATTERN.matcher(responseText).replaceAll("[REDACTED_EMAIL]");
        filtered = PHONE_PATTERN.matcher(filtered).replaceAll("[REDACTED_PHONE]");
        filtered = ID_PATTERN.matcher(filtered).replaceAll("[REDACTED_ID]");
        return filtered;
    }

    public String polishText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String trimmed = text.trim();
        StringBuilder sb = new StringBuilder(trimmed.length());
        boolean capitalizeNext = true;
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (capitalizeNext && Character.isLetter(c)) {
                sb.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                sb.append(c);
                if (c == '.' || c == '!' || c == '?') {
                    capitalizeNext = true;
                } else if (!Character.isWhitespace(c)) {
                    capitalizeNext = false;
                }
            }
        }
        String result = sb.toString();
        for (String acronym : List.of("B.Tech", "CSE", "OIST", "GDPR", "HIPAA", "DP")) {
            result = result.replaceAll("(?i)\\b" + Pattern.quote(acronym) + "\\b", acronym);
        }
        return result;
    }

    private void addMatches(List<DetectedEntity> out, Matcher matcher, int group,
                            String type, String placeholder, String reason) {
        while (matcher.find()) {
            String value = matcher.group(group);
            if (value == null || value.isBlank()) continue;
            out.add(new DetectedEntity(type, placeholder, value.trim(), reason,
                    matcher.start(group), matcher.end(group)));
        }
    }

    private List<DetectedEntity> deduplicateOverlaps(List<DetectedEntity> sorted) {
        List<DetectedEntity> clean = new ArrayList<>();
        int lastEnd = -1;
        for (DetectedEntity e : sorted) {
            if (e.start() >= lastEnd) {
                clean.add(e);
                lastEnd = e.end();
            }
        }
        return clean;
    }
}
