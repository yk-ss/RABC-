package com.example.keti.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SystemAdminRequest {

    @NotBlank(message = "系统编码不能为空")
    private String systemCode;

    @NotBlank(message = "系统名称不能为空")
    private String systemName;

    @NotNull(message = "状态不能为空")
    private Integer status;
}
