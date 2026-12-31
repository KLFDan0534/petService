package com.pet.pet.service;

import java.util.Locale;
import java.util.Map;

/**
 * 照护动态类型的展示文案映射，用于通知正文、AI 报告摘要等面向用户的文本。
 */
public final class CareRecordTypeLabel {

    private static final Map<String, String> LABELS = Map.of(
            "feed", "喂食",
            "activity", "活动",
            "medication", "用药",
            "health", "健康",
            "note", "日志",
            "health_issue", "健康异常",
            "diet", "饮食异常",
            "behavior", "行为异常",
            "emergency", "紧急情况",
            "photo", "照片"
    );

    private CareRecordTypeLabel() {
    }

    /** 返回类型对应的中文文案；未知类型原样返回，空白时返回「照护记录」。 */
    public static String labelOf(String type) {
        if (type == null || type.isBlank()) {
            return "照护记录";
        }
        String trimmed = type.trim();
        return LABELS.getOrDefault(trimmed.toLowerCase(Locale.ROOT), trimmed);
    }
}
