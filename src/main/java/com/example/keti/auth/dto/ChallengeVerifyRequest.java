package com.example.keti.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChallengeVerifyRequest {

    @NotBlank(message = "challengeId 不能为空")
    private String challengeId;

    @NotBlank(message = "otpCode 不能为空")
    private String otpCode;
}
