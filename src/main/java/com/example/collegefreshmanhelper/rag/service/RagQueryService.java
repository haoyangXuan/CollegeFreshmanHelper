package com.example.collegefreshmanhelper.rag.service;

import com.example.collegefreshmanhelper.rag.dto.AssistantStreamAskRequest;
import com.example.collegefreshmanhelper.rag.vo.AssistantStreamChunkVO;

import java.util.function.Consumer;

public interface RagQueryService {

    /**
     * 处理流式问答请求，通过回调持续输出分块。
     */
    void streamAsk(AssistantStreamAskRequest request, Consumer<AssistantStreamChunkVO> chunkConsumer);
}
