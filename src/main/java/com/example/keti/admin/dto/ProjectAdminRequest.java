package com.example.keti.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProjectAdminRequest {

    @NotNull(message = "系统ID不能为空")
    private Long systemId;

    @NotBlank(message = "项目编码不能为空")
    private String projectCode;

    @NotBlank(message = "项目名称不能为空")
    private String projectName;

    private Long ownerUserId;

    @NotNull(message = "状态不能为空")
    private Integer status;
}
