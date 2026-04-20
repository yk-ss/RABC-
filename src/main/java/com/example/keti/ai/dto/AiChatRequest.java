package com.example.keti.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiChatRequest {

    private Long sessionId;

    @NotBlank(message = "消息不能为空")
    private String message;
}
