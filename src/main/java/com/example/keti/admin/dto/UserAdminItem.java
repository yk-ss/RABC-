package com.example.keti.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserAdminItem {
    private Long id;
    private String username;
    private String nickname;
    private Integer status;
    private List<Long> roleIds;
    private String roleCode;
    private String roleName;
}
