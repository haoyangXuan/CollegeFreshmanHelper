package com.example.collegefreshmanhelper.rag.vo;

import lombok.Data;

/**
 * 大模型提炼出的知识草稿。
 */
@Data
public class KnowledgeDraftVO {

    private String questionText;
    private String answerText;
    private String category;
    private String contextText;
}
