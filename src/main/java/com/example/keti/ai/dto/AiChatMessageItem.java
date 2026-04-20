package com.example.keti.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AiChatMessageItem {
    private Long id;
    private String role;
    private String content;
}
