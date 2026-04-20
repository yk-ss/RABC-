package com.example.keti.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MenuAdminRequest {
    @NotNull
    private Long systemId;

    @NotNull
    private Long parentId;

    @NotBlank
    private String path;

    @NotBlank
    private String name;

    @NotBlank
    private String component;

    @NotNull
    private Integer sortNo;

    @NotNull
    private Integer visible;
}
