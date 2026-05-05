package com.example.collegefreshmanhelper.admin.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 后台触发候选扫描后的统计结果。
 */
@Data
@AllArgsConstructor
public class AdminKnowledgeCandidateScanResultVO {

    private int createdCount;
    private int skippedCount;
}
