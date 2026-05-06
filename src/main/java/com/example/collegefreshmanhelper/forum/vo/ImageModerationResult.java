package com.example.collegefreshmanhelper.forum.vo;

import lombok.Getter;

import java.util.List;

@Getter
public class ImageModerationResult {

    private final Decision decision;
    private final String reason;
    private final List<String> labels;

    private ImageModerationResult(Decision decision, String reason, List<String> labels) {
        this.decision = decision;
        this.reason = reason;
        this.labels = labels == null ? List.of() : List.copyOf(labels);
    }

    public static ImageModerationResult pass() {
        return new ImageModerationResult(Decision.PASS, null, List.of());
    }

    public static ImageModerationResult review(String reason, List<String> labels) {
        return new ImageModerationResult(Decision.REVIEW, reason, labels);
    }

    public static ImageModerationResult reject(String reason, List<String> labels) {
        return new ImageModerationResult(Decision.REJECT, reason, labels);
    }

    public enum Decision {
        PASS,
        REVIEW,
        REJECT
    }
}
