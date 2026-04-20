package com.example.keti.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class UserInfoResponse {
    private Long id;
    private String username;
    private String nickname;
    private List<String> roles;
    private List<String> permissions;
    private String avatar;
    private String email;
    private String phone;
    private String gender;
}
