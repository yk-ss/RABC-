package com.example.keti.admin.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class UserSystemRoleAssignRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "系统ID不能为空")
    private Long systemId;

    @NotEmpty(message = "角色ID列表不能为空")
    private List<Long> roleIds;
}
