package com.example.collegefreshmanhelper.forum.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 文本审核结果对象。
 *
 * <p>统一对外暴露三种决策：
 * PASS：审核通过，可直接发布
 * REVIEW：需要人工复核，先进入审核中
 * REJECT：审核拒绝，直接驳回
 */
@Data
@AllArgsConstructor
public class TextModerationResult {

    private Decision decision;
    private String reason;
    private List<String> hitLabels;

    public static TextModerationResult pass() {
        return new TextModerationResult(Decision.PASS, null, List.of());
    }

    public static TextModerationResult review(String reason, List<String> hitLabels) {
        return new TextModerationResult(Decision.REVIEW, reason, hitLabels == null ? List.of() : hitLabels);
    }

    public static TextModerationResult reject(String reason, List<String> hitLabels) {
        return new TextModerationResult(Decision.REJECT, reason, hitLabels == null ? List.of() : hitLabels);
    }

    public enum Decision {
        PASS,
        REVIEW,
        REJECT
    }
}
