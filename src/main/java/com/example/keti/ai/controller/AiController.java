package com.example.keti.ai.controller;

import com.example.keti.ai.dto.AiChatMessageItem;
import com.example.keti.ai.dto.AiChatRequest;
import com.example.keti.ai.dto.AiChatResponse;
import com.example.keti.ai.dto.AiChatSessionItem;
import com.example.keti.ai.service.AiChatService;
import com.example.keti.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiChatService aiChatService;

    public AiController(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @PostMapping("/chat")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<AiChatResponse> chat(@Valid @RequestBody AiChatRequest request) {
        return ApiResponse.ok(aiChatService.chat(request.getSessionId(), request.getMessage()));
    }

    @GetMapping("/sessions")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AiChatSessionItem>> listSessions() {
        return ApiResponse.ok(aiChatService.listSessions());
    }

    @GetMapping("/sessions/{id}/messages")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AiChatMessageItem>> messages(@PathVariable("id") Long id) {
        return ApiResponse.ok(aiChatService.getMessages(id));
    }

    @DeleteMapping("/sessions/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> deleteSession(@PathVariable("id") Long id) {
        aiChatService.deleteSession(id);
        return ApiResponse.ok(null);
    }
}
