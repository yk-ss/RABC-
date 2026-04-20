package com.example.keti.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AiChatResponse {
    private Long sessionId;
    private String reply;
    private List<AiChatMessageItem> messages;
}
