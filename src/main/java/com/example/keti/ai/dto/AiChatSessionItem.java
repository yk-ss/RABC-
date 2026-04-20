package com.example.keti.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AiChatSessionItem {
    private Long id;
    private String title;
    private LocalDateTime updatedAt;
}
