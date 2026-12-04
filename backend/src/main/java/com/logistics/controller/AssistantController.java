package com.logistics.controller;

import com.logistics.common.R;
import com.logistics.security.SecurityUtils;
import com.logistics.service.AssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "AI 物流助手")
@RestController
@RequestMapping("/api/v1/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantService assistantService;

    @Operation(summary = "AI 助手问答")
    @PostMapping("/chat")
    public R<Map<String, Object>> chat(@RequestBody Map<String, Object> body) {
        String question = body.get("question") == null ? "" : String.valueOf(body.get("question"));
        String trackingNo = body.get("trackingNo") == null ? null : String.valueOf(body.get("trackingNo"));
        Long userId = null;
        try {
            userId = SecurityUtils.currentUserId();
        } catch (Exception ignored) {
            // 未登录时仍可回答通用问题
        }
        return R.ok(assistantService.chat(question, trackingNo, userId));
    }
}
