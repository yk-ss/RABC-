package com.example.keti.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String challengeId;
    private boolean challengeRequired;
    private String challengePass;

    public static LoginResponse success(String token) {
        return new LoginResponse(token, null, false, null);
    }

    public static LoginResponse successWithPass(String token, String challengePass) {
        return new LoginResponse(token, null, false, challengePass);
    }

    public static LoginResponse challenge(String challengeId) {
        return new LoginResponse(null, challengeId, true, null);
    }
}
