package com.example.collegefreshmanhelper.rag.controller;

import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.rag.dto.AssistantStreamAskRequest;
import com.example.collegefreshmanhelper.rag.service.RagQueryService;
import com.example.collegefreshmanhelper.rag.vo.AssistantStreamChunkVO;
import com.example.collegefreshmanhelper.system.service.SystemFeatureSwitchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/assistant")
public class AssistantController {

    private final RagQueryService ragQueryService;
    private final ObjectMapper objectMapper;
    private final SystemFeatureSwitchService systemFeatureSwitchService;

    /**
     * 处理按块输出的流式问答请求。
     */
    @RateLimit(key = "assistant:stream-ask", windowSeconds = 60, maxRequests = 10, target = RateLimitTarget.AUTO, message = "提问过于频繁，请稍后再试")
    @PostMapping(value = "/stream-ask", produces = "application/x-ndjson")
    public StreamingResponseBody streamAsk(
            @Valid @RequestBody AssistantStreamAskRequest request,
            HttpServletResponse response
    ) {
        systemFeatureSwitchService.assertAssistantEnabled();
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/x-ndjson;charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        return outputStream -> {
            try (Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
                ragQueryService.streamAsk(request, chunk -> writeChunk(writer, chunk));
            }
        };
    }

    /**
     * 将单个流式分块序列化为一行 NDJSON 并立即刷出给前端。
     */
    private void writeChunk(Writer writer, AssistantStreamChunkVO chunk) {
        try {
            writer.write(objectMapper.writeValueAsString(chunk));
            writer.write('\n');
            writer.flush();
        } catch (Exception exception) {
            throw new IllegalStateException("写出流式响应失败: " + exception.getMessage(), exception);
        }
    }
}
